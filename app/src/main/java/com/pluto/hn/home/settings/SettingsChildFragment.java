/*
 * Copyright (c) 2024 PLUTO.CO,LTD. All rights reserved.
 *
 * This source code is protected by Republic of Korea and International copyright laws.
 * Reproduction and distribution of the source code without written permission of
 * the person who wro is prohibited.
 *
 * 본 소스는 대한민국 저작권 법에 의해 보호를 받는 저작물 이므로
 * 저작권자의 허락 없이 무단 전재와 무단 복제를 엄금 합니다.
 *
 */

package com.pluto.hn.home.settings;

import static java.lang.annotation.RetentionPolicy.SOURCE;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.FrameLayout;
import android.widget.ProgressBar;

import androidx.annotation.IntDef;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;

import com.pluto.hn.home.Lobby2Activity;
import com.pluto.hn.home.R;
import com.pluto.hn.home.databinding.FragmentSettingsBaseBinding;

import java.lang.annotation.Retention;
import java.util.ArrayList;

/**
 * A simple {@link Fragment} subclass.
 */
public abstract  class SettingsChildFragment extends Fragment
        implements SettingsBaseFragment.OnBackClickListener {

    protected SettingsBaseFragment baseFragment;
    private ProgressBar loadingSpinner;

    public SettingsChildFragment(SettingsBaseFragment parent) {
        baseFragment = parent;
        parent.setOnBackClickListener(this);
    }

    public abstract void onBackClick(SettingsBaseFragment parent);

    protected void hideKeyboardThen(Runnable afterHide) {
        Activity activity = getActivity();
        if (activity != null) {
            View view = activity.getCurrentFocus();
            if (view != null) {
                InputMethodManager imm = (InputMethodManager)
                        activity.getSystemService(Context.INPUT_METHOD_SERVICE);
                imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
                view.clearFocus();
            }

            new Handler().postDelayed(afterHide, 200); // 150~200ms 권장
        } else {
            afterHide.run(); // fallback
        }
    }
    private FrameLayout loadingOverlay; // 추가: 터치 차단용 오버레이
    protected void showLoadingSpinner() {
        if (loadingOverlay != null) return;

        Activity activity = getActivity();
        if (activity == null) return;

        // 루트 뷰 얻기
        ViewGroup rootView = activity.findViewById(android.R.id.content);
        if (rootView == null) return;

        activity.runOnUiThread(() -> {
            // 전체 화면 터치 차단용 FrameLayout 생성
            loadingOverlay = new FrameLayout(activity);
            loadingOverlay.setLayoutParams(new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
            ));
            loadingOverlay.setBackgroundColor(Color.parseColor("#80000000")); // 반투명 배경
            loadingOverlay.setClickable(true); // 터치 차단
            loadingOverlay.setFocusable(true); // 포커스 차단

            // ProgressBar 생성
            loadingSpinner = new ProgressBar(activity);
            loadingSpinner.setIndeterminate(true);
            int size = 150;

            FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                    size,
                    size,
                    Gravity.CENTER
            );
            loadingSpinner.setLayoutParams(params);

            // 오버레이에 ProgressBar 추가 후 루트 뷰에 오버레이 추가
            loadingOverlay.addView(loadingSpinner);
            rootView.addView(loadingOverlay);
        });
    }

    /** ✅ 뺑뺑이 숨기기 */
    protected void hideLoadingSpinner() {
        Activity activity = getActivity();
        if (activity == null || loadingOverlay == null) return;

        activity.runOnUiThread(() -> {
            ViewGroup rootView = activity.findViewById(android.R.id.content);
            if (rootView != null) {
                rootView.removeView(loadingOverlay);
            }
            loadingOverlay = null;
            loadingSpinner = null;
        });
    }
}
