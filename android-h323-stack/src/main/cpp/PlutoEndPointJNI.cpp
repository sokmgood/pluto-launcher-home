//
// Created by pluto on 2025-03-11.
//
#include <jni.h>
#include <ptlib.h>
#include <h323.h>
#include <h323pdu.h>
#include <h323caps.h>
#include <h323ep.h>
#include <h323con.h>
#include <rtp.h>
#include <android/log.h>
#include "PlutoEndPoint.h"
#include "android_h323_stack.h"


static JavaVM *jvm = nullptr;
static JNIEnv *storedEnv;

static H323StackInterface *nativeInterface = nullptr;

jint JNI_OnLoad(JavaVM* vm, void* reserved)
{
    if(vm->GetEnv(reinterpret_cast<void **>(storedEnv), JNI_VERSION_1_6) != JNI_OK)
        goto Final;

    Final:
    return JNI_VERSION_1_6;
}

static JNIEnv *JavaVmAttachThread(const char* threadName, jobject threadGroup)
{
    JNIEnv *jniEnv = nullptr;
    JavaVMAttachArgs args;
    args.version = JNI_VERSION_1_6; // set your JNI version
    args.name = threadName; // you might want to give the java thread a name
    args.group = threadGroup; // you might want to assign the java thread to a ThreadGroup

    int getEnvStat = jvm->GetEnv((void **) &jniEnv, JNI_VERSION_1_6);
    if (getEnvStat == JNI_EDETACHED) {
        //__android_log_print(ANDROID_LOG_ERROR, "GetEnv:", " not attached\n");
        if (jvm->AttachCurrentThread(&jniEnv, &args) != 0) {
            __android_log_print(ANDROID_LOG_ERROR, "GetEnv:", " Failed to attach");
            return nullptr;
        }
    } else if (getEnvStat == JNI_OK) {
        //__android_log_print(ANDROID_LOG_VERBOSE, "GetEnv:", " JNI_OK\n");
    } else if (getEnvStat == JNI_EVERSION) {
        __android_log_print(ANDROID_LOG_ERROR, "GetEnv:", " version not supported");
        return nullptr;
    }

    return jniEnv;
}

static void JavaVmDetachThread(JNIEnv *jniEnv)
{
    if (jniEnv->ExceptionCheck()) {
        jniEnv->ExceptionDescribe();
    }

    int getEnvStat = jvm->GetEnv((void **) &jniEnv, JNI_VERSION_1_6);
    if (getEnvStat == JNI_EDETACHED) {
        jvm->DetachCurrentThread();
    }
}

extern "C"
JNIEXPORT void JNICALL
Java_com_pluto_h323_stack_PlutoEndPoint_start_1h323_1process(JNIEnv *env, jclass clazz) {
    start_h323_process();
}

extern "C"
JNIEXPORT jlong JNICALL
Java_com_pluto_h323_stack_PlutoEndPoint_create(JNIEnv *env, jobject thiz, jstring gk_addr,
                                                         jstring gk_id, jint port,
                                                         jstring user_alias) {
    (void) env;
    (void) thiz;
    jlong cls_ptr = 0;
    char *c_gk_addr = (char *) env->GetStringUTFChars(gk_addr, nullptr);
    char *c_gk_id = (char *) env->GetStringUTFChars(gk_id, nullptr);
    char *c_user_alias = (char *) env->GetStringUTFChars(user_alias, nullptr);
    PlutoEndPoint *ep = nullptr;
    start_h323_process();
    ep = (PlutoEndPoint *) new PlutoEndPoint(c_gk_addr, c_gk_id, port, c_user_alias);
    nativeInterface = H323StackInterface::getInstance();
    *(PlutoEndPoint **)&cls_ptr = ep;
    return cls_ptr;
}
extern "C"
JNIEXPORT void JNICALL
Java_com_pluto_h323_stack_PlutoEndPoint_destroy(JNIEnv *env, jobject thiz,
                                                          jlong native_ptr) {
    (void) env;
    (void) thiz;
    if(native_ptr != 0) {
        PlutoEndPoint *ep = *(PlutoEndPoint **) &native_ptr;
        delete ep;
    }
    H323StackInterface::destroy();
}

extern "C"
JNIEXPORT jboolean JNICALL
Java_com_pluto_h323_stack_PlutoEndPoint_initialize(JNIEnv *env, jobject thiz,
                                                             jlong native_ptr) {
    (void) env;
    (void) thiz;
    if(native_ptr != 0) {
        PlutoEndPoint *ep = *(PlutoEndPoint **) &native_ptr;
        return ep->Init();
    }
    return false;
}

