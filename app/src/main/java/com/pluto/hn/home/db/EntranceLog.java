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

@Entity(tableName = EntranceLog.TABLE_NAME)
public class EntranceLog {
    public static final String TABLE_NAME = "tbl_entrance_log";

    public static final String COLUMN_ID = BaseColumns._ID;
    public static final String COLUMN_OCCUR_TIME = "occur_time";
    public static final String COLUMN_LOBBY_IO_USER_TYPE = "lobby_io_user_type";
    public static final String COLUMN_DONG_HO = "dong_ho";
    public static final String COLUMN_CARD_NO = "card_no";
    public static final String COLUMN_ENTRANCE_FLAG = "entrance_flag";

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = COLUMN_ID, index = true)
    public long id;

    @ColumnInfo(name = COLUMN_OCCUR_TIME)
    public long occurTime;

    @ColumnInfo(name = COLUMN_LOBBY_IO_USER_TYPE)
    public String lobbyIOUserType;

    @ColumnInfo(name = COLUMN_DONG_HO)
    public String dongHo;

    @ColumnInfo(name = COLUMN_CARD_NO)
    public String cardNo;

    @ColumnInfo(name = COLUMN_ENTRANCE_FLAG)
    public String entranceFlag;

    public static EntranceLog fromContentValues(ContentValues contentValues) {
        EntranceLog log = new EntranceLog();
        if (contentValues.containsKey(COLUMN_ID))
            log.id = contentValues.getAsLong(COLUMN_ID);
        if (contentValues.containsKey(COLUMN_OCCUR_TIME))
            log.occurTime = contentValues.getAsLong(COLUMN_OCCUR_TIME);
        if (contentValues.containsKey(COLUMN_LOBBY_IO_USER_TYPE))
            log.lobbyIOUserType = contentValues.getAsString(COLUMN_LOBBY_IO_USER_TYPE);
        if (contentValues.containsKey(COLUMN_DONG_HO))
            log.dongHo = contentValues.getAsString(COLUMN_DONG_HO);
        if (contentValues.containsKey(COLUMN_CARD_NO))
            log.cardNo = contentValues.getAsString(COLUMN_CARD_NO);
        if (contentValues.containsKey(COLUMN_ENTRANCE_FLAG))
            log.entranceFlag = contentValues.getAsString(COLUMN_ENTRANCE_FLAG);
        return log;
    }
}
