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

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface PendingRequestDao {
    @Insert
    long insert(PendingRequest pr);
    @Query("SELECT * FROM pending_requests ORDER BY id ASC LIMIT :limit")
    List<PendingRequest> fetchBatch(int limit);
    @Query("DELETE FROM pending_requests WHERE id = :id")
    void delete(long id);
    @Query("UPDATE pending_requests SET tryCount = tryCount + 1 WHERE id = :id")
    void bumpTryCount(long id);
}