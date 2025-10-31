/*
 * Copyright (c) 2024 PLUTO.CO,LTD. All rights reserved.
 *
 * This source code is protected by Republic of Korea and International copyright laws.
 * Reproduction and distribution of the source code without written permission of
 * PLUTO. CO, LTD. is prohibited.
 *
 * 본 소스는 대한민국 저작권 법에 의해 보호를 받는 저작물 이므로
 * PLUTO. CO, LTD.의 허락 없이 무단 전재와 무단 복제를 엄금 합니다.
 *
 */

package com.pluto.hn.home.dialog;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.os.Bundle;
import android.util.Log;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.widget.CalendarView;
import android.widget.DatePicker;
import android.widget.EditText;

import androidx.annotation.NonNull;

import com.pluto.hn.home.R;
import com.pluto.hn.home.databinding.CustomDatePickerBinding;
import com.pluto.hn.home.databinding.FragmentSettingsNetworkBinding;
import com.pluto.hn.home.databinding.LayoutDoorOpenDialogBinding;
import com.pluto.hn.home.databinding.LayoutQuestionDialogBinding;

import java.util.Calendar;
import java.util.zip.Inflater;

public class CustomDatePIckerDialog extends AlertDialog {

    public interface onDateSelectedListener {
        void onDateSet(int year, int month, int dayOfMonth);
    }
    private  onDateSelectedListener listener;
    private CalendarView calendarView;
    private long selectedDateInMillis;
    private CustomDatePickerBinding binding;


    public CustomDatePIckerDialog(@NonNull Context context, onDateSelectedListener listener, int year, int month, int dayOfMonth) {
        super(context);

        this.listener = listener;

        View view = LayoutInflater.from(context).inflate(R.layout.custom_date_picker, null);
        binding = CustomDatePickerBinding.bind(view);
        setView(binding.getRoot());


        //setContentView(R.layout.custom_date_picker); // Inflate your custom layout
        Log.d("customtest", "onloaded");
        // Customize the dialog
        binding.datepicker.setMinDate(System.currentTimeMillis() - 1000); // Set minimum date to yesterday


        binding.btnOk.setOnClickListener(v -> {
            Log.d("customtest", "onclicked");
            // Handle date selection
            int yearSelected = binding.datepicker.getYear();
            int monthSelected = binding.datepicker.getMonth();
            int dayOfMonthSelected = binding.datepicker.getDayOfMonth();
            listener.onDateSet(yearSelected, monthSelected, dayOfMonthSelected);
            dismiss();
        });

        binding.btnCancel.setOnClickListener(v -> {
            dismiss();;
        });
    }

    public CustomDatePIckerDialog onDateSelectedListener(CustomDatePIckerDialog.onDateSelectedListener listener) {
        this.listener = listener;
        return this;
    }
    public Calendar getSelectedDate() {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(selectedDateInMillis);
        return calendar;
    }


}
