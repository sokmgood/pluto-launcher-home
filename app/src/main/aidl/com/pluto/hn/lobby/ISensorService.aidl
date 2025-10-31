// ISensorService.aidl
package com.pluto.hn.home;

import com.pluto.hn.home.ISensorServiceCallback;

interface ISensorService {
    boolean registerCallback(ISensorServiceCallback callback);
    boolean unregisterCallback(ISensorServiceCallback callback);

    // standard APIs
    int getPort(String name);
    int setDirection(int port, int dir);
    int getValue(int port);
    int setValue(int port, int value);
    String getName(int port);

    void keyLedOn(int index);
    void keyLedOff(int index);
    boolean isKeyLedOn(int index);
    // extender APIs
    int getSensorValue(String name);
    void resetSensors();
}