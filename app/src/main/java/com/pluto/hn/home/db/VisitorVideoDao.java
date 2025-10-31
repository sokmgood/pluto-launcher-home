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

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface VisitorVideoDao {

    // CREATE
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(VisitorVideo record);

    // READ
    @Query("SELECT COUNT(*) FROM " + VisitorVideo.TABLE_NAME)
    int count();

    @Query("SELECT * FROM " + VisitorVideo.TABLE_NAME + " ORDER BY " + VisitorVideo.COLUMN_DATETIME + " ASC")
    Cursor loadAll();

    @Query("SELECT * FROM " + VisitorVideo.TABLE_NAME + " WHERE " + VisitorVideo.COLUMN_ID + "=:id ")
    Cursor load(long id);

    @Query("SELECT * FROM " + VisitorVideo.TABLE_NAME + " ORDER BY " + VisitorVideo.COLUMN_DATETIME + " ASC")
    LiveData<List<VisitorVideo>> selectLive();

    // UPDATE
    @Update
    int update(VisitorVideo record);

    // DELETE
    @Delete
    int delete(VisitorVideo record);

    @Delete
    int delete(List<VisitorVideo> records);

    @Query("DELETE FROM " +  VisitorVideo.TABLE_NAME + " WHERE " + VisitorVideo.COLUMN_ID + "=:id ")
    int delete(long id);


    @Query("DELETE FROM " +  VisitorVideo.TABLE_NAME + " WHERE :selection")
    int delete(String selection);

    @Query("DELETE FROM " + VisitorVideo.TABLE_NAME)
    int deleteAll();

    @Query("SELECT * FROM " +  VisitorVideo.TABLE_NAME + " ORDER BY " + VisitorVideo.COLUMN_DATETIME + " ASC LIMIT 1")
    VisitorVideo getFirst();

}
