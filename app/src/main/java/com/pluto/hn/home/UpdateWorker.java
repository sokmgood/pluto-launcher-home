/*
 * Copyright (c) 2023-2024 PLUTO.CO,LTD. All rights reserved.
 *
 * This source code is protected by Republic of Korea and International copyright laws.
 * Reproduction and distribution of the source code without written permission of
 * the person who wro is prohibited.
 *
 * 본 소스는 대한민국 저작권 법에 의해 보호를 받는 저작물 이므로
 * 저작권자의 허락 없이 무단 전재와 무단 복제를 엄금 합니다.
 *
 */


package com.pluto.hn.home;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.pluto.hn.home.commonlib.helper.ComplexWsHelper;
import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.commonlib.helper.UpdateHelper;
import com.pluto.hn.home.commonlib.utils.Logger;
import com.pluto.hn.home.commonlib.utils.SystemInfo;

import java.util.Calendar;
import java.util.Random;
import java.util.concurrent.TimeUnit;

public class UpdateWorker extends Worker {

    private static final String TAG = UpdateWorker.class.getSimpleName();

    private boolean swUpdateTrialFlag = false;
    private boolean cardDBUpdate = false;
    private boolean passwordDBUpdate = false;
    private static final int UPDATE_CHECK_START_TIME = 3; // 3 AM Every day


    private Handler workerHandler;
    //private final Runnable complexRequestAppVersion = ComplexWsHelper::requestAppVersion;
    private final Runnable complexRequestAppVersion = UpdateHelper::actUpdateProcess;

    private final Runnable complexRequestCardDbUpdate = ComplexWsHelper::requestCardDBUpdate;
    private final Runnable complexRequestPwdDbUpdate = ComplexWsHelper::requestPWDBUpdate;

    public UpdateWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
        workerHandler = new Handler(Looper.getMainLooper()); // must be min looper
        Logger.d(TAG, "worker thread created");
    }

    @NonNull
    @Override
    public Result doWork() {

        Calendar calendar = Calendar.getInstance();
        boolean auto_sw_update = (boolean) SettingsHelper.get(SettingsHelper.ADMIN__AUTO_SW_UPDATE, true);
        // software update
        Logger.d(TAG, "sw update = " + auto_sw_update + ", current hour = " + calendar.get(Calendar.HOUR_OF_DAY) + ", flag = " + swUpdateTrialFlag);
        if(auto_sw_update) {
            if((ComplexWsHelper.isServerConnected() || SystemInfo.isEmulator()) &&
                    calendar.get(Calendar.HOUR_OF_DAY) == UPDATE_CHECK_START_TIME) {
                // 시간 check - 현재 시간이 오전 3시 부터 4시 사이 Random time (30분이내) 에 시작.
                if(!swUpdateTrialFlag) {
                    swUpdateTrialFlag = true;
                    long randomTime = new Random().nextInt(1740) + 60; // 1분 ~ 30분
                    //long randomTime = 1; // 1분 ~ 30분
                    //업데이트 정보가 오면 자연스럽게 업데이트 시나리오로 연결된다. (?)
                    Logger.d(TAG, "Auto S/W Update Request will be starting in " + (randomTime/60) + " minutes");
                    workerHandler.removeCallbacks(complexRequestAppVersion);
                    workerHandler.postDelayed(complexRequestAppVersion, randomTime*1000);
                } else {
                    Logger.d(TAG, "Auto S/W Update process is already triggered");
                }
            }
            else {
                //  그 외의 시간이면 flag 를 reset 해준다.
                swUpdateTrialFlag = false;
            }
        }
        /*
        Logger.d(TAG, "card db update = " + cardDBUpdate + ", current hour = " + calendar.get(Calendar.HOUR_OF_DAY) + ", flag = " + cardDBUpdate);
        if((ComplexWsHelper.isServerConnected() || SystemInfo.isEmulator()) &&
                calendar.get(Calendar.HOUR_OF_DAY) == UPDATE_CHECK_START_TIME) {
            // 시간 check - 현재 시간이 오전 3시 31~40분이내에 Random time 시작.
            if(!cardDBUpdate) {
                cardDBUpdate = true;
                long randomTime = new Random().nextInt(540) + 1860; // 31분 ~ 40분
                Logger.e(TAG, "Auto Card DB Update Request will be starting in " + (randomTime/60) + " minutes");
                workerHandler.removeCallbacks(complexRequestCardDbUpdate);
                workerHandler.postDelayed(complexRequestCardDbUpdate, randomTime*1000);
            } else {
                Logger.d(TAG, "Auto Card DB Update process is already triggered");
            }
        }
        else {
            //  새벽 3시가 아니면 flag 를 reset 해준다.
            cardDBUpdate = false;
        }

        Logger.d(TAG, "password db update = " + passwordDBUpdate + ", current hour = " + calendar.get(Calendar.HOUR_OF_DAY) + ", flag = " + passwordDBUpdate);
        // password update
        if((ComplexWsHelper.isServerConnected() || SystemInfo.isEmulator()) &&
                calendar.get(Calendar.HOUR_OF_DAY) == UPDATE_CHECK_START_TIME) {
            // 시간 check - 현재 시간이 오전 3시 41~50분이내에 Random time 시작.
            if(!passwordDBUpdate) {
                passwordDBUpdate = true;
                long randomTime = new Random().nextInt(540) + 2460; // 41분 ~ 50분
                Logger.e(TAG, "Auto PW DB Update Request will be starting in " + (randomTime/60) + " minutes");
                workerHandler.removeCallbacks(complexRequestPwdDbUpdate);
                workerHandler.postDelayed(complexRequestPwdDbUpdate, randomTime*1000);
            } else {
                Logger.d(TAG, "Auto PW DB Update process is already triggered");
            }
        }
        else {
            //  새벽 3시가 아니면 flag 를 reset 해준다.
            passwordDBUpdate = false;
        }


         */
        return Result.success();
    }

    public static void startUpdateWorker(Context context) {
        Constraints constraints = new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build();
        // minimum repeat period = 15 minutes
        PeriodicWorkRequest workRequest = new PeriodicWorkRequest.Builder(UpdateWorker.class,
                15, TimeUnit.MINUTES)
                .addTag(TAG)
                .build();

        WorkManager instance = WorkManager.getInstance(context);
        instance.cancelAllWorkByTag(TAG);
        instance.enqueueUniquePeriodicWork(TAG, ExistingPeriodicWorkPolicy.KEEP, workRequest);
    }

    public static void cancelUpdateWork(Context context) {
        WorkManager.getInstance(context).cancelAllWorkByTag(TAG);
    }
}
