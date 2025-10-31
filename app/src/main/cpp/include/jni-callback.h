
#ifndef JNI_CALLBACK_H
#define JNI_CALLBACK_H

#include <jni.h>

class JniCallBackChain {
public:
    JniCallBackChain(jweak jobject, jmethodID pID, jmethodID jmethodId);

    jweak storedListener = nullptr;
    jmethodID storedMethod = nullptr;
    jmethodID storedMethodVal = nullptr;
};

#endif //JNI_CALLBACK_H