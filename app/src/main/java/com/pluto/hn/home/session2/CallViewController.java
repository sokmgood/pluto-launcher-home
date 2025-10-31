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

import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import org.webrtc.SurfaceViewRenderer;

public class CallViewController {
    private final FrameLayout container;

    public CallViewController(FrameLayout container) {
        this.container = container;
    }

    public void showH323Preview(View h323Preview) {
        if (h323Preview == null) return;

        ViewGroup parent = (ViewGroup) h323Preview.getParent();
        if (parent != null) parent.removeView(h323Preview);

        h323Preview.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        container.removeAllViews();
        container.addView(h323Preview);
    }

    public void showWebRTCPreview(SurfaceViewRenderer renderer) {
        if (renderer == null) return;

        ViewGroup parent = (ViewGroup) renderer.getParent();
        if (parent != null) parent.removeView(renderer);

        renderer.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        container.removeAllViews();
        container.addView(renderer);
    }

    public void clear() {
        container.removeAllViews();
    }
}
