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

import com.pluto.hn.home.db.CallHistory;
import com.pluto.hn.home.db.CallHistoryDao;
import com.pluto.hn.home.db.Repository;

import java.util.ArrayList;
import java.util.List;

public class CallHistoryHelper {

    public static class Item {
        public long id;
        public long dateTime;
        public String callType;
        public String localType;
        public String remoteType;
        public long eventId;
        public String phoneNumber;
        public int callDuration;
        public Boolean isMissed;
        public Boolean isIncoming;
        public Boolean isRejected;
    }

    public static int CALL_HISTORY_MAX = 100;

    @SuppressLint("Range")
    public static List<Item> loadAll() {
        CallHistoryDao db = Repository.getInstance().getCallHistoryDb();
        List<Item> items = new ArrayList<>();
        try(Cursor cursor = db.loadAll()) {
            if (cursor != null) {
                while (cursor.moveToNext()) {
                    Item item = new Item();
                    item.id = cursor.getLong(cursor.getColumnIndex(CallHistory.COLUMN_ID));
                    item.dateTime = cursor.getLong(cursor.getColumnIndex(CallHistory.COLUMN_DATETIME));
                    item.callType = cursor.getString(cursor.getColumnIndex(CallHistory.COLUMN_CALL_TYPE));
                    item.localType = cursor.getString(cursor.getColumnIndex(CallHistory.COLUMN_LOCAL));
                    item.remoteType = cursor.getString(cursor.getColumnIndex(CallHistory.COLUMN_REMOTE));
                    item.eventId = cursor.getLong(cursor.getColumnIndex(CallHistory.COLUMN_EVENT_ID));
                    item.phoneNumber = cursor.getString(cursor.getColumnIndex(CallHistory.COLUMN_PHONE_NUMBER));
                    item.callDuration = cursor.getInt(cursor.getColumnIndex(CallHistory.COLUMN_DURATION));
                    item.isMissed = cursor.getInt(cursor.getColumnIndex(CallHistory.COLUMN_MISSED)) > 0;
                    item.isIncoming = cursor.getInt(cursor.getColumnIndex(CallHistory.COLUMN_INCOMING)) > 0;
                    item.isRejected = cursor.getInt(cursor.getColumnIndex(CallHistory.COLUMN_REJECTED)) > 0;
                    items.add(item);
                }
            }
        }

        return items;
    }

    @SuppressLint("Range")
    public static long insertItem(String callType,
                                  String localDevice,
                                  String remoteDevice,
                                  boolean isIncoming,
                                  long startedTime,
                                  String remoteNumber) {
        CallHistoryDao db = Repository.getInstance().getCallHistoryDb();
        if(db != null) {
            long recordId = -1;
            try ( Cursor cursor = db.loadAll()) {
                if(cursor != null && cursor.moveToNext() && CALL_HISTORY_MAX <= cursor.getCount()) {
                    // remove the first Item
                    recordId = cursor.getLong(cursor.getColumnIndex(CallHistory.COLUMN_ID));
                }
            }
            if(recordId >= 0) {
                db.delete(recordId);
            }
            ContentValues contentValues = new ContentValues();
            contentValues.put(CallHistory.COLUMN_DATETIME, startedTime);
            contentValues.put(CallHistory.COLUMN_CALL_TYPE, callType);
            contentValues.put(CallHistory.COLUMN_LOCAL, localDevice);
            contentValues.put(CallHistory.COLUMN_REMOTE, remoteDevice);
            contentValues.put(CallHistory.COLUMN_EVENT_ID, 0);
            contentValues.put(CallHistory.COLUMN_PHONE_NUMBER, remoteNumber);
            contentValues.put(CallHistory.COLUMN_DURATION, 0);
            contentValues.put(CallHistory.COLUMN_MISSED, true);
            contentValues.put(CallHistory.COLUMN_INCOMING, isIncoming);
            contentValues.put(CallHistory.COLUMN_REJECTED, false);
            return db.insert(CallHistory.fromContentValues(contentValues));
        }
        return -1;
    }

    @SuppressLint("Range")
    public static int updateItem(long historyId,
                                 String localDevice,
                                 String remoteDevice,
                                 boolean isMissed,
                                 boolean isRejected,
                                 int duration,
                                 long eventId) {
        CallHistoryDao db = Repository.getInstance().getCallHistoryDb();
        int count = 0;
        if(db != null) {
            ContentValues contentValues = null;
            try (Cursor cursor = db.load(historyId)) {
                if (cursor != null && cursor.moveToNext()) {
                    boolean isIncoming = cursor.getInt(cursor.getColumnIndex(CallHistory.COLUMN_INCOMING)) > 0;
                    int callType = cursor.getInt(cursor.getColumnIndex(CallHistory.COLUMN_CALL_TYPE));
                    long startedTime = cursor.getLong(cursor.getColumnIndex(CallHistory.COLUMN_DATETIME));
                    long homeEventId = cursor.getLong(cursor.getColumnIndex(CallHistory.COLUMN_EVENT_ID));
                    String remoteNumber = cursor.getString(cursor.getColumnIndex(CallHistory.COLUMN_PHONE_NUMBER));

                    contentValues = new ContentValues();
                    contentValues.put(CallHistory.COLUMN_ID, historyId);
                    contentValues.put(CallHistory.COLUMN_DATETIME, startedTime);
                    contentValues.put(CallHistory.COLUMN_CALL_TYPE, callType);
                    contentValues.put(CallHistory.COLUMN_LOCAL, localDevice);
                    contentValues.put(CallHistory.COLUMN_REMOTE, remoteDevice);
                    contentValues.put(CallHistory.COLUMN_PHONE_NUMBER, remoteNumber);
                    contentValues.put(CallHistory.COLUMN_EVENT_ID, homeEventId);
                    contentValues.put(CallHistory.COLUMN_DURATION, duration);
                    contentValues.put(CallHistory.COLUMN_INCOMING, isIncoming);
                    contentValues.put(CallHistory.COLUMN_MISSED, isMissed);
                    contentValues.put(CallHistory.COLUMN_REJECTED, isRejected);

                    cursor.close();
                }
            }

            if(contentValues != null) {
                count = db.update(CallHistory.fromContentValues(contentValues));
            }
        }
        return count;
    }

    @SuppressLint("Range")
    public static int removeItem(long historyId) {
        CallHistoryDao db = Repository.getInstance().getCallHistoryDb();
        if(db == null) return 0;
        return db.delete(historyId);
    }

    public static int getCount(ContentResolver cr) {
        CallHistoryDao db = Repository.getInstance().getCallHistoryDb();
        if (cr == null) return 0;
        return db.count();
    }

    @SuppressLint("Range")
    public static int getMissedCount(ContentResolver cr) {
        CallHistoryDao db = Repository.getInstance().getCallHistoryDb();
        int count = 0;
        if (db == null) return 0;
        try (Cursor cursor = db.loadAll()) {
            if (cursor != null) {
                while(cursor.moveToNext()) {
                    boolean missedItem = cursor.getInt(cursor.getColumnIndex(CallHistory.COLUMN_MISSED)) != 0;
                    if (missedItem) count++;
                }
            }
        }
        return count;
    }

    public static int removeRows(ContentResolver cr) {
        CallHistoryDao db = Repository.getInstance().getCallHistoryDb();
        if(db != null) db.deleteAll();
        return 0;
    }

}
