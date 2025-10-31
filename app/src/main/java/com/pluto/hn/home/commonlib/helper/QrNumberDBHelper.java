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


package com.pluto.hn.home.commonlib.helper;

import android.annotation.SuppressLint;
import android.content.ContentValues;
import android.database.Cursor;
import android.util.Log;

import com.pluto.hn.home.db.Password;
import com.pluto.hn.home.db.PasswordDao;
import com.pluto.hn.home.db.QrNumber;
import com.pluto.hn.home.db.QrNumberDao;
import com.pluto.hn.home.db.Repository;

import java.util.ArrayList;
import java.util.List;

public class QrNumberDBHelper {

    public static class Item {
        public long id;
        public long dateTime;
        public String building;
        public String unit;
        public String qrNumber;
        public String saved_by;
    }

    @SuppressLint("Range")
    public static String hasPwNumber (String pwNum) {
        QrNumberDao db = Repository.getInstance().getQrNumberDb();
        String found = "NO";
        Log.d("QrNumberDBHelper",pwNum);
        try(Cursor cursor = db.loadAll(pwNum)) {
            Log.d("QrNumberDBHelper",cursor.toString());
            if(cursor.moveToFirst()) {
                found = cursor.getString(cursor.getColumnIndex(Password.COLUMN_UNIT));
            } else {
                found = "NO";
            }
        }
        return found;
    }


    public static int hasPwNumberCount (String building, String unit, String pwNum) {
        QrNumberDao db = Repository.getInstance().getQrNumberDb();
        Log.d("QrNumberDBHelper",pwNum);
        return db.count(building,unit, pwNum);
    }

    @SuppressLint("Range")
    public static List<Item> load() {
        QrNumberDao db = Repository.getInstance().getQrNumberDb();
        List<Item> items = new ArrayList<>();
        try(Cursor cursor = db.loadAll()) {
            if (cursor != null) {
                while (cursor.moveToNext()) {
                    Item item = new Item();
                    item.id = cursor.getLong(cursor.getColumnIndex(QrNumber.COLUMN_ID));
                    item.dateTime = cursor.getLong(cursor.getColumnIndex(QrNumber.COLUMN_DATETIME));
                    item.building = cursor.getString(cursor.getColumnIndex(QrNumber.COLUMN_BUILDING));
                    item.unit = cursor.getString(cursor.getColumnIndex(QrNumber.COLUMN_UNIT));
                    item.qrNumber = cursor.getString(cursor.getColumnIndex(QrNumber.COLUMN_NUMBER));
                    item.saved_by = cursor.getString(cursor.getColumnIndex(QrNumber.COLUMN_SAVED_BY));
                    items.add(item);
                }
            }
        }

        return items;
    }

    @SuppressLint("Range")
    public static List<Item> load(String building, String unit) {
        QrNumberDao db = Repository.getInstance().getQrNumberDb();
        List<Item> items = new ArrayList<>();
        try(Cursor cursor = db.loadAll(building, unit)) {
            if (cursor != null) {
                while (cursor.moveToNext()) {
                    Item item = new Item();
                    item.id = cursor.getLong(cursor.getColumnIndex(QrNumber.COLUMN_ID));
                    item.dateTime = cursor.getLong(cursor.getColumnIndex(QrNumber.COLUMN_DATETIME));
                    item.building = cursor.getString(cursor.getColumnIndex(QrNumber.COLUMN_BUILDING));
                    item.unit = cursor.getString(cursor.getColumnIndex(QrNumber.COLUMN_UNIT));
                    item.qrNumber = cursor.getString(cursor.getColumnIndex(QrNumber.COLUMN_NUMBER));
                    item.saved_by = cursor.getString(cursor.getColumnIndex(QrNumber.COLUMN_SAVED_BY));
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
                                  String password,
                                  String saved_by) {
        QrNumberDao db = Repository.getInstance().getQrNumberDb();
        if(db != null) {
            ContentValues contentValues = new ContentValues();
            contentValues.put(QrNumber.COLUMN_DATETIME, time);
            contentValues.put(QrNumber.COLUMN_BUILDING, building);
            contentValues.put(QrNumber.COLUMN_UNIT, unit);
            contentValues.put(QrNumber.COLUMN_NUMBER, password);
            contentValues.put(QrNumber.COLUMN_SAVED_BY, saved_by);
            return db.insert(QrNumber.fromContentValues(contentValues));
        }
        return -1;
    }

    @SuppressLint("Range")
    public static int removeItem(long id) {
        QrNumberDao db = Repository.getInstance().getQrNumberDb();
        if(db == null) return 0;
        return db.delete(id);
    }
    
    public static int getCount(String building, String unit) {
        QrNumberDao db = Repository.getInstance().getQrNumberDb();
        if (db == null) return 0;
        return db.count(building, unit);
    }

    @SuppressLint("Range")
    public static void removeAll(String building, String unit) {
        QrNumberDao db = Repository.getInstance().getQrNumberDb();
        List<Long> deletion = new ArrayList<>();
        try (Cursor cursor = db.loadAll(building, unit)) {
            while(cursor.moveToNext()) {
                long id = cursor.getLong(cursor.getColumnIndex(QrNumber.COLUMN_ID));
                deletion.add(id);
            }
        }
        for(Long id : deletion) {
            db.delete(id);
        }
    }

    public static void removeAll() {
        QrNumberDao db = Repository.getInstance().getQrNumberDb();
        if (db == null) return;
        db.deleteAll();
    }
}
