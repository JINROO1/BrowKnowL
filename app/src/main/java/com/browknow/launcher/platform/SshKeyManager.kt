package com.browknow.launcher.platform

import android.content.Context
import android.os.Build
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.interfaces.RSAPublicKey

data class SshPublicKeyInfo(
    val algorithm: String,
    val publicKeyLine: String,
    val fingerprintSha256: String
)

/**
 * Generates and stores SSH keypairs inside private app storage (`filesDir/ssh/`).
 * Only exposes the public key and SHA-256 fingerprint — never prints private key bytes.
 */
object SshKeyManager {
    private const val DIR_NAME = "ssh"
    private const val PUB_FILE = "id_browknow.pub"
    private const val PRIV_FILE = "id_browknow.key"

    fun sshDir(ctx: Context): File = File(ctx.filesDir, DIR_NAME).apply { mkdirs() }

    fun loadPublicKeyInfo(ctx: Context): SshPublicKeyInfo? {
        val pubFile = File(sshDir(ctx), PUB_FILE)
        if (!pubFile.exists()) return null
        val line = runCatching { pubFile.readText().trim() }.getOrNull().orEmpty()
        if (line.isBlank()) return null
        val algo = line.substringBefore(' ', "ssh-rsa")
        val blobB64 = line.split(' ').getOrNull(1) ?: return null
        val fp = computeFingerprint(blobB64) ?: return null
        return SshPublicKeyInfo(algo, line, fp)
    }

    fun generateKeyPair(ctx: Context, comment: String = "browknow@android"): Result<SshPublicKeyInfo> = runCatching {
        val dir = sshDir(ctx)
        val useEd25519 = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        val (algoName, blob, privBytes) = if (useEd25519) {
            runCatching {
                val kpg = KeyPairGenerator.getInstance("Ed25519")
                val kp = kpg.generateKeyPair()
                val raw = kp.public.encoded.takeLast(32).toByteArray()
                val sshBlob = encodeSshEd25519Blob(raw)
                Triple("ssh-ed25519", sshBlob, kp.private.encoded)
            }.getOrElse { generateRsa2048() }
        } else {
            generateRsa2048()
        }

        val blobB64 = Base64.encodeToString(blob, Base64.NO_WRAP)
        val pubLine = "$algoName $blobB64 ${comment.trim().ifBlank { "browknow@android" }}"
        File(dir, PUB_FILE).writeText(pubLine + "\n")
        val privFile = File(dir, PRIV_FILE)
        privFile.writeBytes(privBytes)
        privFile.setReadable(false, false)
        privFile.setReadable(true, true)
        privFile.setWritable(false, false)
        privFile.setWritable(true, true)

        SshPublicKeyInfo(
            algorithm = algoName,
            publicKeyLine = pubLine,
            fingerprintSha256 = computeFingerprint(blobB64) ?: ""
        )
    }

    fun deleteKeyPair(ctx: Context) {
        val dir = sshDir(ctx)
        runCatching { File(dir, PUB_FILE).delete() }
        runCatching { File(dir, PRIV_FILE).delete() }
    }

    private fun generateRsa2048(): Triple<String, ByteArray, ByteArray> {
        val kpg = KeyPairGenerator.getInstance("RSA")
        kpg.initialize(2048)
        val kp = kpg.generateKeyPair()
        val pub = kp.public as RSAPublicKey
        val blob = encodeSshRsaBlob(pub.publicExponent.toByteArray(), pub.modulus.toByteArray())
        return Triple("ssh-rsa", blob, kp.private.encoded)
    }

    internal fun encodeSshEd25519Blob(rawPublicKey32: ByteArray): ByteArray {
        val baos = ByteArrayOutputStream()
        val dos = DataOutputStream(baos)
        writeSshString(dos, "ssh-ed25519".toByteArray(Charsets.US_ASCII))
        writeSshString(dos, rawPublicKey32)
        return baos.toByteArray()
    }

    internal fun encodeSshRsaBlob(exponent: ByteArray, modulus: ByteArray): ByteArray {
        val baos = ByteArrayOutputStream()
        val dos = DataOutputStream(baos)
        writeSshString(dos, "ssh-rsa".toByteArray(Charsets.US_ASCII))
        writeSshString(dos, exponent)
        writeSshString(dos, modulus)
        return baos.toByteArray()
    }

    private fun writeSshString(dos: DataOutputStream, bytes: ByteArray) {
        dos.writeInt(bytes.size)
        dos.write(bytes)
    }

    internal fun computeFingerprint(blobB64: String): String? = runCatching {
        val bytes = Base64.decode(blobB64, Base64.DEFAULT)
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        "SHA256:" + Base64.encodeToString(digest, Base64.NO_WRAP).trimEnd('=')
    }.getOrNull()
}
