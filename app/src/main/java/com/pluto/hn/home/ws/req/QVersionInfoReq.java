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

import java.util.ArrayList;
import java.util.List;

public class QVersionInfoReq extends QJsonMsg {
    public Data data;

    public static class Data {
        public List<VersionInfo> versionInfo;
        public Data() {
            versionInfo = new ArrayList<>();
        }
    }

    public static class VersionInfo {
        public String fileType;
        public String fileName;
        public String fileDesc;
        public VersionInfo() { }
        public VersionInfo(String type, String name, String desc) {
            this.fileType = type;
            this.fileName = name;
            this.fileDesc = desc;
        }
    }

    public QVersionInfoReq(boolean resultOk) {
        super(FunctionID.VERSION_INFO_REQ, resultOk);
        data= new Data();
        resultCode = resultOk ? "OK" : "FAIL";
    }

    public QVersionInfoReq(boolean resultOk, String tid) {
        super(FunctionID.VERSION_INFO_REQ, resultOk, tid);
        data= new Data();
        resultCode = resultOk ? "OK" : "FAIL";
    }

    public void addVersionInfo(String fileType, String fileName, String fileDesc) {
        data.versionInfo.add(new VersionInfo(fileType, fileName, fileDesc));
    }
}
