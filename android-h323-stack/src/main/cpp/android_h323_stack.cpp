// Write C++ code here.
//
// Do not forget to dynamically load the C++ library into your application.
//
// For instance,
//
// In MainActivity.java:
//    static {
//       System.loadLibrary("android_h323_stack");
//    }
//
// Or, in MainActivity.kt:
//    companion object {
//      init {
//         System.loadLibrary("android_h323_stack")
//      }
//    }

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
#include <jni.h>

#define FREE_PTR(ptr) if(ptr != nullptr) { delete ptr; ptr = nullptr; }

H323JniCallBack::H323JniCallBack(jweak jobject, jmethodID jID, jmethodID jmethodId) {
    storedListener = jobject;
    storedMethod = jID;
    storedMethodVal = jmethodId;
}

H323JniCallBack * H323JniCallBack::GetCallBack(JNIEnv *jenv,
                                               jobject callback,
                                               const char* name,
                                               const char* sig)
{
    jweak jListener = jenv->NewWeakGlobalRef(callback);
    jclass callbackInterface = jenv->GetObjectClass(jListener);
    jmethodID savedMethod = jenv->GetMethodID(callbackInterface, name, sig);
    return new H323JniCallBack(jListener,
                               savedMethod,
                               nullptr);
}

//-------------------------------------------------------------------------------------------------//

PlutoAndroidAudio::PlutoAndroidAudio(bool player)
: is_player(player)
, onStartCallback(nullptr)
, onStopCallback(nullptr)
, onWriteCallback(nullptr)
, onReadCallback(nullptr)
{

}

PlutoAndroidAudio::~PlutoAndroidAudio()
{
    FREE_PTR(onStartCallback);
    FREE_PTR(onStopCallback);
    FREE_PTR(onWriteCallback);
    FREE_PTR(onReadCallback);
}
void PlutoAndroidAudio::onStart(JNIEnv *jenv)
{
    if(onStartCallback) {
        jenv->CallVoidMethod(onStartCallback->storedListener,
                             onStartCallback->storedMethod, nullptr);
    }
}

void PlutoAndroidAudio::onStop(JNIEnv *jenv)
{
    if(onStopCallback) {
        jenv->CallVoidMethod(onStopCallback->storedListener,
                             onStopCallback->storedMethod, nullptr);
    }
}

void PlutoAndroidAudio::onWrite(JNIEnv *jenv, jobject bytebuffer)
{
    if(onWriteCallback && isPlayer()) {
        jenv->CallVoidMethod(onWriteCallback->storedListener,
                                  onWriteCallback->storedMethod, bytebuffer);
    }
}

int PlutoAndroidAudio::onRead(JNIEnv *jenv, jobject bytebuffer)
{
    if(onReadCallback && !isPlayer()) {
        return jenv->CallIntMethod(onReadCallback->storedListener,
                             onReadCallback->storedMethod, bytebuffer);
    }
    return 0;
}

void PlutoAndroidAudio::setOnStartCallback(JNIEnv *jenv, jobject callback)
{
    FREE_PTR(onStartCallback);
    onStartCallback = H323JniCallBack::GetCallBack(jenv, callback,
                                                   "onStart",
                                                   "()V");
}
void PlutoAndroidAudio::setOnStopCallback(JNIEnv *jenv, jobject callback)
{
    FREE_PTR(onStopCallback);
    onStopCallback = H323JniCallBack::GetCallBack(jenv, callback,
                                                  "onStop",
                                                  "()V");
}
void PlutoAndroidAudio::setOnWriteCallback(JNIEnv *jenv, jobject callback)
{
    FREE_PTR(onWriteCallback);
    onWriteCallback = H323JniCallBack::GetCallBack(jenv, callback,
                                                   "onWrite",
                                                   "(Ljava/nio/ByteBuffer;)V");
}
void PlutoAndroidAudio::setOnReadCallback(JNIEnv *jenv, jobject callback)
{
    FREE_PTR(onReadCallback);
    onReadCallback = H323JniCallBack::GetCallBack(jenv, callback,
                                                  "onRead",
                                                  "(Ljava/nio/ByteBuffer;)I");
}

