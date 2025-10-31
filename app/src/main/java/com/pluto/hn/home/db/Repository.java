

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


import android.content.Context;

public class Repository {

    private static final String TAG = Repository.class.getSimpleName();

    private final static int MAX_ITEM = 99;
    private static Repository sInstance;
    private final Database mDatabase;

    public static synchronized Repository create(Context context) {
        if (sInstance == null)
            sInstance = new Repository(context);
        return sInstance;
    }

    public static synchronized Repository getInstance() {
        return sInstance;
    }

    private Repository(Context context) {
        mDatabase = Database.create(context);
    }

    public Database getDatabase() {
        return mDatabase;
    }

    public CallHistoryDao getCallHistoryDb() {
        return mDatabase.getCallHistoryDao();
    }
    public VisitorVideoDao getVisitorVideoDb() {
        return mDatabase.getVisitorVideoDao();
    }
    public PasswordDao getPasswordDb() {
        return mDatabase.getPasswordDao();
    }
    public RFCardDao getRFCardDb() {
        return mDatabase.getRFCardDao();
    }
    public EmergencyLogDao getEmergencyLogDb() { return mDatabase.getEmergencyLogDao(); }
    public EntranceLogDao getEntranceLogDb() { return mDatabase.getEntranceLogDao(); }
    public PhoneBookDao getPhoneBookDb() {
        return mDatabase.getPhoneBookDao();
    }
    public QrNumberDao getQrNumberDb() { return mDatabase.getQrNumberDao(); }
    public PendingRequestDao getPendingRequestDb() { return mDatabase.getPendingRequestDao(); }

    public void clearAll() {
        try {
            mDatabase.getCallHistoryDao().deleteAll();
        } catch (IllegalStateException e){
            e.printStackTrace();
        }

        try {
            mDatabase.getVisitorVideoDao().deleteAll();
        } catch (IllegalStateException e){
            e.printStackTrace();
        }
        try {
            mDatabase.getPasswordDao().deleteAll();
        } catch (IllegalStateException e){
            e.printStackTrace();
        }

        try {
            mDatabase.getRFCardDao().deleteAll();
        } catch (IllegalStateException e){
            e.printStackTrace();
        }

        try {
            mDatabase.getEmergencyLogDao().deleteAll();
        } catch (IllegalStateException e) {
            e.printStackTrace();
        }
        try {
            mDatabase.getEntranceLogDao().deleteAll();
        } catch (IllegalStateException e) {
            e.printStackTrace();
        }
        try {
            mDatabase.getPhoneBookDao().deleteAll();
        } catch (IllegalStateException e){
            e.printStackTrace();
        }
        try {
            mDatabase.getQrNumberDao().deleteAll();
        } catch (IllegalStateException e){
            e.printStackTrace();
        }
    }
}