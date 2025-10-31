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
import android.text.TextUtils;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.pluto.hn.home.commonlib.uploader.OkHttpUploadJob;
import com.pluto.hn.home.commonlib.uploader.OkHttpUploadRepository;
import com.pluto.hn.home.commonlib.utils.IpConfigure;

import java.io.File;
import java.io.IOException;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okio.Buffer;
import okio.Okio;
import okio.Source;

public final class ImageUploader {
    private static final String TAG = "ImageUploader";
    private static final MediaType MEDIA_JPEG = MediaType.parse("image/jpeg");
    private static final String ENDPOINT = "https://gayosmarthome.bluen.co.kr/lobbyphone/snapshot/update";

    /** 업로드 진행률 리스너 */
    public interface ProgressListener {
        /** @param bytesWritten 지금까지 업로드한 바이트
         *  @param contentLength 전체 바이트(알 수 없으면 -1)
         *  @param done true면 전송 완료 */
        void onProgress(long bytesWritten, long contentLength, boolean done);
    }

    /** 업로드 결과 콜백  */
    public interface UploadCallback {
        void onSuccess(@NonNull String responseBody);
        void onError(@NonNull Throwable t);
    }

    /** 파일을 스트리밍하며 진행률을 보고하는 RequestBody */
    private static final class ProgressRequestBody extends RequestBody {
        private final File file;
        private final MediaType contentType;
        private final @Nullable ProgressListener listener;

        ProgressRequestBody(@NonNull File file, @NonNull MediaType contentType, @Nullable ProgressListener listener) {
            this.file = file;
            this.contentType = contentType;
            this.listener = listener;
        }

        @Override public MediaType contentType() { return contentType; }

        @Override public long contentLength() {
            return file.length();
        }

        @Override public void writeTo(okio.BufferedSink sink) throws IOException {
            long contentLen = contentLength();
            long total = 0L;
            try (Source source = Okio.source(file)) {
                Buffer buf = new Buffer();
                long read;
                // 256KB 청크로 전송(대용량에 유리)
                while ((read = source.read(buf, 256 * 1024)) != -1) {
                    sink.write(buf, read);
                    total += read;
                    //if (listener != null) listener.onProgress(total, contentLen, total == contentLen);
                }
            }
        }
    }

    private final OkHttpClient client;

    public ImageUploader() {
        this.client = new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .writeTimeout(180, TimeUnit.SECONDS) // 20~30MB 업로드 고려
                .readTimeout(60, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .build();
    }

    /**
     * 스냅샷 업로드 .
     *
     *
     */
    public void upload(
            @NonNull File imageFile,
            @NonNull String serialCode,
            @NonNull String builCode,
            @NonNull String builDong,
            @Nullable String builHo,
            @NonNull Context context,
            @Nullable ProgressListener progressListener,
            @NonNull UploadCallback callback
    ) {
        if (!imageFile.exists() || imageFile.length() <= 0) {
            callback.onError(new IllegalArgumentException("imageFile not found or empty"));
            return;
        }

        // 파일 파트 (진행률 포함)
        RequestBody fileBody = new ProgressRequestBody(imageFile, MEDIA_JPEG, progressListener);

        MultipartBody.Builder mb = new MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                // 텍스트 파트들 (서버 명세 그대로 키 사용)
                .addFormDataPart("serialCode", serialCode)
                .addFormDataPart("builCode", builCode)
                .addFormDataPart("builDong", builDong)
                .addFormDataPart("builHo", builHo)
                .addFormDataPart("ho",builHo)
                // 파일 파트 (필드명 imageFile, 파일명은 원본 파일명)
                .addFormDataPart("imageFile", imageFile.getName(), fileBody);

        String host = ENDPOINT.replaceFirst("^https://", "");;
        IpConfigure ipConfigure = EthernetHelper.getIpConfiguration(context);

        Request request = new Request.Builder()
                .url(ENDPOINT)
                .post(mb.build())
                .addHeader("Accept", "application/json")
                .addHeader("MacAddr", EthernetHelper.getHardwareAddress())
                .addHeader("IPAddr", ipConfigure.ipAddress)
                .addHeader("builCode", SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,SettingsHelper.DEFAULT_APTCODE).toString())
                .addHeader("serialcode", SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE,SettingsHelper.DEFAULT_APTSERIAL).toString())
                .addHeader("Authorization", SettingsHelper.get(SettingsHelper.LOBBY__ACCESS_TOKEN, SettingsHelper.DEFAULT_APTSERIAL).toString())
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override public void onFailure(@NonNull Call call, @NonNull IOException e) {
                Log.e(TAG, "upload onFailure: " + e.getMessage(), e);
                callback.onError(e);
            }

            @Override public void onResponse(@NonNull Call call, @NonNull Response resp) {
                try {
                    String body = resp.body() != null ? resp.body().string() : "";
                    if (resp.isSuccessful()) {
                        Log.i(TAG, "upload success: " + body);
                        callback.onSuccess(body);
                    } else {
                        Log.e(TAG, "upload fail http " + resp.code() + ": " + body);
                        callback.onError(new IOException("HTTP " + resp.code() + " " + body));
                    }
                } catch (Exception ex) {
                    callback.onError(ex);
                } finally {
                    if (resp.body() != null) resp.body().close();
                }
            }
        });
    }

    public static void sendImage(String url,
                                 File snapshot,
                                 String serialCode,
                                 String builCode,
                                 String builDong,
                                 String builHo,
                                 Context context
                                 ) {

        new ImageUploader().upload(
                snapshot,
                serialCode,
                builCode,
                builDong,
                builHo,
                context,
                null,
                // 결과 콜백
                new ImageUploader.UploadCallback() {
                    @Override public void onSuccess(@NonNull String responseBody) {
                        Log.d(TAG, "upload snapshot success: " + responseBody);
                        snapshot.deleteOnExit();
                    }
                    @Override public void onError(@NonNull Throwable t) {
                        Log.e(TAG, "upload snapshot fail: " + t.getMessage(), t);

                        // (A) 실패분 저장
                        OkHttpUploadJob job = new OkHttpUploadJob(
                                url,                                  // 현재 ImageUploader는 ENDPOINT 고정이라도 저장해둠
                                snapshot.getAbsolutePath(),
                                serialCode, builCode, builDong, builHo
                        );
                        new Thread(() -> {
                            OkHttpUploadRepository repo = new OkHttpUploadRepository(context);
                            repo.insertPending(job);                 // 또는 repo.sendNowOrStore(job)
                        }).start();

                        // (B) 즉시 1회 재시도 트리거
                        OkHttpPendingUploadWorker.kickOnce(context);

                    }
                }
        );
    }
}
