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

public class QSpecificInfoRsp extends QJsonMsg {

    public static final String DATA_ALL="all";
    public static final String DATA_ADDRESS="addressInfo";
    public static final String DATA_ALIAS="alias";
    public static final String DATA_CONTENTS="contentsUseURL";
    public static final String DATA_VOLUME="volume";
    public static final String DATA_BASIC="basicInfo";
    public static final String DATA_INIT_INFO="initInfoFile";

    public static class Data {
        public String SpecificInfoType;
        public Data(String type) {
            this.SpecificInfoType = type;
        }
    }
    public Data data;
    public QSpecificInfoRsp(String type) {
        super(FunctionID.SPECIFIC_INFO_REQ, true);
        data = new Data(type);
    }
}
