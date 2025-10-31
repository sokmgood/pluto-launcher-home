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

@Entity(tableName = VisitorVideo.TABLE_NAME)
public class VisitorVideo {
    public static final String TABLE_NAME = "tb_visitor_video2";

    public static final String COLUMN_ID = BaseColumns._ID;
    public static final String COLUMN_TYPE = "type";    //
    public static final String COLUMN_EVENT_ID = "event_id"; // call history id
    public static final String COLUMN_DATETIME = "date_time";
    public static final String COLUMN_PATH  = "path";   // 경로
    public static final String COLUMN_MISSED  = "is_missed";
    public static final String COLUMN_NEW = "is_new";

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = COLUMN_ID, index=true)
    public long id;

    @ColumnInfo(name = COLUMN_DATETIME, index=true)
    public long dateTime;

    @ColumnInfo(name = COLUMN_EVENT_ID, index=true)
    public long event_id;

    @ColumnInfo(name = COLUMN_TYPE)
    public String type;

    @ColumnInfo(name = COLUMN_PATH)
    public String path;

    @ColumnInfo(name = COLUMN_MISSED)
    public Boolean isMissed;

    @ColumnInfo(name = COLUMN_NEW)
    public Boolean isNew;

    public static VisitorVideo fromContentValues(ContentValues values) {
        final VisitorVideo info = new VisitorVideo();
        if (values.containsKey(COLUMN_ID))
            info.id = values.getAsLong(COLUMN_ID);
        if (values.containsKey(COLUMN_DATETIME))
            info.dateTime = values.getAsLong(COLUMN_DATETIME);
        if (values.containsKey(COLUMN_EVENT_ID))
            info.event_id = values.getAsLong(COLUMN_EVENT_ID);
        if (values.containsKey(COLUMN_TYPE))
            info.type = values.getAsString(COLUMN_TYPE);
        if (values.containsKey(COLUMN_PATH))
            info.path = values.getAsString(COLUMN_PATH);
        if (values.containsKey(COLUMN_MISSED))
            info.isMissed = values.getAsBoolean(COLUMN_MISSED);
        if (values.containsKey(COLUMN_NEW))
            info.isNew = values.getAsBoolean(COLUMN_NEW);
        return info;
    }
}


