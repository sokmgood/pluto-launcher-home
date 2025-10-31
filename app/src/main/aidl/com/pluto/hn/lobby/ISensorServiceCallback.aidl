// ISensorServiceCallback.aidl
package com.pluto.hn.home;

// Declare any non-default types here with import statements

interface ISensorServiceCallback {
    oneway void onStatusChanged(int port, String name, int status);
}