// IAudioServiceCallback.aidl
package com.pluto.hn.home;

// Declare any non-default types here with import statements

interface IAudioServiceCallback {
    oneway void onPathChanged(int paramIndex);
}