extern "C"
JNIEXPORT void JNICALL
Java_com_pluto_h323_stack_PlutoEndPoint_setAudioParam(JNIEnv *env, jobject thiz,
                                                     jlong native_ptr,
                                                     jint sampling_rate,
                                                     jint channels,
                                                     jint bit_per_sample) {
    (void) env;
    (void) thiz;
    if(native_ptr != 0) {
        PlutoEndPoint *ep = *(PlutoEndPoint **) &native_ptr;
        ep->SetAudioParam(sampling_rate, channels, bit_per_sample);
    }
}

extern "C"
JNIEXPORT void JNICALL
Java_com_pluto_h323_stack_PlutoEndPoint_setOnIncomingCallListener(JNIEnv *env, jobject thiz,
                                                                 jlong native_ptr,
                                                                 jobject listener) {
    env->GetJavaVM(&jvm);
    storedEnv = env;
    nativeInterface->setOnIncomingCallCallback(env, listener);
}

extern "C"
JNIEXPORT void JNICALL
Java_com_pluto_h323_stack_PlutoEndPoint_setConnectionEstablishedListener(JNIEnv *env,
                                                                                     jobject thiz,
                                                                                     jlong native_ptr,
                                                                                     jobject listener) {
    env->GetJavaVM(&jvm);
    storedEnv = env;
    nativeInterface->setOnConnectionEstablishedCallback(env, listener);
}


extern "C"
JNIEXPORT void JNICALL
Java_com_pluto_h323_stack_PlutoEndPoint_setConnectionClearedListener(JNIEnv *env,
                                                                               jobject thiz,
                                                                               jlong native_ptr,
                                                                               jobject listener) {
    env->GetJavaVM(&jvm);
    storedEnv = env;
    nativeInterface->setOnConnectionClearedCallback(env, listener);
}


extern "C"
JNIEXPORT void JNICALL
Java_com_pluto_h323_stack_PlutoEndPoint_setStartLogicalChannelListener(JNIEnv *env,
                                                                                 jobject thiz,
                                                                                 jlong native_ptr,
                                                                                 jobject listener) {
    env->GetJavaVM(&jvm);
    storedEnv = env;
    nativeInterface->setOnStartLogicalChannelCallback(env, listener);
}

extern "C"
JNIEXPORT void JNICALL
Java_com_pluto_h323_stack_PlutoEndPoint_setOnUserInputStringListener(JNIEnv *env, jobject thiz,
                                                                     jlong native_ptr,
                                                                     jobject listener) {
    env->GetJavaVM(&jvm);
    storedEnv = env;
    nativeInterface->setOnUserInputStringCallback(env, listener);
}

extern "C"
JNIEXPORT jstring JNICALL
Java_com_pluto_h323_stack_PlutoEndPoint_makeCall(JNIEnv *env, jobject thiz,
                                                            jlong native_ptr,
                                                            jstring local_id,
                                                            jstring remote_id,
                                                            jstring ipaddress,
                                                            jint port) {
    (void) env;
    (void) thiz;
    if(native_ptr != 0) {
        char *c_local_id = (char *) env->GetStringUTFChars(local_id, nullptr);
        char *c_remote_id = (char *) env->GetStringUTFChars(remote_id, nullptr);
        char *c_ip_address = (char *) env->GetStringUTFChars(ipaddress, nullptr);

        PlutoEndPoint *ep = *(PlutoEndPoint **) &native_ptr;
        std::string nativeString = ep->TryMakeCall(c_local_id,
                                                c_remote_id,
                                                c_ip_address,
                                                port);
        return env->NewStringUTF(nativeString.c_str());
    }
    return env->NewStringUTF("failed"); // return nothing
}


extern "C"
JNIEXPORT void JNICALL
Java_com_pluto_h323_stack_PlutoEndPoint_answerCall(JNIEnv *env, jobject thiz, jlong native_ptr,
                                                   jstring token) {
    (void) env;
    (void) thiz;
    if(native_ptr != 0) {
        char *c_token = (char *) env->GetStringUTFChars(token, nullptr);
        PlutoEndPoint *ep = *(PlutoEndPoint **) &native_ptr;
        ep->AcceptCall(c_token);
    }
}

