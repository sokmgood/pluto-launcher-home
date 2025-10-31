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

package com.pluto.hn.home.commonlib.uploader;

import androidx.annotation.Nullable;

public class OkHttpUploadJob {
    public String url; // 사용하지 않으면 ImageUploader.ENDPOINT 사용
    public String imagePath;
    public String serialCode;
    public String builCode;
    public String builDong;
    @Nullable
    public String builHo;


    public OkHttpUploadJob(String url,
                           String imagePath,
                           String serialCode,
                           String builCode,
                           String builDong,
                           @Nullable String builHo) {
        this.url = url;
        this.imagePath = imagePath;
        this.serialCode = serialCode;
        this.builCode = builCode;
        this.builDong = builDong;
        this.builHo = builHo;
    }
}