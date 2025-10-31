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
public interface RFCardDao {

    //Create
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(RFCard history);

    //Read
    @Query("SELECT COUNT(*) FROM " +  RFCard.TABLE_NAME)
    int count();

    @Query("SELECT * FROM " +  RFCard.TABLE_NAME + " ORDER BY " + RFCard.COLUMN_DATETIME + " DESC")
    Cursor loadAll();

    //Read
    @Query("SELECT * FROM " +  RFCard.TABLE_NAME + " WHERE " + RFCard.COLUMN_BUILDING + "=:building AND " + RFCard.COLUMN_UNIT + "=:unit")
    Cursor loadAll(String building, String unit);

    @Query("SELECT * FROM " +  RFCard.TABLE_NAME + " WHERE " + RFCard.COLUMN_BUILDING + "=:building AND " + RFCard.COLUMN_UNIT + "=:unit AND " + RFCard.COLUMN_CARD_NUM + "=:cardNo")
    Cursor loadAll(String building, String unit, String cardNo);

    @Query("SELECT * FROM " +  RFCard.TABLE_NAME + " WHERE " + RFCard.COLUMN_CARD_NUM + "=:cardNumber")
    Cursor loadAll(String cardNumber);

    @Query("SELECT COUNT(*) FROM " +  RFCard.TABLE_NAME + " WHERE " + RFCard.COLUMN_BUILDING + "=:building AND " + RFCard.COLUMN_UNIT + "=:unit")
    int count(String building, String unit);

    @Update
    int update(RFCard cardInfo);

    @Delete
    int delete(RFCard cardInfo);

    @Query("DELETE FROM " +  RFCard.TABLE_NAME + " WHERE " + RFCard.COLUMN_ID + "=:id ")
    int delete(long id);

    @Query("DELETE FROM " +  RFCard.TABLE_NAME + " WHERE :selection")
    int delete(String selection);

    @Query("DELETE FROM " + RFCard.TABLE_NAME)
    void deleteAll();

    @Query("SELECT * FROM " +  RFCard.TABLE_NAME + " ORDER BY " + RFCard.COLUMN_DATETIME + " ASC LIMIT 1")
    RFCard getFirst();


}