//-------------------------------------------------------------------------------------------------//

PlutoAndroidVideo::PlutoAndroidVideo(bool player)
: is_player(player)
, onOpenCallback(nullptr)
, onCloseCallback(nullptr)
, onStartCallback(nullptr)
, onStopCallback(nullptr)
, onIsCameraRunningCallback(nullptr)
, onGetCameraWidthCallback(nullptr)
, onGetCameraHeightCallback(nullptr)
, onGetMaxFrameLengthCallback(nullptr)
, onGetFrameDataCallback(nullptr)
, onSetFrameDataCallback(nullptr)
{

}

PlutoAndroidVideo::~PlutoAndroidVideo()
{
    FREE_PTR(onOpenCallback);
    FREE_PTR(onCloseCallback);
    FREE_PTR(onStartCallback);
    FREE_PTR(onStopCallback);
    FREE_PTR(onIsCameraRunningCallback);
    FREE_PTR(onGetCameraWidthCallback);
    FREE_PTR(onGetCameraHeightCallback);
    FREE_PTR(onGetMaxFrameLengthCallback);
    FREE_PTR(onGetFrameDataCallback);
    FREE_PTR(onSetFrameDataCallback);
}

bool PlutoAndroidVideo::open(JNIEnv *jenv, int width, int height)
{
    if(onOpenCallback) {
        return jenv->CallBooleanMethod(onOpenCallback->storedListener,
                                       onOpenCallback->storedMethod,
                                       width, height);
    }
    return false;
}

bool PlutoAndroidVideo::close(JNIEnv *jenv)
{
    if(onCloseCallback) {
        return jenv->CallBooleanMethod(onCloseCallback->storedListener,
                                       onCloseCallback->storedMethod);
    }
    return false;
}

bool PlutoAndroidVideo::start(JNIEnv *jenv)
{
    if(onStartCallback) {
        return jenv->CallBooleanMethod(onStartCallback->storedListener,
                                       onStartCallback->storedMethod);
    }
    return false;
}

bool PlutoAndroidVideo::stop(JNIEnv* jenv)
{
    if(onStopCallback) {
        return jenv->CallBooleanMethod(onStopCallback->storedListener,
                                       onStopCallback->storedMethod);
    }
    return false;
}

bool PlutoAndroidVideo::isRunning(JNIEnv *jenv)
{
    if(onIsCameraRunningCallback) {
        return jenv->CallBooleanMethod(onIsCameraRunningCallback->storedListener,
                                       onIsCameraRunningCallback->storedMethod);
    }
    return false;
}

int PlutoAndroidVideo::getWidth(JNIEnv *jenv)
{
    int width = 0;
    if(onGetCameraWidthCallback) {
        width = jenv->CallIntMethod(onGetCameraWidthCallback->storedListener,
                                   onGetCameraWidthCallback->storedMethod);
        //ALOGD("camera Width : %d", width);
    }
    return width;
}

int PlutoAndroidVideo::getHeight(JNIEnv *jenv)
{
    int height = 0;
    if(onGetCameraHeightCallback) {
        height = jenv->CallIntMethod(onGetCameraHeightCallback->storedListener,
                                   onGetCameraHeightCallback->storedMethod);
        //ALOGD("camera Height : %d", height);
    }
    return height;
}

int PlutoAndroidVideo::getMaxFrameLength(JNIEnv *jenv)
{
    if(onGetMaxFrameLengthCallback) {
        return jenv->CallIntMethod(onGetMaxFrameLengthCallback->storedListener,
                                   onGetMaxFrameLengthCallback->storedMethod);
    }
    return 0;
}

int PlutoAndroidVideo::getFrameData(JNIEnv* jenv, jobject byteBuffer)
{
    int bytes = 0;
    if(onGetFrameDataCallback && !isPlayer()) {
        bytes = jenv->CallIntMethod(onGetFrameDataCallback->storedListener,
                                   onGetFrameDataCallback->storedMethod,
                                   byteBuffer);
        //ALOGD("[VideoInput] getFrameData: %d", bytes);
    }
    return bytes;
}