extern "C"
JNIEXPORT void JNICALL
Java_com_pluto_h323_stack_PlutoEndPoint_hangupCall(JNIEnv *env, jobject thiz, jlong native_ptr,
                                                  jstring token) {
    (void) env;
    (void) thiz;
    if(native_ptr != 0) {
        char *c_token = (char *) env->GetStringUTFChars(token, nullptr);
        PlutoEndPoint *ep = *(PlutoEndPoint **) &native_ptr;
        ep->HangUpCall(c_token);
    }
}

extern "C"
JNIEXPORT void JNICALL
Java_com_pluto_h323_stack_media_RemoteAudioPlayer_setAudioDecoderCallback(JNIEnv *env, jobject thiz,
                                                                         jlong native_ptr,
                                                                         jobject callback) {
    env->GetJavaVM(&jvm);
    storedEnv = env;
    nativeInterface->getAudioPlayer()->setOnStartCallback(env, callback);
    nativeInterface->getAudioPlayer()->setOnStopCallback(env, callback);
    nativeInterface->getAudioPlayer()->setOnWriteCallback(env, callback);
}


extern "C"
JNIEXPORT void JNICALL
Java_com_pluto_h323_stack_media_LocalAudioReader_setAudioEncoderCallback(JNIEnv *env,
                                                                        jobject thiz,
                                                                        jobject callback) {
    env->GetJavaVM(&jvm);
    storedEnv = env;
    nativeInterface->getAudioRecorder()->setOnStartCallback(env, callback);
    nativeInterface->getAudioRecorder()->setOnStopCallback(env, callback);
    nativeInterface->getAudioRecorder()->setOnReadCallback(env, callback);
}


extern "C"
JNIEXPORT void JNICALL
Java_com_pluto_h323_stack_media_LocalVideoReader_setOnVideoReaderCallback(JNIEnv *env, jobject thiz,
                                                                         jobject callback) {
    env->GetJavaVM(&jvm);
    storedEnv = env;
    nativeInterface->getVideoRecorder()->setOnOpenCallback(env, callback);
    nativeInterface->getVideoRecorder()->setOnCloseCallback(env, callback);
    nativeInterface->getVideoRecorder()->setOnStartCallback(env, callback);
    nativeInterface->getVideoRecorder()->setOnStopCallback(env, callback);
    nativeInterface->getVideoRecorder()->setOnCameraRunningCallback(env, callback);
    nativeInterface->getVideoRecorder()->setOnCameraWidthCallback(env, callback);
    nativeInterface->getVideoRecorder()->setOnCameraHeightCallback(env, callback);
    nativeInterface->getVideoRecorder()->setOnGetMaxFrameLengthCallback(env, callback);
    nativeInterface->getVideoRecorder()->setOnGetFrameDataCallback(env, callback);
}

extern "C"
JNIEXPORT void JNICALL
Java_com_pluto_h323_stack_media_RemoteVideoPlayer_setOnVideoPlayerCallback(JNIEnv *env,
                                                                           jobject thiz,
                                                                           jobject callback) {
    env->GetJavaVM(&jvm);
    storedEnv = env;
    nativeInterface->getVideoPlayer()->setOnOpenCallback(env, callback);
    nativeInterface->getVideoPlayer()->setOnCloseCallback(env, callback);
    nativeInterface->getVideoPlayer()->setOnStartCallback(env, callback);
    nativeInterface->getVideoPlayer()->setOnStopCallback(env, callback);
    nativeInterface->getVideoPlayer()->setOnSetFrameDataCallback(env, callback);
}

void H323_java_callback_on_incoming_call(const char *token) {
    JNIEnv *jniEnv;
    if (nullptr == jvm) {
        __android_log_print(ANDROID_LOG_ERROR, "PTE:", "  No VM");
        return;
    }

    jniEnv = JavaVmAttachThread("H323_java_callback_on_incoming_call", nullptr);
    if(jniEnv) {
        nativeInterface->incomingCallDetected(jniEnv, token);
        JavaVmDetachThread(jniEnv);
    }
}

void H323_java_callback_on_connection_established(const char *token) {
    JNIEnv *jniEnv;
    if (nullptr == jvm) {
        __android_log_print(ANDROID_LOG_ERROR, "PTE:", "  No VM");
        return;
    }

    jniEnv = JavaVmAttachThread("H323_java_callback_on_connection_established", nullptr);
    if(jniEnv) {
        nativeInterface->connectionEstablished(jniEnv, token);
        JavaVmDetachThread(jniEnv);
    }
}

