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


package com.pluto.hn.home.commonlib.helper;

import android.annotation.SuppressLint;
import android.content.ContentValues;
import android.database.Cursor;

import com.pluto.hn.home.db.RFCard;
import com.pluto.hn.home.db.RFCardDao;
import com.pluto.hn.home.db.Repository;

import java.util.ArrayList;
import java.util.List;

public class RFCardDBHelper {


    public static class Item {
        public long id;
        public long dateTime;
        public String building;
        public String unit;
        public String cardNum;
        public String saved_by;
    }

    @SuppressLint("Range")
    public static boolean hasCardNumber(String cardNum) {
        RFCardDao db= Repository.getInstance().getRFCardDb();
        boolean found = false;
        try(Cursor cursor = db.loadAll(cardNum)) {
//            if (cursor != null) {
//                while (cursor.moveToNext()) {
//                    db.delete(cursor.getLong(cursor.getColumnIndex(RFCard.COLUMN_ID)));
//                    found = true;
//                }
//            }
            found = (cursor != null && cursor.moveToNext());
        }
        return found;
    }

    @SuppressLint("Range")
    public static String hasCardNumber2(String cardNum) {
        RFCardDao db= Repository.getInstance().getRFCardDb();
        String found = "NO";
        try(Cursor cursor = db.loadAll(cardNum)) {
            if (cursor.moveToFirst()) {
                found = cursor.getString(cursor.getColumnIndex(RFCard.COLUMN_BUILDING)) + "&" +
                        cursor.getString(cursor.getColumnIndex(RFCard.COLUMN_UNIT));
            } else {
                found = "NO&NO";

            }
        }
        return found;
    }

    @SuppressLint("Range")
    public static List<Item> load() {
        RFCardDao db = Repository.getInstance().getRFCardDb();
        List<Item> items = new ArrayList<>();
        try(Cursor cursor = db.loadAll()) {
            if (cursor != null) {
                while (cursor.moveToNext()) {
                    Item item = new Item();
                    item.id = cursor.getLong(cursor.getColumnIndex(RFCard.COLUMN_ID));
                    item.dateTime = cursor.getLong(cursor.getColumnIndex(RFCard.COLUMN_DATETIME));
                    item.building = cursor.getString(cursor.getColumnIndex(RFCard.COLUMN_BUILDING));
                    item.unit = cursor.getString(cursor.getColumnIndex(RFCard.COLUMN_UNIT));
                    item.cardNum = cursor.getString(cursor.getColumnIndex(RFCard.COLUMN_CARD_NUM));
                    item.saved_by = cursor.getString(cursor.getColumnIndex(RFCard.COLUMN_SAVED_BY));
                    items.add(item);
                }
            }
        }
        return items;
    }

    @SuppressLint("Range")
    public static List<Item> load(String building, String unit) {
        RFCardDao db = Repository.getInstance().getRFCardDb();
        List<Item> items = new ArrayList<>();
        try(Cursor cursor = db.loadAll(building, unit)) {
            if (cursor != null) {
                while (cursor.moveToNext()) {
                    Item item = new Item();
                    item.id = cursor.getLong(cursor.getColumnIndex(RFCard.COLUMN_ID));
                    item.dateTime = cursor.getLong(cursor.getColumnIndex(RFCard.COLUMN_DATETIME));
                    item.building = cursor.getString(cursor.getColumnIndex(RFCard.COLUMN_BUILDING));
                    item.unit = cursor.getString(cursor.getColumnIndex(RFCard.COLUMN_UNIT));
                    item.cardNum = cursor.getString(cursor.getColumnIndex(RFCard.COLUMN_CARD_NUM));
                    item.saved_by = cursor.getString(cursor.getColumnIndex(RFCard.COLUMN_SAVED_BY));
                    items.add(item);
                }
            }
        }
        return items;
    }

    @SuppressLint("Range")
    public static long insertItem(long time,
                                  String building,
                                  String unit,
                                  String cardNum,
                                  String saved_by) {
        RFCardDao db = Repository.getInstance().getRFCardDb();
        if(db != null) {
            ContentValues contentValues = new ContentValues();
            contentValues.put(RFCard.COLUMN_DATETIME, time);
            contentValues.put(RFCard.COLUMN_BUILDING, building);
            contentValues.put(RFCard.COLUMN_UNIT, unit);
            contentValues.put(RFCard.COLUMN_CARD_NUM, cardNum);
            contentValues.put(RFCard.COLUMN_SAVED_BY, saved_by);
            return db.insert(RFCard.fromContentValues(contentValues));
        }
        return -1;
    }

    @SuppressLint("Range")
    public static int removeItem(long id) {
        RFCardDao db = Repository.getInstance().getRFCardDb();
        if(db == null) return 0;
        return db.delete(id);
    }
    
    public static int getCount(String building, String unit) {
        RFCardDao db = Repository.getInstance().getRFCardDb();
        if (db == null) return 0;
        return db.count(building, unit);
    }

    @SuppressLint("Range")
    public static void removeAll(String building, String unit) {
        RFCardDao db = Repository.getInstance().getRFCardDb();
        List<Long> deletion = new ArrayList<>();
        try (Cursor cursor = db.loadAll(building, unit)) {
            while(cursor.moveToNext()) {
                long id = cursor.getLong(cursor.getColumnIndex(RFCard.COLUMN_ID));
                deletion.add(id);
            }
        }
        for(Long id : deletion) {
            db.delete(id);
        }
    }
    @SuppressLint("Range")
    public static void removeItem(String building, String unit, String cardNo) {
        RFCardDao db = Repository.getInstance().getRFCardDb();
        List<Long> deletion = new ArrayList<>();
        try (Cursor cursor = db.loadAll(building, unit, cardNo)) {
            while(cursor.moveToNext()) {
                long id = cursor.getLong(cursor.getColumnIndex(RFCard.COLUMN_ID));
                deletion.add(id);
            }
        }
        for(Long id : deletion) {
            db.delete(id);
        }
    }


    public static void removeAll() {
        RFCardDao db = Repository.getInstance().getRFCardDb();
        if (db == null) return;
        db.deleteAll();
    }
}
