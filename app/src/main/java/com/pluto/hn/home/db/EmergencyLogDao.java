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

import java.util.List;

@Dao
public interface EmergencyLogDao {

    // CREATE
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(EmergencyLog log);

    //Read
    @Query("SELECT COUNT(*) FROM " + EmergencyLog.TABLE_NAME)
    int count();

    @Query("SELECT * FROM " +  EmergencyLog.TABLE_NAME + " ORDER BY " + EmergencyLog.COLUMN_DATETIME )
    Cursor loadAll();

    @Query("SELECT * FROM " +  EmergencyLog.TABLE_NAME + " ORDER BY " + EmergencyLog.COLUMN_DATETIME )
    List<EmergencyLog> getAll();

    @Update
    int update(EmergencyLog log);

    @Delete
    int delete(EmergencyLog log);

    @Query("DELETE FROM " +  EmergencyLog.TABLE_NAME + " WHERE " + EmergencyLog.COLUMN_ID + "=:id ")
    int delete(long id);

    @Query("DELETE FROM " +  EmergencyLog.TABLE_NAME + " WHERE :selection")
    int delete(String selection);

    @Query("DELETE FROM " + EmergencyLog.TABLE_NAME)
    int deleteAll();
}
