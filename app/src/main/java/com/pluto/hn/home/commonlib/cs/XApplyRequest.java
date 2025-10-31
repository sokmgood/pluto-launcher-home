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

public class XApplyRequest extends XJsonMsg {
    public String resultCode;
    public Data data;
    public static class Data {
        public String timestamp;
        public String applyType;
        public String targetURL;
        public String ftpID;
        public String ftpPwd;
        public List<ApplyFile> applyFile;
        public Data() {
            applyFile = new ArrayList<>();
        }
    }

    public static class ApplyFile {
        public String application;
        public String packageName;
        public String version;
        public String fileName;
    }

    public XApplyRequest() {
        super();
        data = new Data();
    }
}
