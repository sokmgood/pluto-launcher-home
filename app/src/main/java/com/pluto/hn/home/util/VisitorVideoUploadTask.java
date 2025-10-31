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


package com.pluto.hn.home.util;

import android.content.Context;

import com.pluto.hn.home.BuildConfig;
import com.pluto.hn.home.LauncherApp;
import com.pluto.hn.home.commonlib.helper.ComplexWsHelper;
import com.pluto.hn.home.commonlib.helper.EthernetHelper;
import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.commonlib.helper.StringHelper;
import com.pluto.hn.home.commonlib.utils.Logger;
import com.jcraft.jsch.Channel;
import com.jcraft.jsch.ChannelSftp;
import com.jcraft.jsch.JSch;
import com.jcraft.jsch.Session;
import com.jcraft.jsch.SocketFactory;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.UnknownHostException;
import java.util.Random;

public class VisitorVideoUploadTask {

    static class MySocketFactory implements SocketFactory {
        private final String localAddress;
        private final int localPort;
        public MySocketFactory(Context context) {
            localAddress = EthernetHelper.getIpAddress(context);
            // try to avoid any other port
            localPort = new Random().nextInt(1000) + 52000; //52000 ~ 53000;
        }

        @Override
        public Socket createSocket(String host, int port) throws IOException, UnknownHostException {
            Socket socket = new Socket();
            socket.bind(new InetSocketAddress(localAddress, localPort));
            Logger.e(TAG, "SocketFactory binding to " + localAddress + ":" + localPort);
            socket.connect(new InetSocketAddress(host, port));
            return socket;
        }

        @Override
        public InputStream getInputStream(Socket socket) throws IOException {
            return socket.getInputStream();
        }

        @Override
        public OutputStream getOutputStream(Socket socket) throws IOException {
            return socket.getOutputStream();
        }
    }

    private static final String TAG = VisitorVideoUploadTask.class.getSimpleName();
    private String filename;
    private String path;

    private boolean running;

    /**
     * You need set this before starting the thread
     * @param localFile local file name to upload
     */
    public void setLocalFile(String localFile) {
        filename = localFile;
    }

    /**
     * You need set this before starting the thread
     * @param uploadPath server path
     */
    public void setUploadPath(String uploadPath) {
        path = uploadPath;
    }

    public boolean isRunning() {
        return running;
    }

    public void checkHostAndUpload() {
        running = true;
        String host = (String) SettingsHelper.get(SettingsHelper.ADMIN__FTP_IPADDR, "");
        ReachableCheck.start(host, this::startThread);
    }

    private void startThread(boolean reachable) {
        // this executed on OTHER THREAD
        if(reachable) {
            new Thread(new Runnable() {
                @Override
                public void run() {
                    internalUploadNow();
                }
            }).start();
        } else {
            running = false;
            if(new File(filename).exists()) {
                // remove file when is fails
                new File(filename).delete();
            }
        }
    }

    private final static boolean REMOVE_ORIGINAL_VIDEO_FILE = false; // false for test

    private void internalUploadNow() {
        String host = (String) SettingsHelper.get(SettingsHelper.ADMIN__FTP_IPADDR, "");
        int port = (int) SettingsHelper.get(SettingsHelper.ADMIN__FTP_PORT, 0);
        String username = (String) SettingsHelper.get(SettingsHelper.ADMIN__FTP_USERNAME, "");
        String password = (String) SettingsHelper.get(SettingsHelper.ADMIN__FTP_PASSWORD, "");
        if (StringHelper.isEmpty(host) ||
                StringHelper.isEmpty(username) ||
                StringHelper.isEmpty(password) ||
                port == 0) {
            Logger.e(TAG, "host or username or password or port is empty!!!");
            running = false;
            if(new File(filename).exists()) {
                // remove file when is fails
                new File(filename).delete();
            }
            return;
        }

        Session session = null;
        Channel channel = null;
        ChannelSftp channelSftp = null;
        FileInputStream in = null;

        try {
            Logger.d(TAG, filename + " to " + host + "/" + port + ":" + username + "@" + password);
            String localFile = filename; // 전송 파일 위치(로컬)
            String serverPath = path; // 대상 디렉토리(서버)
            // 변수 설정 end
            File file = new File(localFile);
            if (file.length() == 0) {
                running = false;
                if(new File(filename).exists()) {
                    // remove file when is fails
                    new File(filename).delete();
                }
                return; // file size check
            }

            JSch jsch = new JSch();

            session = jsch.getSession(username, host, port);
            session.setPassword(password);

            java.util.Properties config = new java.util.Properties();
            config.put("StrictHostKeyChecking", "no"); // 인증서 검사를 하지 않음
            session.setConfig(config);
            session.setSocketFactory(new MySocketFactory(LauncherApp.getInstance()));
            session.connect();

            channel = session.openChannel("sftp");
            channel.connect();
            channelSftp = (ChannelSftp) channel;
            in = new FileInputStream(file);
            //TODO: SFTP mkdir 퍼미션 에러 발생.
            String[] paths = serverPath.split("/");
            for (String path : paths) {
                try {
                    channelSftp.mkdir(path);
                } catch (Exception ignore) {
                }
                channelSftp.cd(path);
            }
            //channelSftp.cd(serverPath);
            channelSftp.put(in, file.getName());

            ComplexWsHelper.notifyVisitor(serverPath, file.getName());

        } catch (Exception e) {
            Logger.e(TAG, "sftp connection error = " + e.getMessage());
        } finally {
            try {
                if (in != null) in.close();
                if (channelSftp != null) channelSftp.exit();
                if (channel != null) channel.disconnect();
                if (session != null) session.disconnect();
                if(BuildConfig.REMOVE_ORIGINAL_VISITOR_VIDEO) {
                    // always remove local file
                    if (new File(filename).exists()) {
                        // remove file when is fails
                        new File(filename).delete();
                    }
                }
            } catch (Exception e) {
                Logger.e(TAG, "sftp disconnect error = " + e.getMessage());
            }
        }
        running = false;
    }
}
