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

import androidx.annotation.NonNull;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.util.ArrayList;

public class XResidentIPAddress {
    public String resultCode = "";
    public String resultMsg = "";
    public String numOfRows = "";
    public String pageNo = "";
    public String totalCount = "";
    public String doubleDataFlag = "";
    
    public Data data = new Data();

    public static class Data {
        public String dongCode = "";
        public String hoCode = "";
        public ArrayList<Item> items = new ArrayList<>();
    }
    
    public static class Item {
        public String dongCode;
        public String hoCode;
        public String wallpadIP;
    }

    @NonNull
    @Override
    public String toString() {
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        return gson.toJson(this);
    }
}
