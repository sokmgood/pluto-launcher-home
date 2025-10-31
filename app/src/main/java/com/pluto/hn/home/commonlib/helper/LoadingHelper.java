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

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.os.AsyncTask;

import com.pluto.hn.home.R;

import java.lang.ref.WeakReference;

public class LoadingHelper {
    private static volatile LoadingHelper instance;
    private final WeakReference<Context> contextRef;

    private LoadingHelper(Context context) {
        this.contextRef = new WeakReference<>(context.getApplicationContext());
    }

    public static LoadingHelper getInstance(Context context) {
        if (instance == null) {
            synchronized (LoadingHelper.class) {
                if (instance == null) {
                    instance = new LoadingHelper(context);
                }
            }
        }
        return instance;
    }

    @SuppressLint("StaticFieldLeak")
    private static class LoadingAsyncTask extends AsyncTask<TaskWithCallback, Void, Integer> {
        private final Dialog dialog;
        private final Context context;

        LoadingAsyncTask(Context context) {
            this.context = context;
            dialog = new Dialog(context);
            dialog.setContentView(R.layout.dialog_loading);
            dialog.setCancelable(false);
        }

        @Override
        protected void onPreExecute() {
            dialog.show();
        }

        @Override
        protected Integer doInBackground(TaskWithCallback... tasks) {
            try {
                return tasks[0].execute();
            } catch (Exception e) {
                e.printStackTrace();
                return 0;
            }
        }

        @Override
        protected void onPostExecute(Integer result) {
            if (dialog.isShowing()) {
                dialog.dismiss();
            }
            new AlertDialog.Builder(context)
                    .setMessage("업데이트 " + result + "개 완료되었습니다.")
                    .setPositiveButton("확인", null)
                    .show();
        }
    }

    public void showLoading(TaskWithCallback task) {
        Context context = contextRef.get();
        if (context != null) {
            new LoadingAsyncTask(context).execute(task);
        }
    }

    public interface TaskWithCallback {
        Integer execute() throws Exception;
    }
}
