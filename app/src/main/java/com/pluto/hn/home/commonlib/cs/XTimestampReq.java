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

/*
6.11.2	시간 정보 요청 결과(응답)
    TimestampReq
        resultCode			정보수신 결과	OK: 성공 FAIL: 실패
	    data
	        timestamp		현재시간	2001-12-31T12:00:00
 */

public class XTimestampReq extends XJsonMsg {
    public String resultCode;
    public Data data;

    public static class Data {
        public String timestamp;
    }

    public XTimestampReq() {
        super();
        data = new Data();
    }
}
