/*
 * Copyright (c) 2024 PLUTO.CO,LTD. All rights reserved.
 *
 * This source code is protected by Republic of Korea and International copyright laws.
 * Reproduction and distribution of the source code without written permission of
 * SJSOFT. CO, LTD. is prohibited.
 *
 * 본 소스는 대한민국 저작권 법에 의해 보호를 받는 저작물 이므로
 * SJSOFT. CO, LTD.의 허락 없이 무단 전재와 무단 복제를 엄금 합니다.
 *
 */

package com.pluto.hn.home.commonlib.helper;
import android.content.Context;
import android.os.Environment;
import android.os.storage.StorageManager;
import android.os.storage.StorageVolume;
import android.util.Log;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.List;

public class UsbStorageHelper {
    private Context context;
    private StorageManager storageManager;

    public UsbStorageHelper(Context context) {
        this.context = context;
        this.storageManager = (StorageManager) context.getSystemService(Context.STORAGE_SERVICE);
    }

    // USB 스토리지 마운트 여부 확인
    public boolean isUsbStorageMounted() {
        List<StorageVolume> storageVolumes = storageManager.getStorageVolumes();

        for (StorageVolume volume : storageVolumes) {
            // 이동식 저장소(USB) 확인
            if (!volume.isPrimary() && volume.isRemovable()) {
                return volume.getState().equals(Environment.MEDIA_MOUNTED);
            }
        }
        return false;
    }

    // USB 스토리지 경로 가져오기
    public String getUsbStoragePath() {
        File[] externalStorageFiles = context.getExternalFilesDirs(null);
        for (File file : externalStorageFiles) {
            String path = file.getAbsolutePath();
            if (!(path.contains("/storage/emulated/") || path.contains("/dev/null/"))) {
                String appPath = "Android/data/" + context.getApplicationContext().getPackageName() + "/files";
                return path.replace(appPath, "");

            }
        }
        return null;
    }

    // 파일 복사 실행
    public boolean copyFolderToUsb(String sourcePath, String usbPath) {
        if (!isUsbStorageMounted()) {
            Log.e("USB", "USB storage is not mounted");
            return false;
        }

        File sourceFolder = new File(sourcePath);
        File usbFolder = new File(usbPath);

        try {
            copyFolder(sourceFolder, usbFolder);
            return true;
        } catch (IOException e) {
            Log.e("USB", "Copy failed: " + e.getMessage(),e);
            return false;
        }
    }

    // 폴더 복사 재귀 함수
    private void copyFolder(File source, File destination) throws IOException {
        if (source.isDirectory()) {
            if (!destination.exists()) {
                destination.mkdirs();
            }

            String[] files = source.list();
            for (String file : files) {
                File srcFile = new File(source, file);
                File destFile = new File(destination, file);
                copyFolder(srcFile, destFile);
            }
        } else {
            copyFile(source, destination);
        }
    }

    // 파일 복사
    private void copyFile(File source, File destination) throws IOException {
        try (FileInputStream in = new FileInputStream(source);
             FileOutputStream out = new FileOutputStream(destination)) {
            byte[] buffer = new byte[1024];
            int length;
            while ((length = in.read(buffer)) > 0) {
                out.write(buffer, 0, length);
            }
        }
    }
    // 폴더 내의 모든 내용 삭제 메소드
    public boolean deleteDirectoryContents(String path) {
        File directory = new File(path);
        if (!directory.exists()) {
            return true; // 폴더가 없으면 true 반환
        }

        try {
            deleteRecursive(directory);
            return true;
        } catch (Exception e) {
            Log.e("USB", "Delete failed: " + e.getMessage());
            return false;
        }
    }
    // 재귀적으로 폴더와 파일 삭제
    private void deleteRecursive(File fileOrDirectory) {
        if (fileOrDirectory.isDirectory()) {
            for (File child : fileOrDirectory.listFiles()) {
                deleteRecursive(child);
            }
        }
        fileOrDirectory.delete();
    }
}
