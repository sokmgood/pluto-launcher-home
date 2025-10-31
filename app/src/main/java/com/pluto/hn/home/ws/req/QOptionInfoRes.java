/*
 * Copyright (c) 2022-2024 PLUTO.CO,LTD. All rights reserved.
 *
 * This source code is protected by Republic of Korea and International copyright laws.
 * Reproduction and distribution of the source code without written permission of
 * the person who wro is prohibited.
 *
 * 본 소스는 대한민국 저작권 법에 의해 보호를 받는 저작물 이므로
 * 저작권자의 허락 없이 무단 전재와 무단 복제를 엄금 합니다.
 *
 */


package com.pluto.hn.home.ws.req;

import com.pluto.hn.home.commonlib.cs.FunctionID;

public class QOptionInfoRes extends QJsonMsg {
    public Data data;

    public QOptionInfoRes(boolean result, String tid) {
        super(FunctionID.OPTION_INFO_REQ, true, tid);
        data = new Data();
    }

    public QOptionInfoRes(boolean result) {
        super(FunctionID.OPTION_INFO_REQ, true);
        data = new Data();

    }

    public static class Data {
        public CallTime callTime;
        public String usePurposeSet;
        public SoundSet soundSet;
        public ScreenSet screenSet;
        public SystemSet systemSet;
        public PwdSet pwdSet;
        public String autoUpdateSet;

        public Data() {
            callTime = new CallTime();
            soundSet = new SoundSet();
            screenSet = new ScreenSet();
            systemSet = new SystemSet();
            pwdSet = new PwdSet();
        }
    }

    public static class CallTime {
        public String callType;
        public String callTime;
    }

   public static class SoundSet {
       public String phoneCallVolume;
       public String ringtoneVolume;
       public String notiSoundVolume;
       public String alarmSoundVolume;
       public String buttonSoundVolume;
   }

    public static class ScreenSet {
        public String brightness;
        public String timeDisplay;
        public String noticeDisplay;
        public String parcelNoti;
        public String carLocationNoti;
    }

    public static class SystemSet {
        public String doorOpenIO;
        public String doorOpenDetectIO;
        public String sleepTime;
        public String proxiSensorDetect;
        public String proxiSensorfirstKey;
        public String doorOpenTime;
        public String fireInterlock;
    }

    public static class PwdSet {
        public String managerPwd;
        public String lobbyOpenPwd;
        public String screenConfigPwd;
    }

}
