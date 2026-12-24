#define _GNU_SOURCE
#include <errno.h>
#include <fcntl.h>
#include <jni.h>
#include <poll.h>
#include <signal.h>
#include <stdint.h>
#include <stdlib.h>
#include <string.h>
#include <sys/ioctl.h>
#include <sys/types.h>
#include <sys/wait.h>
#include <termios.h>
#include <unistd.h>

extern int32_t browknow_page_size(void);
extern int32_t browknow_uid(void);
extern int32_t browknow_probe_userns(void);
extern char* browknow_probe_json(void);
extern void browknow_free_string(char* ptr);

JNIEXPORT jint JNICALL
Java_com_browknow_launcher_platform_BrowKnowNative_nativePageSize(JNIEnv* env, jobject thiz) {
    (void)env;
    (void)thiz;
    return (jint)browknow_page_size();
}

JNIEXPORT jint JNICALL
Java_com_browknow_launcher_platform_BrowKnowNative_nativeUid(JNIEnv* env, jobject thiz) {
    (void)env;
    (void)thiz;
    return (jint)browknow_uid();
}

JNIEXPORT jint JNICALL
Java_com_browknow_launcher_platform_BrowKnowNative_nativeProbeUserNs(JNIEnv* env, jobject thiz) {
    (void)env;
    (void)thiz;
    return (jint)browknow_probe_userns();
}

JNIEXPORT jstring JNICALL
Java_com_browknow_launcher_platform_BrowKnowNative_nativeProbeJson(JNIEnv* env, jobject thiz) {
    (void)thiz;
    char* raw = browknow_probe_json();
    if (!raw) {
        return (*env)->NewStringUTF(env, "{}");
    }
    jstring result = (*env)->NewStringUTF(env, raw);
    browknow_free_string(raw);
    return result;
}

static void free_c_str_array(char** arr, jsize count) {
    if (!arr) return;
    for (jsize i = 0; i < count; i++) {
        free(arr[i]);
    }
    free(arr);
}

JNIEXPORT jintArray JNICALL
Java_com_browknow_launcher_platform_BrowKnowNative_nativePtySpawn(
    JNIEnv* env,
    jobject thiz,
    jobjectArray cmdArgs,
    jstring cwd,
    jobjectArray envPairs,
    jint rows,
    jint cols
) {
    (void)thiz;
    jintArray outArr = (*env)->NewIntArray(env, 2);
    jint failPair[2] = { -1, -1 };

    if (!cmdArgs) {
        (*env)->SetIntArrayRegion(env, outArr, 0, 2, failPair);
        return outArr;
    }

    jsize argc = (*env)->GetArrayLength(env, cmdArgs);
    if (argc <= 0) {
        (*env)->SetIntArrayRegion(env, outArr, 0, 2, failPair);
        return outArr;
    }

    char** argv = (char**)calloc((size_t)argc + 1, sizeof(char*));
    if (!argv) {
        (*env)->SetIntArrayRegion(env, outArr, 0, 2, failPair);
        return outArr;
    }
    for (jsize i = 0; i < argc; i++) {
        jstring s = (jstring)(*env)->GetObjectArrayElement(env, cmdArgs, i);
        const char* utf = s ? (*env)->GetStringUTFChars(env, s, NULL) : "";
        argv[i] = strdup(utf ? utf : "");
        if (s && utf) (*env)->ReleaseStringUTFChars(env, s, utf);
        if (s) (*env)->DeleteLocalRef(env, s);
    }
    argv[argc] = NULL;

    jsize envc = envPairs ? (*env)->GetArrayLength(env, envPairs) : 0;
    char** envv = envc > 0 ? (char**)calloc((size_t)envc, sizeof(char*)) : NULL;
    for (jsize i = 0; i < envc && envv; i++) {
        jstring s = (jstring)(*env)->GetObjectArrayElement(env, envPairs, i);
        const char* utf = s ? (*env)->GetStringUTFChars(env, s, NULL) : "";
        envv[i] = strdup(utf ? utf : "");
        if (s && utf) (*env)->ReleaseStringUTFChars(env, s, utf);
        if (s) (*env)->DeleteLocalRef(env, s);
    }

    char* cwdStr = NULL;
    if (cwd) {
        const char* utf = (*env)->GetStringUTFChars(env, cwd, NULL);
        if (utf) {
            cwdStr = strdup(utf);
            (*env)->ReleaseStringUTFChars(env, cwd, utf);
        }
    }

    int master = posix_openpt(O_RDWR | O_NOCTTY);
    if (master < 0) {
        failPair[1] = errno;
        free_c_str_array(argv, argc);
        free_c_str_array(envv, envc);
        free(cwdStr);
        (*env)->SetIntArrayRegion(env, outArr, 0, 2, failPair);
        return outArr;
    }

    int fdFlags = fcntl(master, F_GETFD);
    if (fdFlags >= 0) fcntl(master, F_SETFD, fdFlags | FD_CLOEXEC);

    if (grantpt(master) != 0 || unlockpt(master) != 0) {
        failPair[1] = errno;
        close(master);
        free_c_str_array(argv, argc);
        free_c_str_array(envv, envc);
        free(cwdStr);
        (*env)->SetIntArrayRegion(env, outArr, 0, 2, failPair);
        return outArr;
    }

    char slavePath[128] = {0};
    if (ptsname_r(master, slavePath, sizeof(slavePath)) != 0) {
        failPair[1] = errno;
        close(master);
        free_c_str_array(argv, argc);
        free_c_str_array(envv, envc);
        free(cwdStr);
        (*env)->SetIntArrayRegion(env, outArr, 0, 2, failPair);
        return outArr;
    }

    struct winsize ws;
    memset(&ws, 0, sizeof(ws));
    ws.ws_row = (unsigned short)(rows > 0 ? rows : 32);
    ws.ws_col = (unsigned short)(cols > 0 ? cols : 80);
    ioctl(master, TIOCSWINSZ, &ws);

    pid_t pid = fork();
    if (pid < 0) {
        failPair[1] = errno;
        close(master);
        free_c_str_array(argv, argc);
        free_c_str_array(envv, envc);
        free(cwdStr);
        (*env)->SetIntArrayRegion(env, outArr, 0, 2, failPair);
        return outArr;
    }

    if (pid == 0) {
        close(master);
        setsid();
        int slave = open(slavePath, O_RDWR);
        if (slave < 0) _exit(126);

        ioctl(slave, TIOCSCTTY, 0);
        ioctl(slave, TIOCSWINSZ, &ws);

        dup2(slave, STDIN_FILENO);
        dup2(slave, STDOUT_FILENO);
        dup2(slave, STDERR_FILENO);
        if (slave > STDERR_FILENO) close(slave);

        for (jsize i = 0; i < envc && envv; i++) {
            char* eq = strchr(envv[i], '=');
            if (eq) {
                *eq = '\0';
                setenv(envv[i], eq + 1, 1);
            }
        }
        if (cwdStr && cwdStr[0] != '\0') {
            chdir(cwdStr);
        }
        execvp(argv[0], argv);
        _exit(127);
    }

    free_c_str_array(argv, argc);
    free_c_str_array(envv, envc);
    free(cwdStr);

    int fl = fcntl(master, F_GETFL);
    if (fl >= 0) fcntl(master, F_SETFL, fl | O_NONBLOCK);

    jint okPair[2] = { (jint)master, (jint)pid };
    (*env)->SetIntArrayRegion(env, outArr, 0, 2, okPair);
    return outArr;
}

