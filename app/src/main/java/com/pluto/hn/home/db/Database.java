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

import androidx.room.Room;
import androidx.room.RoomDatabase;


/**
 * The Room database.
 * 1) Do not use this directly, Use Repository class
 * 2) Use singleton
 *
 * version 2 :
 *  sec record changed (event_id is added)
 * version 3-4:
 *  update visitor video
 *  version 5:
 *  remove general setting
 *  version 7:
 *  QR added
 */
@androidx.room.Database(
        version = 8, //2022-1111
        entities = {
                CallHistory.class,
                VisitorVideo.class,
                Password.class,
                RFCard.class,
                EmergencyLog.class,
                EntranceLog.class,
                PhoneBook.class,
                QrNumber.class,
                PendingRequest.class,
                PendingOkHttpUpload.class
        }
)
public abstract class Database extends RoomDatabase {

    public static final String DB_NAME = "db_europa_public";

    // hh : 12 hour
    // HH : 24 hour
    public static final String DATETIME_FORMAT = "yyyy-MM-dd HH:mm:ss";

    @SuppressWarnings("WeakerAccess")
    public abstract CallHistoryDao getCallHistoryDao();

    @SuppressWarnings("WeakerAccess")
    public abstract VisitorVideoDao getVisitorVideoDao();

    @SuppressWarnings("WeakerAccess")
    public abstract PasswordDao getPasswordDao();

    @SuppressWarnings("WeakerAccess")
    public abstract RFCardDao getRFCardDao();

    @SuppressWarnings("WeakerAccess")
    public abstract EmergencyLogDao getEmergencyLogDao();

    @SuppressWarnings("WeakerAccess")
    public abstract EntranceLogDao getEntranceLogDao();

    @SuppressWarnings("WeakerAccess")
    public abstract PhoneBookDao getPhoneBookDao();

    public abstract QrNumberDao getQrNumberDao();

    public abstract PendingRequestDao getPendingRequestDao();

    public abstract PendingOkHttpUploadDao getPendingOkHttpUploadDao();

    private static Database sInstance = null;

    public static synchronized Database create(Context context) {
        if (sInstance == null)
            sInstance = Room
                    .databaseBuilder(context.getApplicationContext(), Database.class, DB_NAME)
                    .fallbackToDestructiveMigration()
//                    .addMigrations(MIGRATION_1_2)
                    .allowMainThreadQueries()
                    .build();
        return sInstance;
    }

    public static Database getInstance() {
        return sInstance;
    }

    /**
     * Switches the internal implementation with an empty in-memory database.
     *
     * @param context The context.
     */
    public static void switchToInMemory(Context context) {
        sInstance = Room.inMemoryDatabaseBuilder(context.getApplicationContext(),
                Database.class).build();
    }
}
