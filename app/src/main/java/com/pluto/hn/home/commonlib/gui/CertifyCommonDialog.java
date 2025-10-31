/*
 * Copyright (c) 2022-2024 PLUTO.CO,LTD. All rights reserved.
 *
 * This source code is protected by Republic of Korea and International copyright laws.
 * Reproduction and distribution of the source code without written permission of
 * the person who wro is prohibited.
 *
 * 본 소스는 대한민국 저작권 법에 의해 보호를 받는 저작물 이므로
 * 저작권자의 허락 없이 무단 전재와 무단 복제를 엄금 합니다.
 *
 */
package com.pluto.hn.home.commonlib.gui;

import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.text.Html;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.Surface;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import com.google.zxing.ResultPoint;
import com.pluto.hn.home.LauncherApp;
import com.pluto.hn.home.R;
import com.pluto.hn.home.commonlib.helper.SoundHelper;
import com.pluto.hn.home.commonlib.model.CertifyDevice;
import com.pluto.hn.home.commonlib.utils.AuthQRTokenUtil;
import com.journeyapps.barcodescanner.BarcodeCallback;
import com.journeyapps.barcodescanner.BarcodeResult;
import com.journeyapps.barcodescanner.DecoratedBarcodeView;
import com.pluto.hn.home.databinding.LayoutPlutoCommonDialogVer2Binding;

import java.util.List;