void H323_java_callback_on_connection_cleared(const char *token) {
    JNIEnv *jniEnv;
    if (nullptr == jvm) {
        __android_log_print(ANDROID_LOG_ERROR, "GetEnv:", "  No VM  \n");
        return;
    }

    jniEnv = JavaVmAttachThread("H323_java_callback_on_connection_cleared", nullptr);
    if(jniEnv) {
        nativeInterface->connectionCleared(jniEnv, token);
        JavaVmDetachThread(jniEnv);
    }
}

void H323_java_callback_on_logical_channel_started() {
    JNIEnv *jniEnv;
    if (nullptr == jvm) {
        __android_log_print(ANDROID_LOG_ERROR, "GetEnv:", "  No VM  \n");
        return;
    }

    jniEnv = JavaVmAttachThread("H323_java_callback_on_logical_channel_started", nullptr);
    if(jniEnv) {
        nativeInterface->logicalChannelStarted(jniEnv);
        JavaVmDetachThread(jniEnv);
    }
}

void H323_java_callback_audio_player_start()
{
    JNIEnv *jniEnv = nullptr;
    if (nullptr == jvm) {
        __android_log_print(ANDROID_LOG_ERROR, "PTE:", "  No VM");
        return;
    }
    jniEnv = JavaVmAttachThread("H323_java_callback_audio_player_start", nullptr);
    if(jniEnv) {
        nativeInterface->getAudioPlayer()->onStart(jniEnv);
        JavaVmDetachThread(jniEnv);
    }
}

void H323_java_callback_audio_player_stop()
{
    JNIEnv *jniEnv = nullptr;
    if (nullptr == jvm) {
        __android_log_print(ANDROID_LOG_ERROR, "PTE:", "  No VM");
        return;
    }

    jniEnv = JavaVmAttachThread("H323_java_callback_audio_player_stop", nullptr);
    if(jniEnv) {
        nativeInterface->getAudioPlayer()->onStop(jniEnv);
        JavaVmDetachThread(jniEnv);
    }
}


void H323_java_callback_audio_player_write(const void* buffer, size_t len)
{
    JNIEnv *jniEnv = nullptr;
    if (nullptr == jvm) {
        __android_log_print(ANDROID_LOG_ERROR, "PTE:", "  No VM");
        return;
    }
    jniEnv = JavaVmAttachThread("H323_java_callback_audio_player_write", nullptr);
    if(jniEnv) {
        // 1. Create a direct ByteBuffer from the allocated memory.
        jobject byteBuffer = jniEnv->NewDirectByteBuffer((void *) buffer, len);
        nativeInterface->getAudioPlayer()->onWrite(jniEnv, byteBuffer);
        JavaVmDetachThread(jniEnv);
    }
}

void H323_java_callback_audio_recorder_start()
{
    JNIEnv *jniEnv;
    if (nullptr == jvm) {
        __android_log_print(ANDROID_LOG_ERROR, "PTE:", "  No VM");
        return;
    }
    jniEnv = JavaVmAttachThread("H323_java_callback_audio_recorder_start", nullptr);
    if(jniEnv) {
        nativeInterface->getAudioRecorder()->onStart(jniEnv);
        JavaVmDetachThread(jniEnv);
    }
}

void H323_java_callback_audio_recorder_stop()
{
    JNIEnv *jniEnv;
    if (nullptr == jvm) {
        __android_log_print(ANDROID_LOG_ERROR, "PTE:", "  No VM");
        return;
    }

    jniEnv = JavaVmAttachThread("H323_java_callback_audio_recorder_stop", nullptr);
    if(jniEnv) {
        nativeInterface->getAudioRecorder()->onStop(jniEnv);
        JavaVmDetachThread(jniEnv);
    }
}


int H323_java_callback_audio_recorder_read(const void* buffer, size_t len)
{
    int ret = 0;
    JNIEnv *jniEnv;
    if (nullptr == jvm) {
        __android_log_print(ANDROID_LOG_ERROR, "PTE:", "  No VM");
        return 0;
    }
    jniEnv = JavaVmAttachThread("H323_java_callback_audio_recorder_read", nullptr);
    if(jniEnv) {
        jobject byteBuffer = jniEnv->NewDirectByteBuffer((void *) buffer, len);
        ret = nativeInterface->getAudioRecorder()->onRead(jniEnv, byteBuffer);
        JavaVmDetachThread(jniEnv);
    }

    return ret;
}


