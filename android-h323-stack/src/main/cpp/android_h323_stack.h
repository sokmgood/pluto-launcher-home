//
// Created by pluto on 2025-03-11.
//

#ifndef ANDROID_H323_STACK_ANDROID_H323_STACK_H
#define ANDROID_H323_STACK_ANDROID_H323_STACK_H

#include <jni.h>
#include <ptlib.h>
#include <h323.h>
#include <h323con.h>
#include <android/log.h>
#include <jni.h>
#include "PlutoEndPoint.h"

#define DEFAULT_VIDEO_WIDTH   640
#define DEFAULT_VIDEO_HEIGHT  480
#define DEFAULT_COLOR_FORMAT "YUV420P"

#define CALL_WITH_EKIGA 0

#define TAG "H323Stack"

class H323JniCallBack {
public:
    H323JniCallBack(jweak jobject, jmethodID jID, jmethodID jmethodId);
    static H323JniCallBack * GetCallBack(JNIEnv *jenv, jobject callback, const char* name, const char* sig);
    jweak storedListener = nullptr;
    jmethodID storedMethod = nullptr;
    jmethodID storedMethodVal = nullptr;
};

class PlutoAndroidAudio {
public:
    PlutoAndroidAudio(bool player);
    virtual ~PlutoAndroidAudio();
    bool isPlayer() { return is_player; }
    void onStart(JNIEnv *jenv);
    void onStop(JNIEnv *jenv);
    void onWrite(JNIEnv *jenv, jobject bytebuffer);
    int onRead(JNIEnv *jenv, jobject bytebuffer);

    void setOnStartCallback(JNIEnv *jenv, jobject callback);
    void setOnStopCallback(JNIEnv *jenv, jobject callback);
    void setOnWriteCallback(JNIEnv *jenv, jobject callback);
    void setOnReadCallback(JNIEnv *jenv, jobject callback);

protected:
    bool is_player;
    H323JniCallBack *onStartCallback;
    H323JniCallBack *onStopCallback;
    H323JniCallBack *onWriteCallback;
    H323JniCallBack *onReadCallback;
};

class PlutoAndroidVideo {
public:
    PlutoAndroidVideo(bool player);
    virtual ~PlutoAndroidVideo();
    bool isPlayer() { return is_player; }

    bool open(JNIEnv *jenv, int width, int height);
    bool close(JNIEnv *jenv);
    bool start(JNIEnv *jenv);
    bool stop(JNIEnv* jenv);
    bool isRunning(JNIEnv *jenv);
    int getWidth(JNIEnv *jenv);
    int getHeight(JNIEnv *jenv);
    int getMaxFrameLength(JNIEnv *jenv);
    int getFrameData(JNIEnv* jenv, jobject byteBuffer);
    int setFrameData(JNIEnv* jenv, jobject byteBuffer);

    void setOnOpenCallback(JNIEnv *jenv, jobject callback);
    void setOnCloseCallback(JNIEnv *jenv, jobject callback);
    void setOnStartCallback(JNIEnv *jenv, jobject callback);
    void setOnStopCallback(JNIEnv *jenv, jobject callback);
    void setOnCameraRunningCallback(JNIEnv *jenv, jobject callback);
    void setOnCameraWidthCallback(JNIEnv *jniEnv, jobject callback);
    void setOnCameraHeightCallback(JNIEnv *jniEnv, jobject callback);
    void setOnGetMaxFrameLengthCallback(JNIEnv *jenv, jobject callback);
    void setOnGetFrameDataCallback(JNIEnv *jenv, jobject callback);
    void setOnSetFrameDataCallback(JNIEnv *jenv, jobject callback);

protected:
    bool is_player;
    H323JniCallBack *onOpenCallback;
    H323JniCallBack *onCloseCallback;
    H323JniCallBack *onStartCallback;
    H323JniCallBack *onStopCallback;
    H323JniCallBack *onIsCameraRunningCallback;
    H323JniCallBack *onGetCameraWidthCallback;
    H323JniCallBack *onGetCameraHeightCallback;
    H323JniCallBack *onGetMaxFrameLengthCallback;
    H323JniCallBack *onGetFrameDataCallback;
    H323JniCallBack *onSetFrameDataCallback;
};

/**
 * singleton class
 */
