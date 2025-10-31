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

/**
 * PART 1
 * 6.2.5 업그레이드 알림
 */
public class QApplyNoti extends QJsonMsg {

    public Data data;

    public static class Data {
        public String timestamp;        // yyyy-mm-dd HH:mm:ss
        public String applyType;        // Update, Restart, Reset
    }

    public QApplyNoti(boolean result) {
        super(FunctionID.APPLY_NOTI, result);
        data = new Data();
    }
}
