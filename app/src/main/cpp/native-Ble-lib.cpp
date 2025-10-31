
#include <jni.h>
#include <string>
#include <vector>
#include "common.h"
#include "gpio-handle.h"
#include "native-lib.h"
#include "serial-rfid.h"
#include "regstring.h"
#include "jni-callback.h"
#include "serial-ble.h"
#include <android/log.h>

extern "C"
JNIEXPORT void JNICALL
Java_com_pluto_hn_lobby_service_NavtiveSerialComm_test(JNIEnv *env, jclass clazz) {
    // TODO: implement test()
    //printf(">")
}

extern "C"
JNIEXPORT jlong JNICALL
Java_com_pluto_hn_lobby_service_NativeSerialBLE_new_1SerialBLE(JNIEnv *env, jclass clazz,
                                                               jstring uart) {
    jlong jresult = 0;
    SerialBLE *result = nullptr;
    char *arg1;
    (void) clazz;
    result = (SerialBLE *) new SerialBLE(0);
    *(SerialBLE **)&jresult = result;

    return jresult;
}
extern "C"
JNIEXPORT void JNICALL
Java_com_pluto_hn_lobby_service_NativeSerialBLE_delete_1SerialBLE(JNIEnv *env, jclass clazz,
                                                                  jlong ptr) {
    SerialBLE *arg1 = nullptr;

    (void)env;
    (void)clazz;
    arg1 = *(SerialBLE **)&ptr;
    delete arg1;
}
extern "C"
JNIEXPORT jboolean JNICALL
Java_com_pluto_hn_lobby_service_NativeSerialBLE_open_1SerialBLE(JNIEnv *env, jclass clazz,
                                                                jlong ptr) {
    SerialBLE *arg1 = nullptr;

    (void)env;
    (void)clazz;
    arg1 = *(SerialBLE **)&ptr;
    if (arg1) {
        return (jboolean) arg1->openDevice();
    }
    return false;
}
extern "C"
JNIEXPORT jboolean JNICALL
Java_com_pluto_hn_lobby_service_NativeSerialBLE_activate_1SerialBLE(JNIEnv *env, jclass clazz,
                                                                    jlong ptr) {
    SerialBLE *arg1 = nullptr;

    (void) env;
    (void) clazz;
    arg1 = *(SerialBLE **) &ptr;
    if (arg1) {
        return (jboolean) arg1->activateRequest();
    }
    return false;
}
extern "C"
JNIEXPORT jboolean JNICALL
Java_com_pluto_hn_lobby_service_NativeSerialBLE_doorOpen_1from_1BLE(JNIEnv *env, jclass clazz,
                                                                    jstring authen_type,
                                                                    jstring auth_signal,
                                                                    jstring card_number) {
    // TODO: implement doorOpen_from_BLE()
    return true;
}
extern "C"
JNIEXPORT jobjectArray JNICALL
Java_com_pluto_hn_lobby_service_NativeSerialBLE_state_1from_1BLE(JNIEnv *env, jclass clazz) {
    // TODO: implement state_from_BLE()

}
extern "C"
JNIEXPORT jboolean JNICALL
Java_com_pluto_hn_lobby_service_NativeSerialBLE_alive_1from_1BLE(JNIEnv *env, jclass clazz) {
    // TODO: implement alive_from_BLE()
    return true;
}
extern "C"
JNIEXPORT jboolean JNICALL
Java_com_pluto_hn_lobby_service_NativeSerialBLE_alive_1from_1LOBBY(JNIEnv *env, jclass clazz,
                                                                   jlong ptr) {
    SerialBLE *arg1 = nullptr;

    (void) env;
    (void) clazz;
    arg1 = *(SerialBLE **) &ptr;
    if (arg1) {
        return (jboolean) arg1->writeAlive();
    }
    return false;
}

extern "C"
JNIEXPORT jstring JNICALL
Java_com_pluto_hn_lobby_service_NativeSerialBLE_readOnce_1SerialBLE(JNIEnv *env, jclass clazz,
                                                                    jlong ptr, jint delay) {
    // TODO: implement readOnce_SerialBLE()
    SerialBLE *arg1 = nullptr;

    (void) env;
    (void) clazz;
    arg1 = *(SerialBLE **) &ptr;
    if (arg1) {
        return env->NewStringUTF(arg1->readOnce((int)delay).c_str());
    }
    return (jstring) "";

}
extern "C"
JNIEXPORT jboolean JNICALL
Java_com_pluto_hn_lobby_service_NativeSerialBLE_is_1SerialBLEOpen(JNIEnv *env, jclass clazz,
                                                                  jlong ptr) {
    SerialBLE *arg1 = nullptr;

    (void) env;
    (void) clazz;
    arg1 = *(SerialBLE **) &ptr;
    if (arg1) {
        return (jboolean) arg1->isOpen();
    }
    return false;
}
extern "C"
JNIEXPORT jboolean JNICALL
Java_com_pluto_hn_lobby_service_NativeSerialBLE_sendMessage(JNIEnv *env, jclass clazz, jlong ptr,
                                                            jbyteArray data, jstring command) {
    // TODO: implement sendMessage()
    SerialBLE *arg1 = nullptr;

    (void) env;
    (void) clazz;
    arg1 = *(SerialBLE **) &ptr;
    const char* commandc = env->GetStringUTFChars(command, NULL);
    if (arg1) {
        jbyte* bytes = env->GetByteArrayElements(data, nullptr);
        jsize length = env->GetArrayLength(data);

        return (jboolean) arg1->writeCommand(bytes, length, commandc);
    }
    return false;
}