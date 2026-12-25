package com.browknow.launcher.platform

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.InputStream
import java.net.InetSocketAddress
import java.net.Socket

/**
 * Streams PCM-S16LE stereo audio from PulseAudio inside PRoot
 * (`module-simple-protocol-tcp rate=44100 format=s16le channels=2 port=4714`)
 * directly into Android's AudioTrack.
 */
class LinuxAudioBridge {
    @Volatile private var socket: Socket? = null
    @Volatile private var job: Job? = null
    @Volatile private var track: AudioTrack? = null

    @Volatile var running: Boolean = false
        private set

    fun start(
        scope: CoroutineScope,
        host: String = "127.0.0.1",
        port: Int = SIMPLE_TCP_PORT,
        sampleRate: Int = SAMPLE_RATE,
        onStatus: (String) -> Unit = {}
    ) {
        stop()
        running = true
        job = scope.launch(Dispatchers.IO) {
            var localTrack: AudioTrack? = null
            var localSocket: Socket? = null
            try {
                onStatus("Conectando audio Linux ($host:$port)...")
                val sock = Socket()
                sock.connect(InetSocketAddress(host, port), 4000)
                sock.tcpNoDelay = true
                localSocket = sock
                socket = sock

                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_STEREO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(8192)
                val audioTrack = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
                localTrack = audioTrack
                track = audioTrack
                audioTrack.play()
                onStatus("Audio Linux activo ($sampleRate Hz estéreo)")

                val inp: InputStream = sock.getInputStream()
                val buf = ByteArray(4096)
                while (isActive && running) {
                    val read = inp.read(buf)
                    if (read <= 0) break
                    audioTrack.write(buf, 0, read)
                }
            } catch (ex: Throwable) {
                if (running) {
                    onStatus("Audio Linux en espera: ${ex.message ?: "sin servidor PulseAudio"}")
                }
            } finally {
                running = false
                runCatching { localTrack?.stop() }
                runCatching { localTrack?.release() }
                runCatching { localSocket?.close() }
                if (track === localTrack) track = null
                if (socket === localSocket) socket = null
            }
        }
    }

    fun stop() {
        running = false
        job?.cancel()
        job = null
        runCatching { socket?.close() }
        socket = null
        runCatching { track?.stop() }
        runCatching { track?.release() }
        track = null
    }

    companion object {
        const val PULSE_PORT = 4713
        const val SIMPLE_TCP_PORT = 4714
        const val SAMPLE_RATE = 44100

        /**
         * Shell snippet starting PulseAudio inside PRoot with both native TCP (4713)
         * and raw PCM simple-protocol-tcp (4714) for Android AudioTrack playback.
         */
        fun buildPulseAudioStartSnippet(): String = buildString {
            append("export PULSE_SERVER=127.0.0.1:$PULSE_PORT; ")
            append("if command -v pulseaudio >/dev/null 2>&1; then ")
            append("pulseaudio --check 2>/dev/null || pulseaudio --start --exit-idle-time=-1 --load=\"module-null-sink sink_name=browknow_sink\" --load=\"module-native-protocol-tcp auth-ip-acl=127.0.0.1 auth-anonymous=1 port=$PULSE_PORT\" --load=\"module-simple-protocol-tcp rate=$SAMPLE_RATE format=s16le channels=2 source=browknow_sink.monitor record=true port=$SIMPLE_TCP_PORT listen=127.0.0.1\" >/tmp/pulse.log 2>&1 || true; ")
            append("fi")
        }
    }
}