int PlutoAndroidVideo::setFrameData(JNIEnv* jenv, jobject byteBuffer)
{
    if(onSetFrameDataCallback && isPlayer()) {
        return jenv->CallIntMethod(onSetFrameDataCallback->storedListener,
                                   onSetFrameDataCallback->storedMethod,
                                   byteBuffer);
    }
    return 0;
}

void PlutoAndroidVideo::setOnOpenCallback(JNIEnv *jenv, jobject callback)
{
    FREE_PTR(onOpenCallback);
    onOpenCallback = H323JniCallBack::GetCallBack(jenv,
                                                  callback,
                                                  "onOpen",
                                                  "(II)Z");
}

void PlutoAndroidVideo::setOnCloseCallback(JNIEnv *jenv, jobject callback)
{
    FREE_PTR(onCloseCallback);
    onCloseCallback = H323JniCallBack::GetCallBack(jenv, callback,
                                                   "onClose",
                                                   "()Z");

}

void PlutoAndroidVideo::setOnStartCallback(JNIEnv *jenv, jobject callback)
{
    FREE_PTR(onStartCallback);
    onStartCallback = H323JniCallBack::GetCallBack(jenv,
                                                   callback,
                                                   "onStart",
                                                   "()Z");
}

void PlutoAndroidVideo::setOnStopCallback(JNIEnv *jenv, jobject callback)
{
    FREE_PTR(onStopCallback);
    onStopCallback = H323JniCallBack::GetCallBack(jenv,
                                                  callback,
                                                  "onStop",
                                                  "()Z");
}

void PlutoAndroidVideo::setOnCameraRunningCallback(JNIEnv *jenv, jobject callback)
{
    FREE_PTR(onIsCameraRunningCallback);
    onIsCameraRunningCallback = H323JniCallBack::GetCallBack(jenv,
                                                             callback,
                                                             "isRunning",
                                                             "()Z");
}

void PlutoAndroidVideo::setOnCameraWidthCallback(JNIEnv *jenv, jobject callback)
{
    FREE_PTR(onGetCameraWidthCallback);
    onGetCameraWidthCallback = H323JniCallBack::GetCallBack(jenv,
                                                            callback,
                                                            "onGetCameraWidth",
                                                            "()I");
}

void PlutoAndroidVideo::setOnCameraHeightCallback(JNIEnv *jenv, jobject callback)
{
    FREE_PTR(onGetCameraHeightCallback);
    onGetCameraHeightCallback = H323JniCallBack::GetCallBack(jenv,
                                                            callback,
                                                            "onGetCameraHeight",
                                                            "()I");
}


void PlutoAndroidVideo::setOnGetMaxFrameLengthCallback(JNIEnv *jenv, jobject callback)
{
    FREE_PTR(onGetMaxFrameLengthCallback);
    onGetMaxFrameLengthCallback = H323JniCallBack::GetCallBack(jenv,
                                                               callback,
                                                               "onGetMaxFrameLength",
                                                               "()I");
}

void PlutoAndroidVideo::setOnGetFrameDataCallback(JNIEnv *jenv, jobject callback)
{
    FREE_PTR(onGetFrameDataCallback);
    onGetFrameDataCallback = H323JniCallBack::GetCallBack(jenv,
                                                          callback,
                                                          "onGetFrameData",
                                                          "(Ljava/nio/ByteBuffer;)I");
}

void PlutoAndroidVideo::setOnSetFrameDataCallback(JNIEnv *jenv, jobject callback)
{
    FREE_PTR(onSetFrameDataCallback);
    onSetFrameDataCallback = H323JniCallBack::GetCallBack(jenv,
                                                          callback,
                                                          "onSetFrameData",
                                                          "(Ljava/nio/ByteBuffer;)I");
}

//-------------------------------------------------------------------------------------------------//


H323StackInterface *singleToneInstance = nullptr;

H323StackInterface *H323StackInterface::getInstance()
{
    if(singleToneInstance == nullptr) {
        singleToneInstance = new H323StackInterface();
    }
    return singleToneInstance;
}

void H323StackInterface::destroy()
{
    if(singleToneInstance != nullptr) {
        delete singleToneInstance;
        singleToneInstance = nullptr;
    }
}