class H323StackInterface {

public:
    static H323StackInterface *getInstance();
    static void destroy();

    PlutoAndroidAudio *getAudioPlayer() { return audioPlayer; }
    PlutoAndroidAudio *getAudioRecorder()  { return audioRecorder; }
    PlutoAndroidVideo *getVideoPlayer() { return videoPlayer; }
    PlutoAndroidVideo *getVideoRecorder() { return videoRecorder; }

    void incomingCallDetected(JNIEnv *jenv, const char* token);
    void connectionEstablished(JNIEnv *jenv, const char *token);
    void connectionCleared(JNIEnv *jenv, const char *token);
    void logicalChannelStarted(JNIEnv *jenv);
    void userInputString(JNIEnv* jenv, const char* user_input);

    void setOnIncomingCallCallback(JNIEnv *jenv, jobject callback);
    void setOnConnectionEstablishedCallback(JNIEnv *jenv, jobject callback);
    void setOnConnectionClearedCallback(JNIEnv *jenv, jobject callback);
    void setOnStartLogicalChannelCallback(JNIEnv *jenv, jobject callback);
    void setOnUserInputStringCallback(JNIEnv *jenv, jobject callback);

protected:
    H323StackInterface();
    ~H323StackInterface();

    PlutoAndroidAudio *audioPlayer;
    PlutoAndroidAudio *audioRecorder;

    PlutoAndroidVideo *videoPlayer;
    PlutoAndroidVideo *videoRecorder;

    H323JniCallBack *onIncomingCallDetected;
    H323JniCallBack *onConnectionEstablished;
    H323JniCallBack *onConnectionCleared;
    H323JniCallBack *onStartLogicalChannel;
    H323JniCallBack *onUserInputString;

};

#define LOGE(...) do { \
	__android_log_print(ANDROID_LOG_ERROR, TAG, __VA_ARGS__); \
} while(0)

#define LOGW(...) do { \
	__android_log_print(ANDROID_LOG_WARN,  TAG, __VA_ARGS__); \
} while(0)

#define LOGI(...) do { \
	__android_log_print(ANDROID_LOG_INFO,  TAG, __VA_ARGS__); \
} while(0)

#define LOGD(...) do { \
	__android_log_print(ANDROID_LOG_DEBUG, TAG, __VA_ARGS__); \
} while(0)

#define LOGV(...) do { \
	__android_log_print(ANDROID_LOG_VERBOSE, TAG, __VA_ARGS__); \
} while(0)


extern "C" void start_h323_process();

extern "C" void H323_java_callback_on_incoming_call(const char *token);
extern "C" void H323_java_callback_on_connection_established(const char *token);
extern "C" void H323_java_callback_on_connection_cleared(const char *token);
extern "C" void H323_java_callback_on_logical_channel_started();

extern "C" void H323_java_callback_audio_player_start();
extern "C" void H323_java_callback_audio_player_stop();
extern "C" void H323_java_callback_audio_player_write(const void* buffer, size_t len);

extern "C" void H323_java_callback_audio_recorder_start();
extern "C" void H323_java_callback_audio_recorder_stop();
extern "C" int H323_java_callback_audio_recorder_read(const void* buffer, size_t len);

extern "C" bool H323_java_callback_video_recorder_open(int width, int height);
extern "C" bool H323_java_callback_video_recorder_close();
extern "C" bool H323_java_callback_video_recorder_start();
extern "C" bool H323_java_callback_video_recorder_stop();
extern "C" bool H323_java_callback_video_recorder_is_running();
extern "C" int H323_java_callback_video_recorder_get_width();
extern "C" int H323_java_callback_video_recorder_get_height();
extern "C" int H323_java_callback_video_recorder_get_max_frame_length();
extern "C" int H323_java_callback_video_recorder_get_frame_data(const void* buffer, size_t len);

extern "C" bool H323_java_callback_video_player_open(int width, int height);
extern "C" bool H323_java_callback_video_player_close();
extern "C" bool H323_java_callback_video_player_start();
extern "C" bool H323_java_callback_video_player_stop();
extern "C" int H323_java_callback_video_recorder_set_frame_data(const void* buffer, size_t len);
extern "C" bool H323_java_callback_user_input_string(const char* user_input);


#endif //ANDROID_H323_STACK_ANDROID_H323_STACK_H
