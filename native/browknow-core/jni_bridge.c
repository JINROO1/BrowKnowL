#include <jni.h>
#include <stdint.h>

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