public class CertifyCommonDialog extends DialogFragment implements
        DialogInterface.OnDismissListener, Handler.Callback {
    private final static String TAG = CertifyCommonDialog.class.getSimpleName();
    public static final String ACTION_CertifyCommonDialog_RESPONSE = "com.example.app.DIALOG_RESPONSE";
    public static final String EXTRA_RESULT = "extra_result";
    public static final String EXTRA_AUTH_RESULT = "extra_auth_result";
    private final static int MSG_DISMISS_DIALOG = 10;
    private final Handler handler = new Handler(Looper.getMainLooper(), this);

    private LayoutPlutoCommonDialogVer2Binding binding;

    private CertifyDevice certifyDevice;
    private String remoteBuilding;
    private String remoteUnit;

    private DecoratedBarcodeView barcodeView;

    private long scanStartTime;

    private static final long SCAN_TIMEOUT_MS = 20000; // 10 seconds timeout
    private boolean scanSuccessful = false;

    public interface ExtendedBarcodeCallback extends BarcodeCallback {
        void onScanFailed();
    }
    public interface OnDialogShownListener {
        void onDialogShown();
    }

    private CallUnitDialog.OnDialogShownListener listener;

    public void setOnDialogShownListener(CallUnitDialog.OnDialogShownListener listener) {
        this.listener = listener;
    }
    private void startQRCerity() {
        // you don't need to know the device ip address
        // RTC server will automatically match two devices
        // QR 스캐너 인증 진행
        // 부모 Fragment 참조 얻기

        setCallStatus();
        scanStartTime = System.currentTimeMillis();
        Log.d(TAG, "startQRCerity called ");
        barcodeView.decodeContinuous(new BarcodeCallback() {
            @Override
            public void barcodeResult(BarcodeResult result) {
                scanSuccessful = true;
                handler.removeCallbacksAndMessages(null);

                // QR 코드 스캔 결과 처리
                Log.d(TAG, "read barcode" + result.getText());

                String base64 = result.getText();
                String passphrase = "Gayoloby0822!@#$aa!D@F";

                AuthQRTokenUtil.AuthInfo info = AuthQRTokenUtil.decryptAndParse(base64, passphrase);
                Log.d(TAG, "read barcode" + info.toString());


                if( info != null && info.activeNow )  {
                    Log.d(TAG, "send authenticated message " + result.getText());
                    SoundHelper.voicePlayer(requireActivity().getApplicationContext(), SoundHelper.VOICE_BARCODE_RECOG, false);
                    // 결과를 브로드캐스트로 전송
                    Intent intent = new Intent(ACTION_CertifyCommonDialog_RESPONSE);
                    intent.putExtra(EXTRA_RESULT, info);
                    LocalBroadcastManager.getInstance(requireContext())
                            .sendBroadcast(intent);
                }
                //Toast.makeText(getContext(), "스캔 결과: " + result.getText(), Toast.LENGTH_SHORT).show();
                dismiss();

            }
            @Override
            public void possibleResultPoints(List<ResultPoint> resultPoints) {
                // This method is called when possible result points are found
                long currentTime = System.currentTimeMillis();
                if (currentTime - scanStartTime > SCAN_TIMEOUT_MS) {
                    // Scan timeout occurred
                    handleScanFailure("Scan timeout. Please try again.");
                }
            }
        });
        adjustCameraRotation();

    }


    // 카메라 회전 처리
    public void adjustCameraRotation() {
        WindowManager windowManager = (WindowManager) requireContext().getSystemService(Context.WINDOW_SERVICE);
        int rotation = windowManager.getDefaultDisplay().getRotation();
        int degrees = 0;
        switch (rotation) {
            case Surface.ROTATION_0:
                degrees = 0;
                break;
            case Surface.ROTATION_90:
                degrees = 90;
                break;
            case Surface.ROTATION_180:
                degrees = 180;
                break;
            case Surface.ROTATION_270:
                degrees = 270;
                break;
        }
        barcodeView.setRotation(degrees);
    }
    @Override
    public void onConfigurationChanged(@NonNull Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        adjustCameraRotation();
    }
    private void handleScanFailure(String message) {
        if (getContext() != null) {
            Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
        }
        // Add any additional failure handling logic here
        // For example, you might want to update UI, log the failure, etc.
    }

    public static CertifyCommonDialog make(@NonNull Context context,
                                           String dong, String ho, CertifyDevice certifyDevice) {
        return new CertifyCommonDialog(context, dong, ho, certifyDevice);
    }

    public static CertifyCommonDialog certifyQr(@NonNull Context context, String dong, String ho) {
        return make(context, dong, ho, CertifyDevice.QR);
    }


    public CertifyCommonDialog(@NonNull Context context,
                               String dong, String ho, CertifyDevice certifyDevice) {
        super();
        Bundle bundle = new Bundle();
        bundle.putString("addressDong", dong);
        bundle.putString("addressHo", ho);
        bundle.putString("certifyDevice", certifyDevice.toString());
        setArguments(bundle);
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        //

    }
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = LayoutPlutoCommonDialogVer2Binding.inflate(inflater, container, true);
        barcodeView = binding.barcodeScanner;

        barcodeView.setStatusText("바코드를 보여주세요");
        if(getArguments() != null) {
            remoteBuilding = getArguments().getString("addressDong");
            remoteUnit = getArguments().getString("addressHo");

            String certifyDevice = getArguments().getString("certifyDevice");

            if(CertifyDevice.QR.toString().equals(certifyDevice)) {
                Log.d(TAG, "QR Scan Start");
                this.certifyDevice = CertifyDevice.QR;
                startQRCerity();
            }

        }

        binding.buttonLayout.setOnClickListener( v -> {
            dismiss();
        });

        return binding.getRoot();
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        // The only reason you might override this method when using onCreateView() is
        // to modify any dialog characteristics. For example, the dialog includes a
        // title by default, but your custom layout might not need it. So here you can
        // remove the dialog title, but you must call the superclass to get the Dialog.
        Dialog dialog = super.onCreateDialog(savedInstanceState);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setCancelable(false);
        setStyle(STYLE_NO_FRAME, R.style.Europa_Fragment_CommonDialog);
        return dialog;
    }
    @Override

    public void onStart() {
        super.onStart();

        Dialog dialog = getDialog();
        if (dialog != null && dialog.getWindow() != null) {
            Window window = dialog.getWindow();

            // 1. 어두운 배경 제거
            window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);

            // 2. 배경 완전 투명하게
            //window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.setBackgroundDrawable(
                    new ColorDrawable(Color.parseColor("#80000000"))  // #AARRGGBB 형태
            );

            dialog.setCanceledOnTouchOutside(false); // 👈 외부 터치 시 닫히지 않도록 설정
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        // 반드시 Resume 안에서 실행해야 한다.
        if(getDialog() != null  && getDialog().getWindow() != null)
            getDialog().getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        refreshDismissMessage();
        barcodeView.resume();

        if(listener != null) listener.onDialogShown();
    }
    @Override
    public void onPause() {
        super.onPause();
        barcodeView.pause();
    }
    @Override
    public void onDestroyView() {
        super.onDestroyView();
    }

    @Override
    public boolean handleMessage(@NonNull Message message) {
        if(message.what == MSG_DISMISS_DIALOG) {
            dismiss(); // close dialog
        }
        return false;
    }

    private void refreshDismissMessage() {
        handler.removeCallbacksAndMessages(null);
        handler.sendEmptyMessageDelayed(MSG_DISMISS_DIALOG, 30000);
    }



    private void setCallStatus() {

        switch(certifyDevice) {
            case QR:
                //binding.imageView.setImageResource(R.drawable.icon_barcode);
                binding.primaryText.setText(Html.fromHtml("<font >메세지로 받으신</font><br> "+
                        "<font color='#439bff'>바코드</font>를<br>" +
                        "인식해 주세요 <br>"));
                binding.secondaryText.setText(R.string.wait_barcode_sensing);
                binding.buttonText.setText("닫기");
                break;
        }

    }
    @Override
    public void onDismiss(@NonNull DialogInterface dialog) {
        super.onDismiss(dialog);
        // 정리 작업
        Log.d(TAG, "onDismiss()");
        Intent intent = new Intent(LauncherApp.ACTION_KEY_DOWN_EVENT);
        LocalBroadcastManager.getInstance(requireContext())
                .sendBroadcast(intent);
    }

}
