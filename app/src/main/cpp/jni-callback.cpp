
#include "jni-callback.h"

JniCallBackChain::JniCallBackChain(jweak jobject, jmethodID jID, jmethodID jmethodId) {
    storedListener = jobject;
    storedMethod = jID;
    storedMethodVal = jmethodId;
}