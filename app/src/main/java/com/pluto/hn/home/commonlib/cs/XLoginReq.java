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


package com.pluto.hn.home.commonlib.cs;

import java.util.ArrayList;
import java.util.List;

public class XLoginReq extends XJsonMsg {
    public String accessToken;
    public String resultCode;
    public Data data;

    public static class Data {
        public AddressInfo addressInfo;
        public Alias alias;
        public ContentsUseURL contentsUseURL;
        public List<Volume> volume;
        public MidiVolume midiVolume;
        public BasicInfo basicInfo;
        public InitInfoFile initInfoFile;

        public Data() {
            addressInfo = new AddressInfo();
            alias = new Alias();
            contentsUseURL = new ContentsUseURL();
            volume = new ArrayList<>();
            midiVolume = new MidiVolume();
            basicInfo = new BasicInfo();
            initInfoFile = new InitInfoFile();
        }
    }

    public static class AddressInfo {
        public String localServerIP;
        public String localServerPort;
        public String sipServerIP;
        public String sipServerPort;
        public String complexGwServerIP;
        public String complexGwServerPort;
        public String complexApiServerIP;
        public String complexApiServerPort;
        public String guardPhoneIP;
        public String guardPhonePort;
        public String guardPhoneMngOfficeIP;
        public String guardPhoneMngOfficePort;
        public String securityServerIP;
        public String securityServerPort;
    }

    public static class Alias {
        public String lobbyPhoneContact;
        public String guardPhoneContact;
        public String guardPhoneMngOfficeContact;
    }

    public static class ContentsUseURL {
        public String notice = "1";
    }

    public static class Volume {
        public String section;
        public String ANA0;
        public String ANA1;
        public String SIN;
        public String SOUT;
        public String ROUT;
        public String NR;
        public String AGC;
    }
    public static class MidiVolume {
        public String emergency;
        public String normal;
    }
    public static class BasicInfo {
        public String ipAddress;
        public String subnet;
        public String gateway;
        public String dns;
        public String ftpID;
        public String ftpPwd;
    }
    public static class InitInfoFile {
        public String path;
        public String fileName;
        public String encoding;
    }

    public XLoginReq() {
        super();
        data = new Data();
    }
}