JNIEXPORT jbyteArray JNICALL
Java_com_browknow_launcher_platform_BrowKnowNative_nativePtyRead(
    JNIEnv* env,
    jobject thiz,
    jint masterFd,
    jint maxBytes
) {
    (void)thiz;
    if (masterFd < 0 || maxBytes <= 0) return NULL;

    struct pollfd pfd;
    pfd.fd = masterFd;
    pfd.events = POLLIN | POLLHUP | POLLERR;
    pfd.revents = 0;
    int pr = poll(&pfd, 1, 45);
    if (pr < 0) {
        if (errno == EINTR) return (*env)->NewByteArray(env, 0);
        return NULL;
    }
    if (pr == 0) {
        return (*env)->NewByteArray(env, 0);
    }

    size_t cap = (size_t)(maxBytes > 65536 ? 65536 : maxBytes);
    jbyte* buf = (jbyte*)malloc(cap);
    if (!buf) return NULL;

    ssize_t n = read(masterFd, buf, cap);
    if (n > 0) {
        jbyteArray out = (*env)->NewByteArray(env, (jsize)n);
        (*env)->SetByteArrayRegion(env, out, 0, (jsize)n, buf);
        free(buf);
        return out;
    }
    free(buf);
    if (n == 0) return NULL;
    if (errno == EAGAIN || errno == EWOULDBLOCK || errno == EINTR) {
        return (*env)->NewByteArray(env, 0);
    }
    return NULL;
}

JNIEXPORT jint JNICALL
Java_com_browknow_launcher_platform_BrowKnowNative_nativePtyWrite(
    JNIEnv* env,
    jobject thiz,
    jint masterFd,
    jbyteArray data
) {
    (void)thiz;
    if (masterFd < 0 || !data) return -1;
    jsize len = (*env)->GetArrayLength(env, data);
    if (len <= 0) return 0;
    jbyte* bytes = (*env)->GetByteArrayElements(env, data, NULL);
    if (!bytes) return -1;
    ssize_t written = write(masterFd, bytes, (size_t)len);
    int savedErrno = errno;
    (*env)->ReleaseByteArrayElements(env, data, bytes, JNI_ABORT);
    if (written < 0) return -savedErrno;
    return (jint)written;
}

JNIEXPORT jint JNICALL
Java_com_browknow_launcher_platform_BrowKnowNative_nativePtyResize(
    JNIEnv* env,
    jobject thiz,
    jint masterFd,
    jint rows,
    jint cols
) {
    (void)env;
    (void)thiz;
    if (masterFd < 0) return -1;
    struct winsize ws;
    memset(&ws, 0, sizeof(ws));
    ws.ws_row = (unsigned short)(rows > 0 ? rows : 32);
    ws.ws_col = (unsigned short)(cols > 0 ? cols : 80);
    return ioctl(masterFd, TIOCSWINSZ, &ws);
}

JNIEXPORT jint JNICALL
Java_com_browknow_launcher_platform_BrowKnowNative_nativePtyKill(
    JNIEnv* env,
    jobject thiz,
    jint pid,
    jint sig
) {
    (void)env;
    (void)thiz;
    if (pid <= 0) return -1;
    if (kill(-pid, sig) == 0) return 0;
    return kill(pid, sig);
}

JNIEXPORT jint JNICALL
Java_com_browknow_launcher_platform_BrowKnowNative_nativePtyClose(
    JNIEnv* env,
    jobject thiz,
    jint masterFd,
    jint pid
) {
    (void)env;
    (void)thiz;
    if (masterFd >= 0) close(masterFd);
    if (pid > 0) {
        int status = 0;
        waitpid(pid, &status, WNOHANG);
    }
    return 0;
}
