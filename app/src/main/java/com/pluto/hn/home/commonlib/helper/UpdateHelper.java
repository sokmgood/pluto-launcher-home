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
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Environment;
import android.os.storage.StorageManager;
import android.os.storage.StorageVolume;
import android.util.Log;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import com.jcraft.jsch.Channel;
import com.jcraft.jsch.ChannelSftp;
import com.jcraft.jsch.JSch;
import com.jcraft.jsch.Session;
import com.pluto.hn.home.LauncherApp;
import com.pluto.hn.home.commonlib.model.UpdatePackage;
import com.pluto.hn.home.commonlib.utils.Logger;
import com.pluto.hn.home.settings.UserNotifyDialog;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.IOException;
import java.util.List;

public class UpdateHelper {
    private Context context;
    private static String swLastVersion = "0.4.5";

    private static final String TAG = "UpdateHelper";
    public UpdateHelper(Context context) {
        this.context = context;

    }
    public static void actUpdateProcess() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                // 네트워크 작업
                if (isVersionUpdated(swLastVersion)) {
                    showUpdateConfirmDialog();
                }
            }
        }).start();

    }

    public static void showUpdateConfirmDialog() {
        String ftpUrl = SettingsHelper.updateServer;
        int port = Integer.parseInt(SettingsHelper.updatePort);
        String userId = SettingsHelper.updateUser;
        String userPwd = SettingsHelper.updatePwd;
        String path = SettingsHelper.updatePath;
        String file = SettingsHelper.updateFile;

        Intent intent = new Intent();
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        intent.setClassName("com.pluto.hn.installer",
                "com.pluto.hn.installer.UpdateActivity");
        intent.putExtra("ip", ftpUrl);
        intent.putExtra("port", String.valueOf(port));
        intent.putExtra("usr", userId);
        intent.putExtra("pwd", userPwd);
        intent.putExtra("path", path);
        intent.putExtra("file", file);
        //intent.putExtra("config", updatePackage.toJson());
        LauncherApp.getInstance().startActivity(intent);
    }
    public static Boolean isVersionUpdated(String lastVersion) {
        return !lastVersion.equals(getPackageVersion(LauncherApp.getInstance(), "com.pluto.hn.home"));
    }
     public static int  isVersionUpdated() {
        int res = 2;
        try {
            String ftpUrl = SettingsHelper.updateServer;
            int port = Integer.parseInt(SettingsHelper.updatePort);
            String userId = SettingsHelper.updateUser;
            String userPwd = SettingsHelper.updatePwd;
            String path = SettingsHelper.updatePath;
            String file = SettingsHelper.updateFile;

            boolean isLatest = false;
            String DOWNLOAD_DIR = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).getPath();

            JSch ssh = new JSch();
            Session session = ssh.getSession(userId, ftpUrl, port);
            java.util.Properties config = new java.util.Properties();
            config.put("StrictHostKeyChecking", "no");
            session.setConfig(config);
            session.setPassword(userPwd);
            session.connect(3000);
            Channel channel = session.openChannel("sftp");
            channel.connect();

            ChannelSftp sftp = (ChannelSftp) channel;
            if (path.startsWith("/"))
                path = "." + path;
            else if (StringHelper.isEmpty(path))
                path = "/";
            Logger.d(TAG, "path = " + path);
            String currentDir = sftp.pwd();
            Logger.d(TAG, "Changed Directory = " + currentDir);
            sftp.cd(path);
            sftp.get(file,DOWNLOAD_DIR + "/" + file);
            try {
                BufferedReader bufferedReader = new BufferedReader(new FileReader(DOWNLOAD_DIR + "/" + file));
                StringBuilder builder = new StringBuilder();
                String line;
                while ((line = bufferedReader.readLine()) != null) {
                    builder.append(line);
                }
                Logger.d(TAG, builder.toString());
                UpdatePackage packageInfo = new Gson().fromJson(builder.toString(), UpdatePackage.class);
                Logger.d(TAG, packageInfo.toJson());
                if (!packageInfo.packages.isEmpty()) {
                    for (UpdatePackage.Item item : packageInfo.packages) {
                        // configuration 다온로드 OK!!!!
                        String currentVersion = getPackageVersion(LauncherApp.getInstance(), item.packageName);
                        Logger.d(TAG, "package name = " + item.packageName + " -> local: " + currentVersion + " / remote: " + item.version);
                        if (currentVersion.isEmpty()) {
                            res = 1;
                        } else if (!currentVersion.equals(item.version)) {
                            res = 1;
                        } else {
                                isLatest = true;
                                res = 2;
                        }
                    }
                }
            } catch (IOException | JsonSyntaxException e) {
                res =3;
                e.printStackTrace();

            }
        }
        catch (Exception e) {
            res =4;
            e.printStackTrace();

        }
        return res;
    }
    private static String getPackageVersion(Context context, String packageName) {
        try {
            PackageInfo packageInfo = context.getPackageManager().getPackageInfo(packageName, 0);
            return packageInfo.versionName;
        } catch (PackageManager.NameNotFoundException e) {
            //Handle exception
        }
        return "Package Not found";
    }

    public static void showUsbUpdateConfirmDialog(String patchFileName) {
        String ftpUrl = SettingsHelper.updateServer;
        int port = Integer.parseInt(SettingsHelper.updatePort);
        String userId = SettingsHelper.updateUser;
        String userPwd = SettingsHelper.updatePwd;
        String path = SettingsHelper.updatePath;
        String file = SettingsHelper.updateFile;

        Intent intent = new Intent();
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        intent.setAction("android.intent.action.usb_update");
        intent.setClassName("com.pluto.hn.installer",
                "com.pluto.hn.installer.UpdateActivity");
        intent.putExtra("file", file);
        //intent.putExtra("config", updatePackage.toJson());
        LauncherApp.getInstance().startActivity(intent);
    }
}
