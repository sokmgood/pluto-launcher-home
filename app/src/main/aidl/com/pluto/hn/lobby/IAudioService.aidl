// IAudioService.aidl
package com.pluto.hn.home;

import com.pluto.hn.home.IAudioServiceCallback;

interface IAudioService {

    const int CONFIG_NONE = 0;
    const int CONFIG_INIT = 1;
    const int CONFIG_NORMAL = 2;
    const int CONFIG_DOOR1 = 3;
    const int CONFIG_VOIP_SUB = 4;
    const int CONFIG_RECORD = 5;
    const int CONFIG_VOIP = 6;
    const int CONFIG_PSTN_CALL = 7;
    const int CONFIG_PSTN_DTMF = 8;
    const int CONFIG_DOOR_MELODY_ON = 9;
    const int CONFIG_DOOR_MELODY_OFF = 10;
    const int CONFIG_DOOR_TRANSFER = 11;
    const int CONFIG_HANDSET_ON = 12;
    const int CONFIG_HANDSET_OFF = 13;
    const int CONFIG_DOOR1_SUB = 14;
    const int CONFIG_DOOR2 = 15;
    const int CONFIG_DOOR2_SUB = 16;

    const int BRIDGE_UNKNOWN = 0;
    const int BRIDGE_SPK_ONLY = 1;
    const int BRIDGE_SPK_DOOR1 = 2;
    const int BRIDGE_SPK_DOOR2 = 3;
    const int BRIDGE_SPK_SUB = 4;
    const int BRIDGE_DOOR1_SUB = 5;
    const int BRIDGE_DOOR2_SUB = 6;
    const int BRIDGE_DOOR1_MEL = 7;
    const int BRIDGE_DOOR2_MEL = 8;

    boolean registerCallback(IAudioServiceCallback callback);
    boolean unregisterCallback(IAudioServiceCallback callback);

    boolean setConfiguration(int index);
    boolean setBridge(int index);
    int getConfiguration();
    int getBridge();
    int readReg(int reg);
    int writeReg(int reg, int value);

    void speakerCtrl(boolean onoff);
}