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

import com.google.gson.Gson;

import java.util.ArrayList;
import java.util.List;

/**
 * The type X announce list.
 */
public class XAnnounceList{
    /**
     * The Result code.
     */
    public String resultCode = "";
    /**
     * The Result msg.
     */
    public String resultMsg = "";
    /**
     * The Num of rows.
     */
    public String numOfRows="";
    /**
     * The Page no.
     */
    public String pageNo="";
    /**
     * The Total count.
     */
    public String totalCount="";
    /**
     * The Double data flag.
     */
    public String doubleDataFlag="";
    /**
     * The Data.
     */
    public Data data = new Data();

    /**
     * The type Data.
     */
    public static class Data {
        public String noticeTitle;
        public String noticeContent;
        public String startDate;
        public String endDate;
    }


    public String toString() {return new Gson().toJson(this);}
}
