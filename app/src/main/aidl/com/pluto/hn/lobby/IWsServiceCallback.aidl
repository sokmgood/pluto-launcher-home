// IAudioServiceCallback.aidl
package com.pluto.hn.home;

// Declare any non-default types here with import statements

interface IWsServiceCallback {
    oneway void onCSChannelOpened();
    oneway void onCSChannelClosed();
    oneway void onGWChannelOpened();
    oneway void onGWChannelClosed();
    oneway void onMessageReceived(String functionId, String message);
    oneway void onNotificationReceived(int type, in Bundle bundle);
}