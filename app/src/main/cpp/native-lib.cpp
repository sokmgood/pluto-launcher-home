
#include <jni.h>
#include <string>
#include <vector>
#include "common.h"
#include "gpio-handle.h"
#include "native-lib.h"
#include "serial-rfid.h"
#include "regstring.h"
#include "jni-callback.h"
#include <android/log.h>


static JavaVM *jvm = NULL;
std::vector<JniCallBackChain *> storedJniCallbacks;
JNIEnv *storedEnv;

jint JNI_OnLoad(JavaVM* vm, void* reserved)
{
    if(vm->GetEnv(reinterpret_cast<void **>(storedEnv), JNI_VERSION_1_4) != JNI_OK)
        goto Final;

    Final:
    return JNI_VERSION_1_4;
}

//------------------------- TEST -----------------------------//
extern "C"
JNIEXPORT jstring JNICALL
Java_com_pluto_hn_lobby_service_CoreApp_stringFromJNI(JNIEnv* env, jclass clazz) {
    std::string hello = "Welcome to Europa Core Application (C++)";
    return env->NewStringUTF(hello.c_str());
}

extern "C"
JNIEXPORT int JNICALL
Java_com_pluto_hn_lobby_service_NativeSensors_gpio_1getPortNumber(JNIEnv *env, jclass clazz, jstring port) {
    char *arg1 = nullptr ;
    int ret = 0;
    (void)env;
    (void)clazz;
    if(port) {
        arg1 = (char *)env->GetStringUTFChars(port, nullptr);
        if(!arg1) return 0;
        ret = parse_gpio_name(arg1);
        env->ReleaseStringUTFChars(port, arg1);
    }
    return ret;
}

extern "C"
JNIEXPORT jboolean JNICALL
Java_com_pluto_hn_lobby_service_NativeSensors_gpio_1export(JNIEnv *env, jclass clazz, jint port) {
    (void)env;
    (void)clazz;
    if(port) {
        if(is_port_valid(port))
            return gpio_export(port);
    }
    return 0;
}

extern "C"
JNIEXPORT jboolean JNICALL
Java_com_pluto_hn_lobby_service_NativeSensors_gpio_1unexport(JNIEnv *env, jclass clazz, jint port) {
    (void)env;
    (void)clazz;
    if(port) {
        if(is_port_valid(port))
            return gpio_unexport(port);
    }
    return 0;
}

extern "C"
JNIEXPORT void JNICALL
Java_com_pluto_hn_lobby_service_NativeSensors_gpio_1startPolling(JNIEnv *env, jclass clazz) {
    (void)env;
    (void)clazz;
    gpio_start_watching();
}

extern "C"
JNIEXPORT void JNICALL
Java_com_pluto_hn_lobby_service_NativeSensors_gpio_1stopPolling(JNIEnv *env, jclass clazz) {
    (void)env;
    (void)clazz;
    gpio_stop_watching();
}
extern "C"
JNIEXPORT jint JNICALL
Java_com_pluto_hn_lobby_service_NativeSensors_gpio_1getValue(JNIEnv *env, jclass clazz, jint port) {
    (void)env;
    (void)clazz;
    return read_gpio(port);
}

