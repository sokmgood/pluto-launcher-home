/*
 * Copyright (c) 2022-2024 PLUTO.CO,LTD. All rights reserved.
 *
 * This source code is protected by Republic of Korea and International copyright laws.
 * Reproduction and distribution of the source code without written permission of
 * PLUTO. CO, LTD. is prohibited.
 *
 * 본 소스는 대한민국 저작권 법에 의해 보호를 받는 저작물 이므로
 * PLUTO. CO, LTD.의 허락 없이 무단 전재와 무단 복제를 엄금 합니다.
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
public interface QrNumberDao {

    //Create
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(QrNumber history);

    //Read
    @Query("SELECT COUNT(*) FROM " +  QrNumber.TABLE_NAME)
    int count();

    @Query("SELECT * FROM " +  QrNumber.TABLE_NAME + " ORDER BY " + QrNumber.COLUMN_DATETIME + " DESC")
    Cursor loadAll();

    //Read
    @Query("SELECT * FROM " +  QrNumber.TABLE_NAME + " WHERE " + QrNumber.COLUMN_BUILDING + "=:building AND " + QrNumber.COLUMN_UNIT + "=:unit")
    Cursor loadAll(String building, String unit);

    @Query("SELECT * FROM " +  QrNumber.TABLE_NAME + " WHERE " + QrNumber.COLUMN_NUMBER + "=:pwNum")
    Cursor loadAll(String pwNum);

    @Query("SELECT COUNT(*) FROM " +  QrNumber.TABLE_NAME + " WHERE " + QrNumber.COLUMN_BUILDING + "=:building AND " + QrNumber.COLUMN_UNIT + "=:unit")
    int count(String building, String unit);

    @Query("SELECT COUNT(*) FROM " +  QrNumber.TABLE_NAME + " WHERE " + QrNumber.COLUMN_BUILDING + "=:building AND " + QrNumber.COLUMN_UNIT + "=:unit AND " + QrNumber.COLUMN_NUMBER + "=:qrNumber")
    int count(String building, String unit, String qrNumber);

    @Update
    int update(QrNumber qrNumber);

    @Delete
    int delete(QrNumber qrNumber);

    @Query("DELETE FROM " +  QrNumber.TABLE_NAME + " WHERE " + QrNumber.COLUMN_ID + "=:id ")
    int delete(long id);

    @Query("DELETE FROM " +  QrNumber.TABLE_NAME + " WHERE :selection")
    int delete(String selection);

    @Query("DELETE FROM " + QrNumber.TABLE_NAME)
    void deleteAll();

    @Query("SELECT * FROM " +  QrNumber.TABLE_NAME + " ORDER BY " + QrNumber.COLUMN_DATETIME + " ASC LIMIT 1")
    QrNumber getFirst();



}
