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
import android.content.ContentResolver;
import android.content.ContentValues;
import android.database.Cursor;

import com.pluto.hn.home.db.LiveDataPhoneBook;
import com.pluto.hn.home.db.PhoneBook;
import com.pluto.hn.home.db.PhoneBookDao;
import com.pluto.hn.home.db.Repository;

import java.util.ArrayList;
import java.util.List;

public class PhoneBookHelper {
    
    @SuppressLint("Range")
    public static List<LiveDataPhoneBook.Item> loadAll() {
        PhoneBookDao db = Repository.getInstance().getPhoneBookDb();
        List<LiveDataPhoneBook.Item> items = new ArrayList<>();
        try(Cursor cursor = db.loadAll()) {
            if (cursor != null) {
                while (cursor.moveToNext()) {
                    LiveDataPhoneBook.Item item = new LiveDataPhoneBook.Item();
                    item.id = cursor.getLong(cursor.getColumnIndex(PhoneBook.COLUMN_ID));
                    item.building = cursor.getString(cursor.getColumnIndex(PhoneBook.COLUMN_BUILDING));
                    item.unit = cursor.getString(cursor.getColumnIndex(PhoneBook.COLUMN_UNIT));
                    item.ipAddress = cursor.getString(cursor.getColumnIndex(PhoneBook.COLUMN_IP));
                    item.port = cursor.getString(cursor.getColumnIndex(PhoneBook.COLUMN_PORT));
                    items.add(item);
                }
            }
        }

        return items;
    }

    @SuppressLint("Range")
    public static long insertItem(String building, String unit, String ip, int port) {
        PhoneBookDao db = Repository.getInstance().getPhoneBookDb();
        if(db != null) {
            ContentValues contentValues = new ContentValues();
            contentValues.put(PhoneBook.COLUMN_BUILDING, building);
            contentValues.put(PhoneBook.COLUMN_UNIT, unit);
            contentValues.put(PhoneBook.COLUMN_IP, ip);
            contentValues.put(PhoneBook.COLUMN_PORT, port);
            return db.insert(PhoneBook.fromContentValues(contentValues));
        }
        return -1;
    }

    @SuppressLint("Range")
    public static long updateItem(long id, String building, String unit, String ip) {
        PhoneBookDao db = Repository.getInstance().getPhoneBookDb();
        if(db != null) {
            ContentValues contentValues = new ContentValues();
            contentValues.put(PhoneBook.COLUMN_BUILDING, building);
            contentValues.put(PhoneBook.COLUMN_UNIT, unit);
            contentValues.put(PhoneBook.COLUMN_ID, id);
            contentValues.put(PhoneBook.COLUMN_IP, ip);
            return db.update(PhoneBook.fromContentValues(contentValues));
        }
        return -1;
    }


    @SuppressLint("Range")
    public static int removeItem(long recordId) {
        PhoneBookDao db = Repository.getInstance().getPhoneBookDb();
        if(db == null) return 0;
        return db.delete(recordId);
    }

    public static int getCount(ContentResolver cr) {
        PhoneBookDao db = Repository.getInstance().getPhoneBookDb();
        if (cr == null) return 0;
        return db.count();
    }

    public static int removeRows(ContentResolver cr) {
        PhoneBookDao db = Repository.getInstance().getPhoneBookDb();
        if (cr == null) return 0;
        return db.deleteAll();
    }
}