extern "C"
JNIEXPORT jint JNICALL
Java_com_pluto_hn_lobby_service_NativeSensors_gpio_1setValue(JNIEnv *env, jclass clazz, jint port,
                                                     jint value) {
    (void)env;
    (void)clazz;
    return write_gpio(port, value);
}
extern "C"
JNIEXPORT void JNICALL
Java_com_pluto_hn_lobby_service_NativeSensors_gpio_1setDirection(JNIEnv *env, jclass clazz,
                                                                  jint port, jboolean input) {
    (void)env;
    (void)clazz;
    write_gpio_direction(port, input ? 1:0);
}
extern "C"
JNIEXPORT void JNICALL
Java_com_pluto_hn_lobby_service_NativeSensors_gpio_1addStatusChangeListener(JNIEnv *env, jclass clazz,
                                                                    jobject listener) {
    // TODO: implement gpio_setStatusChangeListener()
    env->GetJavaVM(&jvm);
    storedEnv = env;

    jweak jListener = env->NewWeakGlobalRef(listener);
    jclass callbackInterface = env->GetObjectClass(jListener);

    jmethodID savedMethod = env->GetMethodID(callbackInterface, "changedNative", "(Ljava/lang/String;I)V");
    auto *callBackChain = new JniCallBackChain(jListener, savedMethod,  nullptr);
    storedJniCallbacks.push_back(callBackChain);
}
extern "C"
JNIEXPORT void JNICALL
Java_com_pluto_hn_lobby_service_NativeSensors_gpio_1removeStatusChangeListeners(JNIEnv *env,
                                                                           jclass clazz) {
    // TODO: implement gpio_unregisterStatusChangeListener()
    if(!storedJniCallbacks.empty()) {
        for(auto & storedJniCallback : storedJniCallbacks) {
            env->DeleteWeakGlobalRef(storedJniCallback->storedListener);
            storedJniCallback->storedMethod = nullptr;
            storedJniCallback->storedMethodVal = nullptr;
        }
        storedJniCallbacks.clear();
    }
}


void sensorStatusChangedCallback(const char* name, int value) {
    //__android_log_print(ANDROID_LOG_VERBOSE, "GetEnv:", " start Callback  to JNL ");
    JNIEnv *g_env;
    if (nullptr == jvm) {
        __android_log_print(ANDROID_LOG_ERROR, "GetEnv:", "  No VM  \n");
        return;
    }
    JavaVMAttachArgs args;
    args.version = JNI_VERSION_1_6; // set your JNI version
    args.name = "gpioStatusChangedThread"; // you might want to give the java thread a name
    args.group = nullptr; // you might want to assign the java thread to a ThreadGroup

    int getEnvStat = jvm->GetEnv((void **) &g_env, JNI_VERSION_1_6);
    if (getEnvStat == JNI_EDETACHED) {
        //__android_log_print(ANDROID_LOG_ERROR, "GetEnv:", " not attached\n");
        if (jvm->AttachCurrentThread(&g_env, &args) != 0) {
            __android_log_print(ANDROID_LOG_ERROR, "GetEnv:", " Failed to attach\n");
        }
    } else if (getEnvStat == JNI_OK) {
        //__android_log_print(ANDROID_LOG_VERBOSE, "GetEnv:", " JNI_OK\n");
    } else if (getEnvStat == JNI_EVERSION) {
        __android_log_print(ANDROID_LOG_ERROR, "GetEnv:", " version not supported\n");
    }

    jstring sensor_name = g_env->NewStringUTF(name);//
    jint sensor_status = value;
    //__android_log_print(ANDROID_LOG_DEBUG, "JNI_Debug", "콜백 리스트 순회 시작...");
    for(auto & storedJniCallback : storedJniCallbacks) {
        if (g_env->IsSameObject(storedJniCallback->storedListener, nullptr)) {
            __android_log_print(ANDROID_LOG_ERROR, "JNI_Debug", "리스너 객체가 삭제됨!");
            continue;  // 객체가 삭제되었으므로 실행하지 않음
        }
        g_env->CallVoidMethod(storedJniCallback->storedListener,
                              storedJniCallback->storedMethod, sensor_name, sensor_status);
        if (g_env->ExceptionCheck()) {
            __android_log_print(ANDROID_LOG_ERROR, "JNI_Debug", "Java 예외 발생!");
            g_env->ExceptionDescribe();
        } else {
           //__android_log_print(ANDROID_LOG_DEBUG, "JNI_Debug", "리스너 정상 호출 완료.");
        }
    }

    if (g_env->ExceptionCheck()) {
        __android_log_print(ANDROID_LOG_ERROR, "JNI_Debug", "Java 예외 발생!");
        g_env->ExceptionDescribe();
    }

    if (getEnvStat == JNI_EDETACHED) {
        jvm->DetachCurrentThread();
    }
}

