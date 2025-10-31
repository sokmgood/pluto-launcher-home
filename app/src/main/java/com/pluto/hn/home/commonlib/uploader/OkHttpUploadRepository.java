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

package com.pluto.hn.home.commonlib.uploader;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;

import com.pluto.hn.home.commonlib.helper.ImageUploader;
import com.pluto.hn.home.db.Database;
import com.pluto.hn.home.db.PendingOkHttpUpload;
import com.pluto.hn.home.db.PendingOkHttpUploadDao;

import java.io.File;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public class OkHttpUploadRepository {
    private static final String TAG = "OkHttpUploadRepo";
    private final Context appContext;
    private final PendingOkHttpUploadDao dao;


    public OkHttpUploadRepository(Context context) {
        this.appContext = context.getApplicationContext();
        this.dao = Database.getInstance().getPendingOkHttpUploadDao();
    }


    /**
     * 즉시 전송을 시도하고, 실패하면 DB 보관.
     */
    void sendNowOrStore(final OkHttpUploadJob job) {
        boolean ok = trySendSync(job, 60_000); // 최대 60초 대기
        if (!ok) {
            insertPending(job);
        }
    }


    /**
     * DB에 보관된 항목들을 배치로 재시도.
     */
    public void processPendingBatch(int max) {
        List<PendingOkHttpUpload> list = dao.getBatch(max);
        for (PendingOkHttpUpload e : list) {
            OkHttpUploadJob job = new OkHttpUploadJob(e.url, e.imagePath, e.serialCode, e.builCode, e.builDong, e.builHo);
            boolean ok = trySendSync(job, 60_000);
            e.tryCount = e.tryCount + 1;
            e.lastTryAt = System.currentTimeMillis();
            e.status = ok ? "done" : "failed";
            dao.update(e);
        }
        dao.cleanupDone();
    }

    boolean trySendSync(final OkHttpUploadJob job, long timeoutMs) {
        final File file = new File(job.imagePath);
        if (!file.exists() || file.length() <= 0) return false;


        final CountDownLatch latch = new CountDownLatch(1);
        final AtomicBoolean success = new AtomicBoolean(false);


// 기존 ImageUploader 재사용
        new ImageUploader().upload(
                file,
                job.serialCode,
                job.builCode,
                job.builDong,
                job.builHo,
                appContext,
                null,
                new ImageUploader.UploadCallback() {
                    @Override public void onSuccess(@NonNull String responseBody) {
                        success.set(true);
                        latch.countDown();
                    }
                    @Override public void onError(@NonNull Throwable t) {
                        Log.e(TAG, "upload error: " + t.getMessage(), t);
                        success.set(false);
                        latch.countDown();
                    }
                }
        );


        try {
// Worker 스레드에서만 호출하세요(메인 스레드 금지)
            latch.await(timeoutMs, TimeUnit.MILLISECONDS);
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
        return success.get();
    }
    public void insertPending(OkHttpUploadJob job) {
        PendingOkHttpUpload e = new PendingOkHttpUpload();
        e.url = job.url != null ? job.url : ""; // 현재 ImageUploader 는 고정 ENDPOINT 사용
        e.imagePath = job.imagePath;
        e.serialCode = job.serialCode;
        e.builCode = job.builCode;
        e.builDong = job.builDong;
        e.builHo = job.builHo;
        e.status = "failed";
        dao.insert(e);
    }
}