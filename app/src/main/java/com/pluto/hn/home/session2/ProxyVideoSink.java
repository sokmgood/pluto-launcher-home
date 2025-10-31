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

package com.pluto.hn.home.session2;

import android.graphics.ImageFormat;
import android.graphics.YuvImage;
import android.util.Log;

import com.pluto.hn.home.commonlib.gui.CallSessionDialog_WebRTC;
import com.pluto.hn.home.commonlib.gui.NewCallSessionDialog;
import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.commonlib.helper.StorageHelper;
import com.pluto.hn.home.commonlib.helper.StringHelper;
import com.pluto.hn.home.commonlib.utils.SystemInfo;

import org.webrtc.VideoFrame;
import org.webrtc.VideoSink;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ProxyVideoSink implements VideoSink {
    private VideoSink target;

    private String TAG = "ProxyDieoSink";
    private NewCallSessionDialog dialog;
    private String builDong;
    private String builHo;
    private boolean isLocal = false;
    private int localFrameDropCount; // drop 5 frames

    public void setTarget(VideoSink target) {
        this.target = target;
    }

    public void clearTarget() {
        this.target = null;
    }

    public ProxyVideoSink(String building, String builho, boolean isLocal) {
        super();
        this.builDong = building;
        this.builHo = builho;
        this.isLocal = isLocal;
        localFrameDropCount = 0;
    }

    @Override
    public void onFrame(VideoFrame frame) {
        if (target != null) {
            target.onFrame(frame);
        }
        localFrameDropCount++;
        Log.d("ProxyVideoSink", "onFrame: " + (isLocal ? "local" : "remote") + ", count=" + localFrameDropCount);
        if(localFrameDropCount == 20 && isLocal) { // around 1 second later
            // drop first 5 frames && capture one frame
            saveLocalSnapShot(builDong, builHo, frame);
        }
        target.onFrame(frame);
    }

    private void saveLocalSnapShot(
            final String remoteBuilding,
            final String remoteUnit,
            final VideoFrame videoFrame) {
        String aptName = (String) SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE, "1234");
        String filePath = StorageHelper.getMediaStoragePath(StorageHelper.PATH_VISITOR);
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy_MM_dd_HH_mm_ss", Locale.getDefault());
        String timeString =  sdf.format(new Date());
        filePath += String.format(Locale.getDefault(),
                "%s/%s/%s/%s.jpg", aptName, remoteBuilding, remoteUnit, timeString);

        if(StringHelper.isAnyEmpty(aptName, remoteBuilding, remoteUnit, filePath)) {
            Log.e(TAG, "Save snapshot skipped: not configured");
            return;
        }

        File dir = new File(filePath).getParentFile();
        if(dir == null) {
            Log.e(TAG, "Failed to access dir: " + filePath);
            return;
        }
        // 상위 디렉터리까지 모두 생성
        if(!dir.exists() && !dir.mkdirs()) {
            Log.e(TAG, "Failed to create dir: " + dir.getAbsolutePath());
            return;
        }

        VideoFrame.I420Buffer buffer = videoFrame.getBuffer().toI420();

        int width = buffer.getWidth();
        int height = buffer.getHeight();

        // YUV 데이터를 JPEG로 변환
        byte[] yuvBytes = new byte[width * height * 3 / 2];

        ByteBuffer yBuffer = buffer.getDataY();
        ByteBuffer uBuffer = buffer.getDataU();
        ByteBuffer vBuffer = buffer.getDataV();
        int strideY = buffer.getStrideY();
        int strideU = buffer.getStrideU();
        int strideV = buffer.getStrideV();

        // I420(YUV420) -> NV21 변환
        byte[] nv21 = new byte[width * height * 3 / 2];

        // Y 채널 복사
        for (int i = 0; i < height; i++) {
            yBuffer.position(i * strideY);
            yBuffer.get(nv21, i * width, width);
        }

        // VU 채널 복사 (NV21은 VU 순서)
        int uvStart = width * height;
        for (int i = 0; i < height / 2; i++) {
            uBuffer.position(i * strideU);
            vBuffer.position(i * strideV);
            for (int j = 0; j < width / 2; j++) {
                nv21[uvStart++] = vBuffer.get(); // V
                nv21[uvStart++] = uBuffer.get(); // U
            }
        }

        YuvImage yuvImage = new YuvImage(nv21, ImageFormat.NV21, width, height, null);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        yuvImage.compressToJpeg(new android.graphics.Rect(0, 0, width, height), 90, out);

        byte[] jpegBytes = out.toByteArray();

        File file = new File(filePath);
        try (FileOutputStream fos = new FileOutputStream(file)) {
            fos.write(jpegBytes);
            fos.flush();

            Log.d(TAG,"스냅샷 저장 완료: " + file.getAbsolutePath());
            Log.i(TAG, "스냅샷 저장 완료: " + filePath);
        } catch (IOException e) {
            Log.e(TAG, "이미지 저장 실패: " + e.getMessage());
        }
    }
}