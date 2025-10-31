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

@Entity(tableName = Password.TABLE_NAME)
public class Password {

    public static final String TABLE_NAME = "tbl_passwords";

    public static final String COLUMN_ID = BaseColumns._ID;
    public static final String COLUMN_DATETIME = "date_time";
    public static final String COLUMN_BUILDING = "building";
    public static final String COLUMN_UNIT = "unit";
    public static final String COLUMN_PASSWORD = "password";
    public static final String COLUMN_SAVED_BY = "saved_by";

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = COLUMN_ID, index = true)
    public long id;

    @ColumnInfo(name = COLUMN_DATETIME)
    public long dateTime;

    @ColumnInfo(name = COLUMN_BUILDING)
    public String building;

    @ColumnInfo(name = COLUMN_UNIT)
    public String unit;

    @ColumnInfo(name = COLUMN_PASSWORD)
    public String password;

    @ColumnInfo(name = COLUMN_SAVED_BY)
    public String saved_by;

    public static Password fromContentValues(ContentValues contentValues) {
        Password history = new Password();
        if (contentValues.containsKey(COLUMN_ID))
            history.id = contentValues.getAsLong(COLUMN_ID);
        if (contentValues.containsKey(COLUMN_DATETIME))
            history.dateTime = contentValues.getAsLong(COLUMN_DATETIME);
        if (contentValues.containsKey(COLUMN_BUILDING))
            history.building = contentValues.getAsString(COLUMN_BUILDING);
        if (contentValues.containsKey(COLUMN_UNIT))
            history.unit = contentValues.getAsString(COLUMN_UNIT);
        if (contentValues.containsKey(COLUMN_PASSWORD))
            history.password = contentValues.getAsString(COLUMN_PASSWORD);
        if (contentValues.containsKey(COLUMN_SAVED_BY))
            history.saved_by = contentValues.getAsString(COLUMN_SAVED_BY);
        return history;
    }
}
