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

package com.pluto.hn.home.db;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "pending_requests")
public class PendingRequest {
    @PrimaryKey(autoGenerate = true) public long id;
    public String method;   // "POST", "PUT", ...
    public String url;
    public String headersJson; // Map<String,String> 직렬화
    public String bodyJson;    // Request body (JSON)
    public long createdAt;
    public int tryCount;
    public int maxRetries; // 예: 5
}