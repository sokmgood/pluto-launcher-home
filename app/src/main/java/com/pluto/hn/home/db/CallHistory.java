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

@Entity(tableName = CallHistory.TABLE_NAME)
public class CallHistory {

    public static final String TABLE_NAME = "tbl_call_history";

    public static final String COLUMN_ID = BaseColumns._ID;
    public static final String COLUMN_DATETIME = "date_time";
    public static final String COLUMN_CALL_TYPE = "call_type";
    public static final String COLUMN_LOCAL = "local_type";
    public static final String COLUMN_REMOTE = "remote_type";
    public static final String COLUMN_EVENT_ID = "event_id";
    public static final String COLUMN_PHONE_NUMBER = "phone_number";
    public static final String COLUMN_DURATION = "call_duration";
    public static final String COLUMN_MISSED = "is_missed";
    public static final String COLUMN_INCOMING = "is_incoming";
    public static final String COLUMN_REJECTED = "is_rejected";

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = COLUMN_ID, index = true)
    public long id;

    @ColumnInfo(name = COLUMN_DATETIME)
    public long dateTime;

    @ColumnInfo(name = COLUMN_CALL_TYPE)
    public String callType;

    @ColumnInfo(name = COLUMN_LOCAL)
    public String localType;

    @ColumnInfo(name = COLUMN_REMOTE)
    public String remoteType;

    @ColumnInfo(name = COLUMN_EVENT_ID)
    public long eventId;

    @ColumnInfo(name = COLUMN_PHONE_NUMBER)
    public String phoneNumber;

    @ColumnInfo(name = COLUMN_DURATION)
    public int callDuration;

    @ColumnInfo(name = COLUMN_MISSED)
    public Boolean isMissed;

    @ColumnInfo(name = COLUMN_INCOMING)
    public Boolean isIncoming;

    @ColumnInfo(name = COLUMN_REJECTED)
    public Boolean isRejected;

    public static CallHistory fromContentValues(ContentValues contentValues) {
        CallHistory history = new CallHistory();
        if (contentValues.containsKey(COLUMN_ID))
            history.id = contentValues.getAsLong(COLUMN_ID);
        if (contentValues.containsKey(COLUMN_DATETIME))
            history.dateTime = contentValues.getAsLong(COLUMN_DATETIME);
        if (contentValues.containsKey(COLUMN_CALL_TYPE))
            history.callType = contentValues.getAsString(COLUMN_CALL_TYPE);
        if (contentValues.containsKey(COLUMN_LOCAL))
            history.localType = contentValues.getAsString(COLUMN_LOCAL);
        if (contentValues.containsKey(COLUMN_REMOTE))
            history.remoteType = contentValues.getAsString(COLUMN_REMOTE);
        if (contentValues.containsKey(COLUMN_EVENT_ID))
            history.eventId = contentValues.getAsLong(COLUMN_EVENT_ID);
        if (contentValues.containsKey(COLUMN_PHONE_NUMBER))
            history.phoneNumber = contentValues.getAsString(COLUMN_PHONE_NUMBER);
        if (contentValues.containsKey(COLUMN_DURATION))
            history.callDuration = contentValues.getAsInteger(COLUMN_DURATION);
        if (contentValues.containsKey(COLUMN_MISSED))
            history.isMissed = contentValues.getAsBoolean(COLUMN_MISSED);
        if (contentValues.containsKey(COLUMN_INCOMING))
            history.isIncoming = contentValues.getAsBoolean(COLUMN_INCOMING);
        if (contentValues.containsKey(COLUMN_REJECTED))
            history.isRejected = contentValues.getAsBoolean(COLUMN_REJECTED);
        return history;
    }
}
