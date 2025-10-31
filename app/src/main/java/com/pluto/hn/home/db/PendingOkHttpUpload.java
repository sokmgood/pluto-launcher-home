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

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "pending_okhttp_upload")
public class PendingOkHttpUpload {
    @PrimaryKey(autoGenerate = true)
    public long id;


    @NonNull
    @ColumnInfo(name = "url")
    public String url;


    @NonNull @ColumnInfo(name = "image_path")
    public String imagePath;


    @NonNull @ColumnInfo(name = "serial_code")
    public String serialCode;


    @NonNull @ColumnInfo(name = "buil_code")
    public String builCode;


    @NonNull @ColumnInfo(name = "buil_dong")
    public String builDong;


    @Nullable
    @ColumnInfo(name = "buil_ho")
    public String builHo;


    @NonNull @ColumnInfo(name = "status")
    public String status = "failed"; // "pending" | "failed" | "done"


    @ColumnInfo(name = "try_count")
    public int tryCount = 0;


    @ColumnInfo(name = "last_try_at")
    public long lastTryAt = System.currentTimeMillis();
}