bool H323_java_callback_video_recorder_open(int width, int height)
{
    bool ret = false;
    JNIEnv *jniEnv;
    if (nullptr == jvm) {
        __android_log_print(ANDROID_LOG_ERROR, "PTE:", "  No VM");
        return 0;
    }

    jniEnv = JavaVmAttachThread("H323_java_callback_video_recorder_open", nullptr);
    if(jniEnv) {
        ret = nativeInterface->getVideoRecorder()->open(jniEnv, width, height);
        JavaVmDetachThread(jniEnv);
    }
    return ret;
}

bool H323_java_callback_video_recorder_close()
{
    bool ret = false;
    JNIEnv *jniEnv;
    if (nullptr == jvm) {
        __android_log_print(ANDROID_LOG_ERROR, "PTE:", "  No VM");
        return 0;
    }

    jniEnv = JavaVmAttachThread("H323_java_callback_video_recorder_close", nullptr);
    if(jniEnv) {
        ret = nativeInterface->getVideoRecorder()->close(jniEnv);
        JavaVmDetachThread(jniEnv);
    }
    return ret;
}

bool H323_java_callback_video_recorder_start()
{
    bool ret = false;
    JNIEnv *jniEnv;
    if (nullptr == jvm) {
        __android_log_print(ANDROID_LOG_ERROR, "PTE:", "  No VM");
        return 0;
    }

    jniEnv = JavaVmAttachThread("H323_java_callback_video_recorder_start", nullptr);
    if(jniEnv) {
        ret = nativeInterface->getVideoRecorder()->start(jniEnv);
        JavaVmDetachThread(jniEnv);
    }
    return ret;
}

bool H323_java_callback_video_recorder_stop()
{
    bool ret = false;
    JNIEnv *jniEnv;
    if (nullptr == jvm) {
        __android_log_print(ANDROID_LOG_ERROR, "PTE:", "  No VM");
        return 0;
    }

    jniEnv = JavaVmAttachThread("H323_java_callback_video_recorder_stop", nullptr);
    if(jniEnv) {
        ret = nativeInterface->getVideoRecorder()->stop(jniEnv);
        JavaVmDetachThread(jniEnv);
    }
    return ret;
}

extern "C" bool H323_java_callback_video_recorder_is_running()
{
    bool ret = false;
    JNIEnv *jniEnv;
    if (nullptr == jvm) {
        __android_log_print(ANDROID_LOG_ERROR, "PTE:", "  No VM");
        return 0;
    }

    jniEnv = JavaVmAttachThread("H323_java_callback_video_recorder_is_running", nullptr);
    if(jniEnv) {
        ret = nativeInterface->getVideoRecorder()->isRunning(jniEnv);
        JavaVmDetachThread(jniEnv);
    }
    return ret;
}

extern "C" int H323_java_callback_video_recorder_get_width()
{
    int ret = 0;
    JNIEnv *jniEnv;
    if (nullptr == jvm) {
        __android_log_print(ANDROID_LOG_ERROR, "PTE:", "  No VM");
        return 0;
    }

    jniEnv = JavaVmAttachThread("H323_java_callback_video_recorder_get_width", nullptr);
    if(jniEnv) {
        ret = nativeInterface->getVideoRecorder()->getWidth(jniEnv);
        JavaVmDetachThread(jniEnv);
    }
    return ret;
}

extern "C" int H323_java_callback_video_recorder_get_height()
{
    int ret = 0;
    JNIEnv *jniEnv;
    if (nullptr == jvm) {
        __android_log_print(ANDROID_LOG_ERROR, "PTE:", "  No VM");
        return 0;
    }

    jniEnv = JavaVmAttachThread("H323_java_callback_video_recorder_get_height", nullptr);
    if(jniEnv) {
        ret = nativeInterface->getVideoRecorder()->getHeight(jniEnv);
        JavaVmDetachThread(jniEnv);
    }
    return ret;
}

int H323_java_callback_video_recorder_get_max_frame_length()
{
    int ret = 0;
    JNIEnv *jniEnv;
    if (nullptr == jvm) {
        __android_log_print(ANDROID_LOG_ERROR, "PTE:", "  No VM");
        return 0;
    }

    jniEnv = JavaVmAttachThread("H323_java_callback_video_recorder_get_max_frame_length", nullptr);
    if(jniEnv) {
        ret = nativeInterface->getVideoRecorder()->getMaxFrameLength(jniEnv);
        JavaVmDetachThread(jniEnv);
    }
    return ret;
}

