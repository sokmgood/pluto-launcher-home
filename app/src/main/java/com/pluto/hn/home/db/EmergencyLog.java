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


package com.pluto.hn.home.db;

import android.content.ContentValues;
import android.provider.BaseColumns;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = EmergencyLog.TABLE_NAME)
public class EmergencyLog {
    public static final String TABLE_NAME = "tbl_emergency_log";

    public static final String COLUMN_ID = BaseColumns._ID;
    public static final String COLUMN_DATETIME = "date_time";
    public static final String COLUMN_TYPE = "emergency_type";
    public static final String COLUMN_NAME = "loc_name";
    public static final String COLUMN_SRV_TYPE = "emergency_srv";
    public static final String COLUMN_SRV_LOC = "location_srv";
    public static final String COLUMN_STATE = "state";
    public static final String COLUMN_CHECKED = "check";

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = COLUMN_ID, index = true)
    public long id;

    @ColumnInfo(name = COLUMN_DATETIME)
    public long dateTime;

    @ColumnInfo(name = COLUMN_TYPE)
    public String emergencyType;

    @ColumnInfo(name = COLUMN_NAME)
    public String locName;

    @ColumnInfo(name = COLUMN_SRV_TYPE)
    public String emergencySrv;

    @ColumnInfo(name = COLUMN_SRV_LOC)
    public String locationSrv;

    @ColumnInfo(name = COLUMN_STATE)
    public String state;

    @ColumnInfo(name = COLUMN_CHECKED, defaultValue = "false")
    public boolean isChecked;

    public static EmergencyLog fromContentValues(ContentValues contentValues) {
        EmergencyLog log = new EmergencyLog();
        if (contentValues.containsKey(COLUMN_ID))
            log.id = contentValues.getAsLong(COLUMN_ID);
        if (contentValues.containsKey(COLUMN_DATETIME))
            log.dateTime = contentValues.getAsLong(COLUMN_DATETIME);
        if (contentValues.containsKey(COLUMN_TYPE))
            log.emergencyType = contentValues.getAsString(COLUMN_TYPE);
        if (contentValues.containsKey(COLUMN_NAME))
            log.locName = contentValues.getAsString(COLUMN_NAME);
        if (contentValues.containsKey(COLUMN_SRV_TYPE))
            log.emergencySrv = contentValues.getAsString(COLUMN_SRV_TYPE);
        if (contentValues.containsKey(COLUMN_SRV_LOC))
            log.locationSrv = contentValues.getAsString(COLUMN_SRV_LOC);
        if (contentValues.containsKey(COLUMN_STATE))
            log.state = contentValues.getAsString(COLUMN_STATE);
        if (contentValues.containsKey(COLUMN_CHECKED))
            log.isChecked = contentValues.getAsBoolean(COLUMN_CHECKED);
        return log;
    }
}
