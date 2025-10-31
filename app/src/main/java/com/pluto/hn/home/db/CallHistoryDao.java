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

import android.database.Cursor;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

@Dao
public interface CallHistoryDao {

    //Create
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(CallHistory history);

    //Read
    @Query("SELECT COUNT(*) FROM " +  CallHistory.TABLE_NAME)
    int count();

    //Read
    @Query("SELECT * FROM " +  CallHistory.TABLE_NAME + " ORDER BY " + CallHistory.COLUMN_DATETIME + " DESC")
    Cursor loadAll();

    @Query("SELECT * FROM " +  CallHistory.TABLE_NAME + " WHERE " + CallHistory.COLUMN_ID + "=:id ")
    Cursor load(long id);

    @Update
    int update(CallHistory history);

    @Delete
    int delete(CallHistory history);

    @Query("DELETE FROM " +  CallHistory.TABLE_NAME + " WHERE " + CallHistory.COLUMN_ID + "=:id ")
    int delete(long id);

    @Query("DELETE FROM " +  CallHistory.TABLE_NAME + " WHERE :selection")
    int delete(String selection);

    @Query("DELETE FROM " + CallHistory.TABLE_NAME)
    void deleteAll();

    @Query("SELECT * FROM " +  CallHistory.TABLE_NAME + " ORDER BY " + CallHistory.COLUMN_DATETIME + " ASC LIMIT 1")
    CallHistory getFirst();


}