int H323_java_callback_video_recorder_get_frame_data(const void* buffer, size_t len)
{
    int ret = 0;
    JNIEnv *jniEnv;
    if (nullptr == jvm) {
        __android_log_print(ANDROID_LOG_ERROR, "PTE:", "  No VM");
        return 0;
    }

    jniEnv = JavaVmAttachThread("H323_java_callback_video_recorder_get_frame_data", nullptr);
    if(jniEnv) {
        jobject byteBuffer = jniEnv->NewDirectByteBuffer((void *) buffer, len);
        ret = nativeInterface->getVideoRecorder()->getFrameData(jniEnv, byteBuffer);
        JavaVmDetachThread(jniEnv);
    }
    return ret;
}


extern "C" bool H323_java_callback_video_player_open(int width, int height)
{
    int ret = 0;
    JNIEnv *jniEnv;
    if (nullptr == jvm) {
        __android_log_print(ANDROID_LOG_ERROR, "PTE:", "  No VM");
        return 0;
    }

    jniEnv = JavaVmAttachThread("H323_java_callback_video_player_stop", nullptr);
    if(jniEnv) {
        ret = nativeInterface->getVideoPlayer()->open(jniEnv, width, height);
        JavaVmDetachThread(jniEnv);
    }
    return ret;
}

extern "C" bool H323_java_callback_video_player_close()
{
    int ret = 0;
    JNIEnv *jniEnv;
    if (nullptr == jvm) {
        __android_log_print(ANDROID_LOG_ERROR, "PTE:", "  No VM");
        return 0;
    }

    jniEnv = JavaVmAttachThread("H323_java_callback_video_player_stop", nullptr);
    if(jniEnv) {
        ret = nativeInterface->getVideoPlayer()->close(jniEnv);
        JavaVmDetachThread(jniEnv);
    }
    return ret;
}

extern "C" bool H323_java_callback_video_player_start()
{
    int ret = 0;
    JNIEnv *jniEnv;
    if (nullptr == jvm) {
        __android_log_print(ANDROID_LOG_ERROR, "PTE:", "  No VM");
        return 0;
    }

    jniEnv = JavaVmAttachThread("H323_java_callback_video_player_stop", nullptr);
    if(jniEnv) {
        ret = nativeInterface->getVideoPlayer()->start(jniEnv);
        JavaVmDetachThread(jniEnv);
    }
    return ret;
}

extern "C" bool H323_java_callback_video_player_stop()
{
    int ret = 0;
    JNIEnv *jniEnv;
    if (nullptr == jvm) {
        __android_log_print(ANDROID_LOG_ERROR, "PTE:", "  No VM");
        return 0;
    }

    jniEnv = JavaVmAttachThread("H323_java_callback_video_player_stop", nullptr);
    if(jniEnv) {
        ret = nativeInterface->getVideoPlayer()->stop(jniEnv);
        JavaVmDetachThread(jniEnv);
    }
    return ret;
}

extern "C" int H323_java_callback_video_recorder_set_frame_data(const void* buffer, size_t len)
{
    int ret = 0;
    JNIEnv *jniEnv;
    if (nullptr == jvm) {
        __android_log_print(ANDROID_LOG_ERROR, "PTE:", "  No VM");
        return 0;
    }

    jniEnv = JavaVmAttachThread("H323_java_callback_video_recorder_set_frame_data", nullptr);
    if(jniEnv) {
        jobject byteBuffer = jniEnv->NewDirectByteBuffer((void *) buffer, len);
        ret = nativeInterface->getVideoPlayer()->setFrameData(jniEnv, byteBuffer);
        JavaVmDetachThread(jniEnv);
    }
    return ret;
}


extern "C" bool H323_java_callback_user_input_string(const char* user_input)
{
    int ret = 0;
    JNIEnv *jniEnv;
    if (nullptr == jvm) {
        __android_log_print(ANDROID_LOG_ERROR, "PTE:", "  No VM");
        return 0;
    }

    jniEnv = JavaVmAttachThread("H323_java_callback_user_input_string", nullptr);
    if(jniEnv) {
        nativeInterface->userInputString(jniEnv, user_input);
        JavaVmDetachThread(jniEnv);
    }
    return 1;
}
