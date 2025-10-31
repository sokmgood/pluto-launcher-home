/*
 * Copyright (c) 2025 PLUTO.CO,LTD. All rights reserved.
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

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.BackoffPolicy;
import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.pluto.hn.home.commonlib.uploader.OkHttpUploadRepository;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

public class OkHttpPendingUploadWorker extends Worker {
    public static final String UNIQUE_WORK_NAME = "okhttp_pending_upload_worker";


    public OkHttpPendingUploadWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }


    @NonNull
    @Override
    public Result doWork() {
        try {
            OkHttpUploadRepository repo = new OkHttpUploadRepository(getApplicationContext());
            repo.processPendingBatch(50);
            return Result.success();
        } catch (Throwable t) {
            return Result.retry();
        }
    }


    /** 앱 시작 시 15분 주기 워커 등록 */
    public static void registerPeriodic(@NonNull Context context) {
        Constraints constraints = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();


        PeriodicWorkRequest req = new PeriodicWorkRequest.Builder(OkHttpPendingUploadWorker.class, 15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 5, TimeUnit.MINUTES)
                .build();


        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                req
        );
    }


    /** 실패 직후 즉시 한 번 트리거하고 싶을 때 */
    public static void kickOnce(@NonNull Context context) {
        Constraints constraints = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();


        OneTimeWorkRequest once = new OneTimeWorkRequest.Builder(OkHttpPendingUploadWorker.class)
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 2, TimeUnit.MINUTES)
                .build();

        WorkManager.getInstance(context).enqueue(once);
    }
}