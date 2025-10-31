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

package com.pluto.hn.home.service;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;
import android.util.Log;

import com.pluto.hn.home.commonlib.helper.StorageHelper;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.zip.GZIPOutputStream;
public class LogcatBgService extends Service {
    private static final String TAG = "LogcatBgService";

    // 1) 가능한 한 외부에서 쉽게 읽도록 /data/logs/lobby 사용
    // 2) 실패 시 앱 내부 files/logs 로 폴백
    private static final String PRIMARY_DIR = StorageHelper.getLogCatDir();
    private static final int RETENTION_DAYS = 7; // 오늘 포함 7일 보관

    private volatile boolean running = false;
    private Thread worker;

    @Override public void onCreate() {
        super.onCreate();
        startWorker();
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override public void onDestroy() {
        stopWorker();
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }

    private void startWorker() {
        if (running) return;
        running = true;
        worker = new Thread(this::logLoop, "Lobby-Logcat-Worker");
        worker.start();
        Log.d(TAG, "logcat logging worker started");
    }

    private void stopWorker() {
        running = false;
        if (worker != null) {
            try { worker.join(1500); } catch (InterruptedException ignored) {}
        }
    }

    private void logLoop() {
        final SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        Process proc = null;
        BufferedReader reader = null;
        BufferedWriter writer = null;
        String currentDate = null;

        try {
            File baseDir = ensureBaseDir();
            if (baseDir == null) {
                Log.e(TAG, "No writable log dir. Stopping.");
                stopSelf();
                return;
            }

            while (running) {
                try {
                    String today = sdf.format(new Date());

                    // 파일 롤오버(자정 또는 첫 실행)
                    if (writer == null || !today.equals(currentDate)) {
                        closeQuietly(writer);
                        File out = new File(baseDir, "logcat-" + today + ".log");
                        writer = new BufferedWriter(new OutputStreamWriter(
                                new FileOutputStream(out, true),
                                StandardCharsets.UTF_8));
                        currentDate = today;

                        // 정리 및 압축(어제 파일)
                        pruneOldLogs(baseDir);
                        gzipYesterday(baseDir, sdf);
                    }

                    // logcat 프로세스 보장
                    if (proc == null || !proc.isAlive()) {
                        // 시스템 앱 + READ_LOGS 전제 → 전체 버퍼
                        String[] cmd = new String[]{"logcat", "-v", "time", "-b", "all"};
                        proc = new ProcessBuilder(cmd).redirectErrorStream(true).start();
                        reader = new BufferedReader(
                                new InputStreamReader(proc.getInputStream(), StandardCharsets.UTF_8));
                    }

                    // 라인 읽기
                    String line = reader.readLine();
                    if (line == null) {
                        Thread.sleep(200);
                        continue;
                    }
                    writer.write(line);
                    writer.newLine();
                    // flush는 버퍼에 맡김 (디스크 내구성 고려)

                    // 날짜 바뀌었는지 가볍게 점검
                    if (!sdf.format(new Date()).equals(currentDate)) {
                        // 다음 루프에서 롤오버
                        continue;
                    }
                } catch (Throwable t) {
                    Log.e(TAG, "log loop error", t);
                    try { Thread.sleep(1000); } catch (InterruptedException ignored) {}
                }
            }
        } finally {
            if (proc != null) proc.destroy();
            closeQuietly(reader);
            closeQuietly(writer);
        }
    }

    /** /data/logs/lobby 또는 내부 저장소 files/logs 확보 */
    private File ensureBaseDir() {
        // 1차: /data/logs/lobby
        File primary = new File(PRIMARY_DIR);
        if (!primary.exists() && !primary.mkdirs()) {
            Log.w(TAG, "mkdirs failed: " + PRIMARY_DIR);
        }
        if (primary.canWrite()) {
            // 권한 베스트 Effort (실패해도 무시)
            try {
                Runtime.getRuntime().exec(new String[]{"chmod", "0771", PRIMARY_DIR});
            } catch (IOException ignored) {}
            return primary;
        }

        // 2차: 앱 내부
        File fallback = new File(getFilesDir(), "logs");
        if (!fallback.exists() && !fallback.mkdirs()) {
            Log.e(TAG, "fallback mkdirs failed: " + fallback.getAbsolutePath());
            return null;
        }
        return fallback;
    }

    /** 오늘 포함 7일만 보관 (mtime 기준) */
    private void pruneOldLogs(File dir) {
        File[] files = dir.listFiles((d, n) -> (n.startsWith("logcat-") && (n.endsWith(".log") || n.endsWith(".log.gz"))));
        if (files == null || files.length == 0) return;

        long now = System.currentTimeMillis();
        // 오늘(0)~6일까지 보관 → 6일 초과는 삭제
        long keepMillis = 6L * 24 * 60 * 60 * 1000L;

        for (File f : files) {
            if (now - f.lastModified() > keepMillis) {
                //noinspection ResultOfMethodCallIgnored
                f.delete();
            }
        }
    }

    /** 어제 로그 gzip 압축 (있으면) */
    private void gzipYesterday(File dir, SimpleDateFormat sdf) {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, -1);
        String y = sdf.format(cal.getTime());
        File src = new File(dir, "logcat-" + y + ".log");
        if (!src.exists()) return;

        File gz = new File(dir, src.getName() + ".gz");
        if (gz.exists()) {
            // 이미 압축된 경우 원본 삭제만 시도
            //noinspection ResultOfMethodCallIgnored
            src.delete();
            return;
        }

        try (BufferedInputStream in = new BufferedInputStream(new FileInputStream(src));
             GZIPOutputStream out = new GZIPOutputStream(new FileOutputStream(gz))) {
            byte[] buf = new byte[64 * 1024];
            int len;
            while ((len = in.read(buf)) > 0) out.write(buf, 0, len);
            out.finish();
            //noinspection ResultOfMethodCallIgnored
            src.delete();
        } catch (IOException e) {
            Log.w(TAG, "gzip yesterday failed", e);
        }
    }

    private static void closeQuietly(Closeable c) {
        if (c != null) try { c.close(); } catch (IOException ignored) {}
    }
}