extern "C"
JNIEXPORT jint JNICALL
Java_com_pluto_hn_lobby_rs485_ByteUtils_native_1getBits(JNIEnv *env, jclass clazz, jbyte data,
                                                        jint from, jint to) {
    (void)env;
    (void)clazz;
    return getBitFrom(data, from, to);
}
extern "C"
JNIEXPORT void JNICALL
Java_com_pluto_hn_lobby_service_CoreApp_setNetworkConfiguration(JNIEnv *env, jclass clazz,
                                                        jstring ip_address, jstring netmask) {
    char *arg1 = nullptr ;
    char *arg2 = nullptr;
    int ret = 0;
    (void)env;
    (void)clazz;
    if(ip_address) {
        arg1 = (char *)env->GetStringUTFChars(ip_address, nullptr);
        arg2 = (char *)env->GetStringUTFChars(netmask, nullptr);
        if(!arg1 || !arg2) return;
        setNetworkAddress(arg1, arg2);
        env->ReleaseStringUTFChars(ip_address, arg1);
        env->ReleaseStringUTFChars(netmask, arg2);
    }
}

extern "C"
JNIEXPORT jlong JNICALL
Java_com_pluto_hn_lobby_service_NativeSerialRFID_new_1SerialRFID(JNIEnv *env, jclass clazz,
                                                                  jstring uart) {
    jlong jresult = 0;
    SerialRFID *result = nullptr;
    char *arg1;
    (void) clazz;
    result = (SerialRFID *) new SerialRFID(0);
    *(SerialRFID **)&jresult = result;

    return jresult;
}

extern "C"
JNIEXPORT void JNICALL
Java_com_pluto_hn_lobby_service_NativeSerialRFID_delete_1SerialRFID(JNIEnv *env, jclass clazz,
                                                                     jlong ptr) {
    SerialRFID *arg1 = nullptr;

    (void)env;
    (void)clazz;
    arg1 = *(SerialRFID **)&ptr;
    delete arg1;
}

extern "C"
JNIEXPORT jboolean JNICALL
Java_com_pluto_hn_lobby_service_NativeSerialRFID_open_1SerialRFID(JNIEnv *env, jclass clazz,
                                                                   jlong ptr) {
    SerialRFID *arg1 = nullptr;

    (void)env;
    (void)clazz;
    arg1 = *(SerialRFID **)&ptr;
    if (arg1) {
        return (jboolean) arg1->openDevice();
    }
    return false;
}

extern "C"
JNIEXPORT jboolean JNICALL
Java_com_pluto_hn_lobby_service_NativeSerialRFID_activate_1SerialRFID(JNIEnv *env, jclass clazz,
                                                                       jlong ptr) {
    SerialRFID *arg1 = nullptr;

    (void) env;
    (void) clazz;
    arg1 = *(SerialRFID **) &ptr;
    if (arg1) {
        return (jboolean) arg1->activateRequest();
    }
    return false;
}

extern "C"
JNIEXPORT jstring JNICALL
Java_com_pluto_hn_lobby_service_NativeSerialRFID_readOnce_1SerialRFID(JNIEnv *env, jclass clazz,
                                                                       jlong ptr, jint delay) {
    SerialRFID *arg1 = nullptr;

    (void) env;
    (void) clazz;
    arg1 = *(SerialRFID **) &ptr;
    if (arg1) {
        return env->NewStringUTF(arg1->readOnce((int)delay).c_str());
    }
    return (jstring) "";
}

extern "C"
JNIEXPORT jlong JNICALL
Java_com_pluto_hn_lobby_service_NativeSensors_sensor_1getIRSensorValue(JNIEnv *env, jclass clazz) {

    (void) env;
    (void) clazz;
    return get_infrared_value();
}