H323StackInterface::H323StackInterface()
: onIncomingCallDetected(nullptr)
, onConnectionEstablished(nullptr)
, onConnectionCleared(nullptr)
, onStartLogicalChannel(nullptr)
, onUserInputString(nullptr)
, audioPlayer(nullptr)
, audioRecorder(nullptr)
, videoPlayer(nullptr)
, videoRecorder(nullptr)
{
    audioPlayer = new PlutoAndroidAudio(true);
    audioRecorder = new PlutoAndroidAudio(false);

    videoPlayer = new PlutoAndroidVideo(true);
    videoRecorder = new PlutoAndroidVideo(false);
}

H323StackInterface::~H323StackInterface()
{
    FREE_PTR(onIncomingCallDetected);
    FREE_PTR(onConnectionEstablished);
    FREE_PTR(onConnectionCleared);
    FREE_PTR(onStartLogicalChannel);
    FREE_PTR(onUserInputString);
    FREE_PTR(audioPlayer);
    FREE_PTR(audioRecorder);
}

void H323StackInterface::incomingCallDetected(JNIEnv *jenv, const char* token)
{
    if(onIncomingCallDetected) {
        jenv->CallVoidMethod(onIncomingCallDetected->storedListener,
                             onIncomingCallDetected->storedMethod,
                             jenv->NewStringUTF(token));
    }
}

void H323StackInterface::connectionEstablished(JNIEnv *jenv, const char *token)
{
    if(onConnectionEstablished) {
        jenv->CallVoidMethod(onConnectionEstablished->storedListener,
                             onConnectionEstablished->storedMethod,
                             jenv->NewStringUTF(token));
    }
}
void H323StackInterface::connectionCleared(JNIEnv *jenv, const char *token)
{
    if(onConnectionCleared) {
        jenv->CallVoidMethod(onConnectionCleared->storedListener,
                             onConnectionCleared->storedMethod,
                             jenv->NewStringUTF(token));
    }
}

void H323StackInterface::logicalChannelStarted(JNIEnv *jenv)
{
    if(onStartLogicalChannel) {
        jenv->CallVoidMethod(onStartLogicalChannel->storedListener,
                             onStartLogicalChannel->storedMethod);
    }
}

void H323StackInterface::userInputString(JNIEnv *jenv, const char *str)
{
    if(onUserInputString) {
        jenv->CallVoidMethod(onUserInputString->storedListener,
                             onUserInputString->storedMethod,
                             jenv->NewStringUTF(str));
    }
}


void H323StackInterface::setOnIncomingCallCallback(JNIEnv *jenv, jobject callback)
{
    FREE_PTR(onIncomingCallDetected);
    onIncomingCallDetected = H323JniCallBack::GetCallBack(jenv, callback,
                                                          "onIncomingCallDetected",
                                                          "(Ljava/lang/String;)V");
}

void H323StackInterface::setOnConnectionEstablishedCallback(JNIEnv *jenv, jobject callback)
{
    FREE_PTR(onConnectionEstablished);
    onConnectionEstablished = H323JniCallBack::GetCallBack(jenv, callback,
                                                            "onConnectionEstablished",
                                                            "(Ljava/lang/String;)V");
}

void H323StackInterface::setOnConnectionClearedCallback(JNIEnv *jenv, jobject callback)
{
    FREE_PTR(onConnectionCleared);
    onConnectionCleared = H323JniCallBack::GetCallBack(jenv, callback,
                                                        "onConnectionCleared",
                                                        "(Ljava/lang/String;)V");
}

void H323StackInterface::setOnStartLogicalChannelCallback(JNIEnv *jenv, jobject callback)
{
    FREE_PTR(onStartLogicalChannel);
    onStartLogicalChannel = H323JniCallBack::GetCallBack(jenv, callback,
                                                           "onStartLogicalChannel",
                                                           "()V");
}


void H323StackInterface::setOnUserInputStringCallback(JNIEnv *jenv, jobject callback)
{
    FREE_PTR(onUserInputString);
    onUserInputString = H323JniCallBack::GetCallBack(jenv, callback,
                                                     "onUserInputString",
                                                     "(Ljava/lang/String;)V");
}

