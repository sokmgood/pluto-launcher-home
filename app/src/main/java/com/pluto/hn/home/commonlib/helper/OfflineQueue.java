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

import com.google.gson.Gson;
import com.pluto.hn.home.db.Database;
import com.pluto.hn.home.db.PendingRequest;
import com.pluto.hn.home.db.PendingRequestDao;
import com.pluto.hn.home.db.Repository;

import java.util.Collections;
import java.util.Map;

public class OfflineQueue {
    private static OfflineQueue instance;
    private final PendingRequestDao dao;
    private final Gson gson = new Gson();

    private OfflineQueue(PendingRequestDao dao) {
        this.dao = dao;
    }

    // 전역 인스턴스 접근
    public static synchronized OfflineQueue getInstance() {
        if (instance == null) {
            instance = new OfflineQueue((PendingRequestDao) Database.getInstance().getPendingRequestDao());
        }
        return instance;
    }
    public void enqueue(String method, String url,
                        Map<String, String> headers, Object body, int maxRetries) {

        PendingRequest pr = new PendingRequest();
        pr.method = method;
        pr.url = url;
        pr.headersJson = gson.toJson(headers != null ? headers : Collections.emptyMap());
        pr.bodyJson = body != null ? gson.toJson(body) : null;
        pr.createdAt = System.currentTimeMillis();
        pr.tryCount = 0;
        pr.maxRetries = maxRetries;
        dao.insert(pr);

        // 전송 워커 트리거
        WorkScheduler.enqueueNowOrWhenConnected();
    }
}
