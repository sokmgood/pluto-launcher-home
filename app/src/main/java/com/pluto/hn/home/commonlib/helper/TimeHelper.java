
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



package com.pluto.hn.home.commonlib.helper;


import android.text.TextUtils;

import com.pluto.hn.home.commonlib.utils.Logger;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * PtDateTime dt = PtDateTime.current();   // current datetime
 * PtDateTime dt = new PtDateTime("2019.12.12", "yyyy.MM.dd");
 */
public class TimeHelper {
    private static final String TAG = TimeHelper.class.getSimpleName();

    Date mDate;

    public static TimeHelper current() {
        return new TimeHelper(Calendar.getInstance());
    }

    public TimeHelper() {
        mDate = new Date(0);
    }

    public TimeHelper(Date date) { mDate = date; }

    public TimeHelper(String str, String format) {
        mDate = new Date();
        set(str, format);
    }

    public TimeHelper(Calendar calendar) {
        mDate = calendar.getTime();
    }

    public boolean isValid() {
        return mDate.getTime() != 0;
    }

    public Date date() {
        return mDate;
    }

    public long getTime() {
        return mDate.getTime();
    }

    public int getYear() {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(mDate.getTime());
        return calendar.get(Calendar.YEAR);
    }

    public int getMonth() {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(mDate.getTime());
        return calendar.get(Calendar.MONTH) + 1;
    }

    public int getDate() {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(mDate.getTime());
        return calendar.get(Calendar.DATE);
    }

    public int getDayOfWeek() {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(mDate.getTime());
        return calendar.get(Calendar.DAY_OF_WEEK);
    }

    public int getHour(boolean hour_of_day /* 24 hour format */) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(mDate.getTime());
        if(hour_of_day)
            return calendar.get(Calendar.HOUR_OF_DAY);
        else
            return calendar.get(Calendar.HOUR);
    }

    public int getMinute() {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(mDate.getTime());
        return calendar.get(Calendar.MINUTE);
    }

    public int getSecond() {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(mDate.getTime());
        return calendar.get(Calendar.SECOND);
    }

    public TimeHelper addYears(int years) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(mDate.getTime());
        calendar.add(Calendar.YEAR, years);
        mDate = calendar.getTime();
        return this;
    }

    public TimeHelper addMonths(int months) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(mDate.getTime());
        calendar.add(Calendar.MONTH, months);
        mDate = calendar.getTime();
        return this;
    }

    public TimeHelper addDays(int days) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(mDate.getTime());
        calendar.add(Calendar.DATE, days);
        mDate = calendar.getTime();
        return this;
    }

    public TimeHelper addHours(int hours) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(mDate.getTime());
        calendar.add(Calendar.HOUR, hours);
        mDate = calendar.getTime();
        return this;
    }

    public TimeHelper addMinutes(int minutes) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(mDate.getTime());
        calendar.add(Calendar.MINUTE, minutes);
        mDate = calendar.getTime();
        return this;
    }

    public TimeHelper addSeconds(int seconds) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(mDate.getTime());
        calendar.add(Calendar.SECOND, seconds);
        mDate = calendar.getTime();
        return this;
    }


    /**
     * NOTE!!!
     *  hh:mm:ss -> 12 hour
     *  HH:mm:ss -> 24 hour
     *
     * @param format
     * @return
     */
    public String toString(String format) {
       return new SimpleDateFormat(format, Locale.getDefault()).format(mDate);
    }

    public boolean set(String str, String format) {
        if(!StringHelper.isEmpty(str) && !StringHelper.isEmpty(format)) { // jyahn added for reducing exception error
            try {
                mDate = new SimpleDateFormat(format, Locale.getDefault()).parse(str);
                return true;
            } catch (Exception e) {
                e.printStackTrace();
                mDate.setTime(0);
                return false;
            }
        }
        return false;
    }

    public static String nowToString(String format) {
        Calendar calendar = Calendar.getInstance();
        TimeHelper now = new TimeHelper(calendar.getTime());
        return now.toString(format);
    }

    public static long stringToDate(String date, String format) {
        if(!StringHelper.isEmpty(date) && !StringHelper.isEmpty(format)) { // jyahn added for reducing exception error
            try {
                TimeHelper dateTime = new TimeHelper();
                dateTime.set(date, format);
                return dateTime.getDate();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return 0;
    }

    public static long stringToLong(String date, String format) {
        if(!TextUtils.isEmpty(date) && !TextUtils.isEmpty(format)) { // jyahn added for reducing exception error
            try {
                TimeHelper dateTime = new TimeHelper();
                dateTime.set(date, format);
                return dateTime.getTime();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return 0;
    }

    public static String dateToString(Date date, String format) {
        if(date != null) {
            if (!StringHelper.isEmpty(format)) {
                TimeHelper dateTime = new TimeHelper(date);
                return dateTime.toString(format);
            }
        }
        return "";
    }

    public static String timeInMillisToString(long timeInMillis, String format) {
        if(timeInMillis > 0 && !TextUtils.isEmpty(format)) { // jyahn added for reducing exception error
            try {
                Calendar cal = Calendar.getInstance();
                cal.setTimeInMillis(timeInMillis);
                TimeHelper dateTime = new TimeHelper(cal.getTime());
                return dateTime.toString(format);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return "";
    }


    public static void test() {
        TimeHelper dt = new TimeHelper("2019-01-02 15:34:56", "yyyy-MM-dd HH:mm:ss");
        Logger.i(TAG, dt.toString("yyyy-MM-dd") );
        Logger.i(TAG, "hh:mm -> " + dt.toString("yyyy-MM-dd hh:mm:ss") );
        Logger.i(TAG, "HH:mm -> " + dt.toString("yyyy-MM-dd HH:mm:ss") );
    }
}

