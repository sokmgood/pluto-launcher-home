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

import android.content.Context;
import android.util.AttributeSet;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RadioGroup;
import com.pluto.hn.home.settings.ToggleButton;

import java.util.ArrayList;
import java.util.List;

public class ToggleGroup extends RadioGroup {

    private static final String TAG = ToggleGroup.class.getSimpleName();
    private List<ToggleButton> buttons = new ArrayList<>();

    public interface OnToggledListener {
        void onToggled(View view, String tag);
    }
    private OnToggledListener toggledListener;
    public void setOnToggledListener(OnToggledListener listener) {
        toggledListener = listener;
    }

    public ToggleGroup(Context context) {
        this(context, null);
    }

    public ToggleGroup(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        listOutButtons(this);
    }

    private void listOutButtons(View view) {

        if(view instanceof ToggleButton) {
            ((ToggleButton)view).setOnSelectionChangedListener(this::onButtonSelected);
            buttons.add((ToggleButton) view);
            return;
        }

        if(view instanceof ViewGroup) {
            ViewGroup viewGroup = (ViewGroup) view;
            for (int i = 0; i < viewGroup.getChildCount(); i++) {
                View v = viewGroup.getChildAt(i);
                if (v instanceof ViewGroup) {
                    listOutButtons(v);
                }
                else if(v instanceof ToggleButton) {
                    ((ToggleButton)v).setOnSelectionChangedListener(this::onButtonSelected);
                    buttons.add((ToggleButton) v);
                }
            }
        }
    }

    public String getSelectedTag() {
        for(ToggleButton button : buttons) {
            if(button.isSelected())
                return button.getTag().toString();
        }
        return ""; // nothing selected
    }

    private void onButtonSelected(ToggleButton btn, boolean selected) {
        for(ToggleButton button : buttons) {
            if(button != btn) { button.setSelected(!selected);}
        }
        if(toggledListener != null) {
            toggledListener.onToggled(this, btn.getTag().toString());
        }
    }

    public void setSelected(String tag) {
        for(ToggleButton button : buttons) {
            button.setSelected(button.getTag().toString().equals(tag));
        }
    }

}
