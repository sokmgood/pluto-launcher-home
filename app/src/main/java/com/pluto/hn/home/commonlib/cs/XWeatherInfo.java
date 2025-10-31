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

import com.pluto.hn.home.commonlib.utils.SystemInfo;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

public class XWeatherInfo {

    public static class Header {
        public String protocolVer;
        public String functionID;
        public String transactionID;
    }

    public static class AirQuality {
        public String datetime;
        public String mangName;
        public String so2Value;
        public String coValue;
        public String o3Value;
        public String no2Value;
        public String pm10Value;
        public String pm10Value24;
        public String pm25Value;
        public String pm25Value24;
        public String khaiValue;
        public String khaiGrade;
        public String so2Grade;
        public String coGrade;
        public String o3Grade;
        public String no2Grade;
        public String pm10Grade;
        public String pm25Grade;
        public String pm10Grade1h;
        public String pm25Flag;
    }

    public static class DailyWeather {
        public String datetime;
        public String rainprob;
        public String raintype;
        public String rainfall;
        public String humidity;
        public String snowfall;
        public String sky;
        public String temperature;
        public String temperatureMin;
        public String temperatureMax;
        public String windspeedEW;
        public String windspeedSN;
        public String waves;
        public String winddir;
        public String windspeed;
    }

    public static class Data {
        public AirQuality air;
        public DailyWeather today;
        public DailyWeather day01;
        public DailyWeather day02;
        public DailyWeather day03;
    }

    public Header header;
    public String resultCode;
    public Data data;

    @NonNull
    public String toString() {
        if(SystemInfo.isEmulator()) {
            Gson gson = new GsonBuilder().setPrettyPrinting().create();
            return gson.toJson(this);
        }
        return new Gson().toJson(this);
    }
}
