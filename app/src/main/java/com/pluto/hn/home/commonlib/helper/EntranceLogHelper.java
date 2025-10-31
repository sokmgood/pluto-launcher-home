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
import android.util.Log;

import com.pluto.hn.home.db.EntranceLog;
import com.pluto.hn.home.db.EntranceLogDao;
import com.pluto.hn.home.db.Repository;

import java.util.ArrayList;
import java.util.List;

public class EntranceLogHelper {

    public static class Item {
        public long id;
        public long occurTime;
        public String lobbyIOUserType;
        public String dongho;
        public String cardNo;
        public String entranceFlag;
    }

    @SuppressLint("Range")
    public static List<Item> loadAll() {
        EntranceLogDao db = Repository.getInstance().getEntranceLogDb();
        List<Item> items = new ArrayList<>();
        try(Cursor cursor = db.loadAll()) {
            if (cursor != null) {
                while (cursor.moveToNext()) {
                    Item item = new Item();
                    item.id = cursor.getLong(cursor.getColumnIndex(EntranceLog.COLUMN_ID));
                    item.occurTime = cursor.getLong(cursor.getColumnIndex(EntranceLog.COLUMN_OCCUR_TIME));
                    item.lobbyIOUserType = cursor.getString(cursor.getColumnIndex(EntranceLog.COLUMN_LOBBY_IO_USER_TYPE));
                    item.dongho = cursor.getString(cursor.getColumnIndex(EntranceLog.COLUMN_DONG_HO));
                    item.cardNo = cursor.getString(cursor.getColumnIndex(EntranceLog.COLUMN_CARD_NO));
                    item.entranceFlag = cursor.getString(cursor.getColumnIndex(EntranceLog.COLUMN_ENTRANCE_FLAG));

                    items.add(item);
                }
            }
        }

        return items;
    }
@SuppressLint("Range")
    public static List<Item> loadPasing(int offset, int limit, String dongho ) {
                Log.d("TAG", "offset:" + offset + " limit " + limit + " dongho" + dongho);
        EntranceLogDao db = Repository.getInstance().getEntranceLogDb();
        List<Item> items = new ArrayList<>();
        try(Cursor cursor = db.loadPasing(offset, limit, dongho)) {
            if (cursor != null) {
                while (cursor.moveToNext()) {
                    Item item = new Item();
                    item.id = cursor.getLong(cursor.getColumnIndex(EntranceLog.COLUMN_ID));
                    item.occurTime = cursor.getLong(cursor.getColumnIndex(EntranceLog.COLUMN_OCCUR_TIME));
                    item.lobbyIOUserType = cursor.getString(cursor.getColumnIndex(EntranceLog.COLUMN_LOBBY_IO_USER_TYPE));
                    item.dongho = cursor.getString(cursor.getColumnIndex(EntranceLog.COLUMN_DONG_HO));
                    item.cardNo = cursor.getString(cursor.getColumnIndex(EntranceLog.COLUMN_CARD_NO));
                    item.entranceFlag = cursor.getString(cursor.getColumnIndex(EntranceLog.COLUMN_ENTRANCE_FLAG));
                    Log.d("TAG", "item.dongho " + item.dongho);
                    items.add(item);
                }
            }
        }

        return items;
    }

    @SuppressLint("Range")
    public static long insertItem(long occurTime,
                                  String lobbyIOUserType,
                                  String dongho,
                                  String cardNo,
                                  String entranceFlag) {
        EntranceLogDao db = Repository.getInstance().getEntranceLogDb();
        if(db != null) {

            ContentValues contentValues = new ContentValues();
            contentValues.put(EntranceLog.COLUMN_OCCUR_TIME, occurTime);
            contentValues.put(EntranceLog.COLUMN_LOBBY_IO_USER_TYPE, lobbyIOUserType);
            contentValues.put(EntranceLog.COLUMN_DONG_HO, dongho);
            contentValues.put(EntranceLog.COLUMN_CARD_NO, cardNo);
            contentValues.put(EntranceLog.COLUMN_ENTRANCE_FLAG, entranceFlag);
            return db.insert(EntranceLog.fromContentValues(contentValues));
        }
        return -1;
    }

    @SuppressLint("Range")
    public static int updateItem(long logId,
                                 long occurTime,
                                 String lobbyIOUserType,
                                 String dongho,
                                 String cardNo,
                                 String entranceFlag) {
        EntranceLogDao db = Repository.getInstance().getEntranceLogDb();
        int count = 0;
        if(db != null) {
            ContentValues contentValues = null;
            try (Cursor cursor = db.load(logId)) {
                if (cursor != null && cursor.moveToNext()) {
                    contentValues = new ContentValues();
                    contentValues.put(EntranceLog.COLUMN_ID, logId);
                    contentValues.put(EntranceLog.COLUMN_OCCUR_TIME, occurTime);
                    contentValues.put(EntranceLog.COLUMN_LOBBY_IO_USER_TYPE, lobbyIOUserType);
                    contentValues.put(EntranceLog.COLUMN_DONG_HO, dongho);
                    contentValues.put(EntranceLog.COLUMN_CARD_NO, cardNo);
                    contentValues.put(EntranceLog.COLUMN_ENTRANCE_FLAG, entranceFlag);
                }
            }
            if(contentValues != null) {
                count = db.update(EntranceLog.fromContentValues(contentValues));
            }
        }
         return count;
    }

    @SuppressLint("Range")
    public static int removeItem(long historyId) {
        EntranceLogDao db = Repository.getInstance().getEntranceLogDb();
        if(db == null) return 0;
        return db.delete(historyId);
    }

    public static int getCount(ContentResolver cr) {
        EntranceLogDao db = Repository.getInstance().getEntranceLogDb();
        if (cr == null) return 0;
        return db.count();
    }


    public static int removeRows(ContentResolver cr) {
        EntranceLogDao db = Repository.getInstance().getEntranceLogDb();
        if(db != null) db.deleteAll();
        return 0;
    }

}
