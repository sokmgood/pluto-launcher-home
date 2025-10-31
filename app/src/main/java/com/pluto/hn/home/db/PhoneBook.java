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

/**
 * SMS 번호 를 저장하기 위한 Table
 * androidx.room:room-compiler 를 통해 변환된다.
 *
 * @version 0.5.1
 * @see PhoneBookDao
 * @see Database
 * @see Repository
 */

@Entity(tableName = PhoneBook.TABLE_NAME)
public class PhoneBook {
    
//    public static final String URL = "content://"+ DatabaseProvider.AUTHORITY+"/PhoneBook";
//    public static final Uri CONTENT_URI = Uri.parse(URL);
    
    /**
     * The constant TABLE_NAME.
     */
    public static final String TABLE_NAME = "tb_phone_book";

    /**
     * The constant COLUMN_ID.
     */
    public static final String COLUMN_ID = BaseColumns._ID;
    /**
     * The constant COLUMN_BUILDING.
     */
    public static final String COLUMN_BUILDING = "building";
    /**
     * The constant COLUMN_UNIT.
     */
    public static final String COLUMN_UNIT = "unit";
    /**
     * The constant COLUMN_IP.
     */
    public static final String COLUMN_IP = "ip";
    /**
     * The constant COLUMN_PORT.
     */
    public static final String COLUMN_PORT = "port";

    /**
     * The Id.
     */
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = COLUMN_ID, index=true)
    public long id;

    /**
     * The Type.
     */
    @ColumnInfo(name = COLUMN_BUILDING)
    public String building;

    /**
     * The Name.
     */
    @ColumnInfo(name = COLUMN_UNIT)
    public String unit;

    /**
     * The ip address.
     */
    @ColumnInfo(name = COLUMN_IP)
    public String ip;

    /**
     * The port number.
     */
    @ColumnInfo(name = COLUMN_PORT)
    public String port;

    /**
     * From content values phone book.
     *
     * @param values the values
     * @return the phone book
     */
    public static PhoneBook fromContentValues(ContentValues values) {
        final PhoneBook info = new PhoneBook();
        if (values.containsKey(COLUMN_ID))
            info.id = values.getAsLong(COLUMN_ID);
        if (values.containsKey(COLUMN_BUILDING))
            info.building = values.getAsString(COLUMN_BUILDING);
        if (values.containsKey(COLUMN_UNIT))
            info.unit = values.getAsString(COLUMN_UNIT);
        if (values.containsKey(COLUMN_IP))
            info.ip = values.getAsString(COLUMN_IP);
        if (values.containsKey(COLUMN_PORT))
            info.port = values.getAsString(COLUMN_PORT);
        return info;
    }
}
