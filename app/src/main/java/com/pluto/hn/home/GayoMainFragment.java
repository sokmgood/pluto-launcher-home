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

package com.pluto.hn.home;

import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;

import android.graphics.Color;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.fragment.app.Fragment;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;


import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.provider.Settings;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.SoundEffectConstants;
import android.view.View;
import android.view.ViewGroup;


import com.pluto.hn.home.commonlib.gui.CallPatrolDialog;
import com.pluto.hn.home.commonlib.gui.CallSessionDialog;
import com.pluto.hn.home.commonlib.gui.CallUnitDialog;
import com.pluto.hn.home.commonlib.gui.CertifyCommonDialog;
import com.pluto.hn.home.commonlib.helper.EntranceLogHelper;
import com.pluto.hn.home.commonlib.helper.PasswordDBHelper;
import com.pluto.hn.home.commonlib.helper.QrNumberDBHelper;
import com.pluto.hn.home.commonlib.helper.RFCardDBHelper;
import com.pluto.hn.home.commonlib.helper.RestFulApiRequestHelper;
import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.commonlib.helper.SocketClientHelper;
import com.pluto.hn.home.commonlib.helper.SoundHelper;
import com.pluto.hn.home.commonlib.helper.StringHelper;
import com.pluto.hn.home.commonlib.helper.TimeHelper;
import com.pluto.hn.home.commonlib.utils.AuthQRTokenUtil;
import com.pluto.hn.home.commonlib.utils.Logger;
import com.pluto.hn.home.commonlib.utils.Utils;
import com.pluto.hn.home.databinding.FragmentGayoMainBinding;
import com.pluto.hn.home.databinding.WallpadFragmentMainBinding;
import com.pluto.hn.home.service.BLEService;
import com.pluto.hn.home.service.SensorService;
import com.pluto.hn.home.dialog.DoorOpenDialog;


import org.conscrypt.Conscrypt;
import org.json.JSONException;
import org.json.JSONObject;

import java.security.Security;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link GayoMainFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class GayoMainFragment extends Fragment implements Handler.Callback {

    private static final String TAG = GayoMainFragment.class.getSimpleName();
    private WallpadFragmentMainBinding binding;

    private BroadcastReceiver receiver;

    private final static int TIME_TICK = 1000;
    private final static int MSG_UPDATE_TIME = 10;
    public final static int QR_VERTIFIED = 11;
    public final static int DOOR_OPEN = 12;


    public final static int CARD_VERTIFIED = 13;
    public final static int BLE_VERTIFIED = 14;
    public final static int PATROL_VERTIFIED = 15;
    public final static int BLE_AUTODOOR = 16;

    private long lastInputTextTime = 0;


    private final Handler handler = new Handler(Looper.getMainLooper(), this);

    private final java.util.concurrent.atomic.AtomicBoolean clickLocked = new java.util.concurrent.atomic.AtomicBoolean(false);
    private long lastClickAt = 0L;
    private static final long DEBOUNCE_MS = 1000;


    private boolean acquireClick() {
        long now = android.os.SystemClock.uptimeMillis();
        Log.d(TAG, "▶ 클릭 시도: now=" + now +
                ", lastClickAt=" + lastClickAt +
                ", diff=" + (now - lastClickAt) +
                ", clickLocked=" + clickLocked.get());

        // 짧은 시간 내 연속 클릭 방지
        if (now - lastClickAt < DEBOUNCE_MS) {
            Log.w(TAG, "⚠ 클릭 무시: DEBOUNCE (" + (now - lastClickAt) + "ms < " + DEBOUNCE_MS + "ms)");
            return false;
        }
        if (clickLocked.get()) return false;

        // 클릭 시점 갱신
        lastClickAt = now;

        // 락 설정 시도 (원자적)
        boolean locked = clickLocked.compareAndSet(false, true);
        Log.d(TAG, "✅ compareAndSet(false→true) 결과=" + locked);

        if (!locked) {
            Log.w(TAG, "⚠ 클릭 무시: compareAndSet 실패 (이미 잠금 중)");
        } else {
            Log.d(TAG, "🔒 클릭 잠금 성공 (락 획득)");
        }

        return locked;
    }
    private void releaseClick() { clickLocked.set(false);
        Log.d(TAG, "🔓 클릭 잠금 해제됨");}

    RestFulApiRequestHelper.OnApiCallResponseListener callResponseListener;
    public void setListener(RestFulApiRequestHelper.OnApiCallResponseListener listener) {
        this.callResponseListener = listener;
    }
    private String dialNumber = "";
    private final Map<Integer, Integer> weatherMap = new HashMap<>() {{
        put(0, R.drawable.lobbyphone_main_w_2);
        put(1, R.drawable.weather_1);
        put(2, R.drawable.lobbyphone_main_w_2);
        put(3, R.drawable.weather_3);
        put(4, R.drawable.weather_4);
        put(5, R.drawable.weather_5);
        put(6, R.drawable.weather_6);
        put(7, R.drawable.weather_7);
        put(8, R.drawable.weather_8);
        put(9, R.drawable.lobbyphone_main_w_9);
        put(10, R.drawable.lobbyphone_main_w_10);
        put(11, R.drawable.lobbyphone_main_w_11);
        put(12, R.drawable.lobbyphone_main_w_12);
        put(13, R.drawable.lobbyphone_main_w_r);

    }};
    private static long infinityRunnableCount = 0;
    //미사용
    private final Runnable infiniteRunRunnable = new Runnable() {
        @Override
        public void run() {
            infinityRunnableCount++;
            // update time
            Log.d(TAG, "check infiniteRunRunnable");
            updateTime();
            if ((Boolean) SettingsHelper.get(SettingsHelper.ADMIN__EMERGENCY_ALERTED_SHOW, false)) {
                Intent intent = new Intent(LauncherApp.getInstance(), EmergencyAlertActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                LauncherApp.getInstance().startActivity(intent);
            }
            if(infinityRunnableCount >= Long.MAX_VALUE)
                infinityRunnableCount = 0;

//            if(infinityRunnableCount % 60 == 0)
//                //requestWeather();
            if(infinityRunnableCount % 10 == 0) {
                Log.d(TAG, "check test clear()");
                if(  System.currentTimeMillis() - lastInputTextTime >  15000 ) {
                    clearInputTextView();
                }
            }
            // run forever.
            handler.postDelayed(infiniteRunRunnable, TIME_TICK);
        }
    };
    private final SocketClientHelper.SocketCallback socketCallback = new SocketClientHelper.SocketCallback() {
        @Override
        public void onMessageReceived(String message) {
          Logger.d(TAG, "EV onMessageReceived: " + message);
        }

        @Override
        public void onConnectionStateChanged(boolean isConnected) {
          Logger.d(TAG, "EV onConnectionStateChanged: " + isConnected);
        }
    };
    public GayoMainFragment() {
        // Required empty public constructor
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param bundle Parameter 1.
     * @return A new instance of fragment GayoMainFragment.
     */
    // TODO: Rename and change types and number of parameters
    public static GayoMainFragment newInstance(Bundle bundle) {
        GayoMainFragment fragment = new GayoMainFragment();
        fragment.setArguments(bundle);
        return fragment;
    }



    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            // do something
        }

        installConscrypt(); //just check
    }

    private void setupBroadcastReceiver() {
        receiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                Logger.e(TAG, "service  sendBroadcastCard for bleModule" + intent.getAction());
                if (CallSessionDialog.ACTION_DIALOG_RESPONSE.equals(intent.getAction())) {
                    Log.d(TAG, "onReceive ACTION_DIALOG_RESPONSE");
                    String result = intent.getStringExtra(CallSessionDialog.EXTRA_RESULT);
                    Message message = handler.obtainMessage();
                    message.what = DOOR_OPEN;
                    message.obj = result;
                    handler.sendMessage(message);
                }
                if (CertifyCommonDialog.ACTION_CertifyCommonDialog_RESPONSE.equals(intent.getAction())) {

                    //String result = intent.getStringExtra(CertifyCommonDialog.EXTRA_RESULT);
                    AuthQRTokenUtil.AuthInfo info = intent.getParcelableExtra("extra_result");
                    Message message = handler.obtainMessage();
                    message.what = QR_VERTIFIED;
                    message.obj = info;
                    handler.sendMessage(message);
                }
                if( BLEService.CARD_DETECTED.equals(intent.getAction()) ) {
                    Log.d(TAG, "onReceive BLEService.CARD_DETECTEDE");
                    String result = intent.getStringExtra("cardNumber");
                    Message message = handler.obtainMessage();
                    message.what = CARD_VERTIFIED;
                    message.obj = result;
                    handler.sendMessage(message);
                }
                if (BLEService.BLE_DETECTED.equals(intent.getAction())) {
                    Log.d(TAG, "onReceive BLEService.BLE_DETECTED");
                    String result = intent.getStringExtra("openFlag");
                    Message message = handler.obtainMessage();
                    message.what = BLE_VERTIFIED;
                    message.obj = result;
                    handler.sendMessage(message);
                }
                if (BLEService.AUTODOOR_DETECTED.equals(intent.getAction())) {
                    Log.d(TAG, "onReceive BLEService.AUTODOOR_DETECTED");
                    String result = intent.getStringExtra("openFlag");
                    Message message = handler.obtainMessage();
                    message.what = BLE_AUTODOOR;
                    message.obj = result;
                    handler.sendMessage(message);
                }
                if (CallPatrolDialog.ACTION_PatrolDialog_RESPONSE.equals(intent.getAction())) {
                    Log.d(TAG, "onReceive patrolDialog");
                    String result = intent.getStringExtra("extra_result");
                    Message message = handler.obtainMessage();
                    message.what = PATROL_VERTIFIED;
                    message.obj = result;
                    handler.sendMessage(message);
                }

            }
        };
    }


    private void installConscrypt() {
        try {
            Security.insertProviderAt(Conscrypt.newProvider(), 1);
        } catch (Exception e) {
           Log.e(TAG, "installConscrypt error", e);
        }
    }



    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        binding = WallpadFragmentMainBinding.inflate(inflater, container, false);

        binding.callOffice.setOnClickListener(this::onCallOfficeClicked);


         setupBroadcastReceiver();

        return binding.getRoot();
    }
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

    }
    @Override
    public void onResume() {
        super.onResume();
        Log.d(TAG, "onResume에서 호출되었습니다.");
        View statusBarWidget = getActivity().findViewById(R.id.status_bar);
        if (statusBarWidget != null) {
            //statusBarWidget.setBackgroundColor(Color.parseColor("#FFFFFF"));

        }
        View statusBarWidgetLogo = getActivity().findViewById(R.id.main_icon);
        if (statusBarWidgetLogo != null) {
            statusBarWidgetLogo.setVisibility(View.INVISIBLE);

        }
        handler.sendEmptyMessage(MSG_UPDATE_TIME);
        requestWeather();        // 브로드캐스트 리시버 등록

        IntentFilter filter = new IntentFilter();
        filter.addAction(CertifyCommonDialog.ACTION_CertifyCommonDialog_RESPONSE);
        filter.addAction(CallSessionDialog.ACTION_DIALOG_RESPONSE);
        filter.addAction(BLEService.BLE_DETECTED);
        //filter.addAction(BLEService.STATE_DETECTED);
        filter.addAction(BLEService.CARD_DETECTED);
        filter.addAction(CallPatrolDialog.ACTION_PatrolDialog_RESPONSE);
        filter.addAction(BLEService.AUTODOOR_DETECTED);

        LocalBroadcastManager.getInstance(requireContext())
                .registerReceiver(receiver, filter);
    }

    @Override
    public void onPause() {
        super.onPause();
        LocalBroadcastManager.getInstance(requireContext()).unregisterReceiver(receiver);
    }

    @Override
    public void onDestroyView() {

        binding = null;
        super.onDestroyView();
        SocketClientHelper.getInstance().unregisterCallback(socketCallback);
    }
    private void updateTime() {
        Calendar calendar = Calendar.getInstance();
        //"%d년 %d월 %d일 %s"
        String date = String.format(Locale.getDefault(), "%d월 %d일 (%s)",
                (calendar.get(Calendar.MONTH)+1),
                calendar.get(Calendar.DATE),
                Utils.getDayOfWeekString(calendar.get(Calendar.DAY_OF_WEEK)));

        int hour = calendar.get(Calendar.HOUR)== 0 ? 12:calendar.get(Calendar.HOUR);
        String apm = (calendar.get(Calendar.HOUR_OF_DAY) >= 12 ? "pm":"am");


        if( binding != null  ) {
            if( (Boolean)SettingsHelper.get(SettingsHelper.ADMIN__MAIN_SCREEN_TIME, true) ) {

            }
        }
    }

    private void requestWeather() {
        if( (Boolean)SettingsHelper.get(SettingsHelper.ADMIN__ENABLE_NETWORK,true) ) {
            callResponseListener = this::onCallback;
            RestFulApiRequestHelper apiHelper = new RestFulApiRequestHelper(getContext(), (RestFulApiRequestHelper.OnApiCallResponseListener) this::onCallback);
            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                @Override
                public void run() {
                    //IpConfigure ipConfigure = EthernetHelper.getIpConfiguration(getContext());
                    //Toast.makeText(getContext(), ipConfigure.toString(), Toast.LENGTH_SHORT).show();
                    apiHelper.getRegistrationInfoToServer("weather");
                }
            }, 2000);
        }

//        String token = ComplexWsHelper.requestWeather();
//        if(!token.equals(ComplexWsHelper.REQ_FAILED)) { //ok
//            Logger.d(TAG, "requesting weather failed");
//        }

    }

    private void requestQrAuthen(AuthQRTokenUtil.AuthInfo qrinfo) {
        if( (Boolean)SettingsHelper.get(SettingsHelper.ADMIN__ENABLE_NETWORK,true) ) {
            callResponseListener = this::onCallback;
            RestFulApiRequestHelper apiHelper = new RestFulApiRequestHelper(getContext(), (RestFulApiRequestHelper.OnApiCallResponseListener) this::onCallback);
            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                @Override
                public void run() {
                    //IpConfigure ipConfigure = EthernetHelper.getIpConfiguration(getContext());
                    //Toast.makeText(getContext(), ipConfigure.toString(), Toast.LENGTH_SHORT).show();
                    JSONObject obj = new JSONObject();
                    try {
                        obj.put("qr", qrinfo.personalId);
                        obj.put("",qrinfo.dong);
                        obj.put("",qrinfo.ho);
                    } catch (JSONException e) {
                        throw new RuntimeException(e);
                    }
                    apiHelper.getInformationFromServer("qr",obj );
                }
            }, 1000);
        }
    }


    public void onCallback(JSONObject result) {
        //ring result = object.toString();
        if(result == null) return;
        if( binding == null) return;

        String api = result.optString("api");

        switch (api) {
            case "weather":
                if( (Boolean)SettingsHelper.get(SettingsHelper.ADMIN__MAIN_SCREEN_WEATHER, true) ) {
             } else {

                }
                break;
            case "qr":
                String isValid = result.optString("isValid");
                String isError = result.optString("result");
                String dong = result.optString("dong");
                String ho = result.optString("ho");
                String personalId = result.optString("personalId");
                if( isError.equals("false")) {
                    onVerifyPasswordCalled(dong, ho, personalId, "qr1");
                } else {
                    if (isValid.equals("O")) {
                        onVerifyPasswordCalled(dong, ho, personalId, "qr2");
                    } else if (isValid.equals("X")) {
                        AlertDialog("인증에 실패하였습니다.");
                    } else if (isValid.equals("END")) {
                        AlertDialog("인증기간이 종료되었습니다.");
                    }
                }
                break;
        }

    }

    private void AlertDialog(String message) {
        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle("알림")
                .setMessage(message)
                .setPositiveButton("확인", null)
                .create();

// 뒤로가기 버튼으로 닫기 허용
        dialog.setCancelable(true);
// 다이얼로그 외부 터치 시 닫힘
        dialog.setCanceledOnTouchOutside(true);

        dialog.show();

        new android.os.Handler().postDelayed(new Runnable() {
            @Override
            public void run() {
                if (dialog.isShowing()) {
                    dialog.dismiss();
                }
            }
        }, 2000); // 2000ms = 2초
    }

    @Override
    public boolean handleMessage(@NonNull Message message) {
        switch(message.what){

            case MSG_UPDATE_TIME:
                updateTime();
                if ((Boolean) SettingsHelper.get(SettingsHelper.ADMIN__EMERGENCY_ALERTED_SHOW, false)) {
                    Intent intent = new Intent(LauncherApp.getInstance(), EmergencyAlertActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                    LauncherApp.getInstance().startActivity(intent);
                }
                infinityRunnableCount++;
                //Log.d(TAG, "handleMessage-infinityRunnableCount" + infinityRunnableCount);
                if(infinityRunnableCount >= Long.MAX_VALUE) {
                    infinityRunnableCount = 0;
                }
                if(infinityRunnableCount % 3600 == 0) {
                    requestWeather();
                }
                if(infinityRunnableCount % 10 == 0) {
                    if(  System.currentTimeMillis() - lastInputTextTime >  15000 ) {
                        //Log.d(TAG, "handleMessage-clearInputTextView");
                        clearInputTextView();
                    }
                }
                handler.sendEmptyMessageDelayed(MSG_UPDATE_TIME, TIME_TICK);
                break;
            case 100002:
                binding.getRoot().playSoundEffect(SoundEffectConstants.CLICK);
                break;
            case QR_VERTIFIED:
                AuthQRTokenUtil.AuthInfo info = (AuthQRTokenUtil.AuthInfo)message.obj;
                Log.d("QR_VERTIFIED", info.toString());
                requestQrAuthen(info);
                break;
            case DOOR_OPEN:
                handler.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        showDoorOpenDialog();
                    }
                }, 1000); // 10000 밀리초 = 10초
                break;
            case CARD_VERTIFIED:
                onVerifyPasswordCalled2((String)message.obj, "card");
                break;
            case BLE_VERTIFIED:
                onVerifyPasswordCalled2((String)message.obj, "ble");
                break;
            case BLE_AUTODOOR:
                onVerifyPasswordCalled2((String)message.obj, "autodoor");
                break;
            case PATROL_VERTIFIED:
                onVerifyPasswordCalled2((String)message.obj, "patrol");
                break;
        }
        return false;
    }

    private void onCallOfficeClicked(View view) {
        if(!acquireClick()) return;
        setButtonsEnabled(false);
        SoundHelper.voicePlayer(requireActivity().getApplicationContext(), SoundHelper.VOICE_CALLING_GUARD, false);

        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                CallSessionDialog dialog = CallSessionDialog.officeCall(requireContext(), "100", "1");
                dialog.show(getParentFragmentManager(), "office_call");
                dialog.setOnDialogShownListener(() -> {
                    Log.d("Main", "다이얼로그 완전히 표시됨 → 버튼 재활성화");
                    setButtonsEnabled(true);
                    releaseClick();
                });

                if(getActivity() instanceof Lobby2Activity) {
                    ((Lobby2Activity)getActivity()).refreshScreenOffTimer_for_fragment();
                }
            }
        }, 1500);

    }

    private void onCallSecurityClicked(View view) {
        if(!acquireClick()) return;
        setButtonsEnabled(false);
        SoundHelper.voicePlayer(requireActivity().getApplicationContext(), SoundHelper.VOICE_CALLING_GUARD, false);

        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                if( (int)SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_TYPE, SettingsHelper.USAGE_RESIDENTIAL) == SettingsHelper.USAGE_PARKING  &&
                        SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_PATROLSTATE,"X").equals("O") &&
                        SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_PATROLSTATE_MODE,"01").equals("01")) {

                    CallPatrolDialog dialog = new CallPatrolDialog(requireContext(), "", "");
                    dialog.setOnDialogShownListener(() -> {
                        Log.d("Main", "다이얼로그 완전히 표시됨 → 버튼 재활성화");
                        setButtonsEnabled(true);
                        releaseClick();
                    });
                    dialog.show(getParentFragmentManager(), "call_patrol");

                    if(getActivity() instanceof Lobby2Activity) {
                        ((Lobby2Activity)getActivity()).refreshScreenOffTimer_for_fragment();
                    }
                    clearInputTextView();

                } else {

                    CallSessionDialog dialog = CallSessionDialog.securityCall(requireContext(), "101", "100");

                    dialog.setOnDialogShownListener(() -> {
                        Log.d("Main", "다이얼로그 완전히 표시됨 → 버튼 재활성화");
                        setButtonsEnabled(true);
                        releaseClick();
                    });

                    dialog.show(getParentFragmentManager(), "security_call");
                    if(getActivity() instanceof Lobby2Activity) {
                        ((Lobby2Activity)getActivity()).refreshScreenOffTimer_for_fragment();
                    }
                }
            }
        },1500);

    }

    private void onCallResidentClicked(View view) {
        if(!StringHelper.isEmpty(dialNumber)) {
            if("191919".equals(dialNumber)) {

                Long now = TimeHelper.current().getTime();

                // 샘플 1: 관리자가 101동 1001호 호출
                EntranceLogHelper.insertItem(
                        now,
                        "card", // authentication_type
                        "1001&1001",
                        "01012345678", // dialNumber2
                        "" // 비고/메모
                );

                // 샘플 2: 세대 입주민이 호출
                EntranceLogHelper.insertItem(
                        now,
                        "ble", // authentication_type
                        "1001&1205",
                        "01087654321",
                        ""
                );

                // 샘플 3: 경비실에서 호출
                EntranceLogHelper.insertItem(
                        now,
                        "password",
                        "1001&1", // 가상으로 관리동
                        "07012341234",
                        ""
                );
                // 샘플 1: 관리자가 101동 1001호 호출
                EntranceLogHelper.insertItem(
                        now,
                        "card", // authentication_type
                        "1001&1001", // building_number & 호
                        "01012345678", // dialNumber2
                        "" // 비고/메모
                );

                // 샘플 2: 세대 입주민이 호출
                EntranceLogHelper.insertItem(
                        now,
                        "ble", // authentication_type
                        "1001&1205",
                        "01087654321",
                        ""
                );

                // 샘플 3: 경비실에서 호출
                EntranceLogHelper.insertItem(
                        now,
                        "password",
                        "1001&1", // 가상으로 관리동
                        "07012341234",
                        ""
                );
                // 샘플 1: 관리자가 101동 1001호 호출
                EntranceLogHelper.insertItem(
                        now,
                        "card", // authentication_type
                        "1001&1001", // building_number & 호
                        "01012345678", // dialNumber2
                        "" // 비고/메모
                );

                // 샘플 2: 세대 입주민이 호출
                EntranceLogHelper.insertItem(
                        now,
                        "ble", // authentication_type
                        "1001&1205",
                        "01087654321",
                        ""
                );

                // 샘플 3: 경비실에서 호출
                EntranceLogHelper.insertItem(
                        now,
                        "password",
                        "1001&1", // 가상으로 관리동
                        "07012341234",
                        ""
                );
                // 샘플 1: 관리자가 101동 1001호 호출
                EntranceLogHelper.insertItem(
                        now,
                        "card", // authentication_type
                        "1001&1001", // building_number & 호
                        "01012345678", // dialNumber2
                        "" // 비고/메모
                );

                // 샘플 2: 세대 입주민이 호출
                EntranceLogHelper.insertItem(
                        now,
                        "ble", // authentication_type
                        "1001&1205",
                        "01087654321",
                        ""
                );

                // 샘플 3: 경비실에서 호출
                EntranceLogHelper.insertItem(
                        now,
                        "password",
                        "1001&1", // 가상으로 관리동
                        "07012341234",
                        ""
                );
                // 샘플 1: 관리자가 101동 1001호 호출
                EntranceLogHelper.insertItem(
                        now,
                        "card", // authentication_type
                        "1001&1001", // building_number & 호
                        "01012345678", // dialNumber2
                        "" // 비고/메모
                );

                // 샘플 2: 세대 입주민이 호출
                EntranceLogHelper.insertItem(
                        now,
                        "ble", // authentication_type
                        "1001&1205",
                        "01087654321",
                        ""
                );

                // 샘플 3: 경비실에서 호출
                EntranceLogHelper.insertItem(
                        now,
                        "password",
                        "1001&1", // 가상으로 관리동
                        "07012341234",
                        ""
                );
                // 샘플 1: 관리자가 101동 1001호 호출
                EntranceLogHelper.insertItem(
                        now,
                        "card", // authentication_type
                        "1001&1001", // building_number & 호
                        "01012345678", // dialNumber2
                        "" // 비고/메모
                );

                // 샘플 2: 세대 입주민이 호출
                EntranceLogHelper.insertItem(
                        now,
                        "ble", // authentication_type
                        "1001&1205",
                        "01087654321",
                        ""
                );

                // 샘플 3: 경비실에서 호출
                EntranceLogHelper.insertItem(
                        now,
                        "password",
                        "1001&1", // 가상으로 관리동
                        "07012341234",
                        ""
                );
                // 샘플 1: 관리자가 101동 1001호 호출
                EntranceLogHelper.insertItem(
                        now,
                        "card", // authentication_type
                        "1001&1001", // building_number & 호
                        "01012345678", // dialNumber2
                        "" // 비고/메모
                );

                // 샘플 2: 세대 입주민이 호출
                EntranceLogHelper.insertItem(
                        now,
                        "ble", // authentication_type
                        "1001&1205",
                        "01087654321",
                        ""
                );

                // 샘플 3: 경비실에서 호출
                EntranceLogHelper.insertItem(
                        now,
                        "password",
                        "1001&1", // 가상으로 관리동
                        "07012341234",
                        ""
                );


            } else if(SettingsHelper.ADMIN_PASSWORD.equals(dialNumber) ||
                    SettingsHelper.get(SettingsHelper.ADMIN__MANAGER_PASSWORD,"").equals(dialNumber)) {
                if(getActivity() instanceof Lobby2Activity) {
                    clearInputTextView();
                    ((Lobby2Activity)getActivity()).refreshScreenOffTimer_for_fragment();
                    ((Lobby2Activity)getActivity()).showSettingsMenuFragment();
                    return;
                }
            }
            else if(SettingsHelper.ANDROID_SETTINGS_PWD.equals(dialNumber)) {
                clearInputTextView();
                if(getActivity() instanceof Lobby2Activity) {
                    ((Lobby2Activity) getActivity()).refreshScreenOffTimer_for_fragment();
                }
                startActivity(new Intent(Settings.ACTION_SETTINGS));
                return;
            }
        }

        if(!acquireClick()) return;
        setButtonsEnabled(false);
        //호 입력 dialog
        CallUnitDialog dialog = new CallUnitDialog(requireContext(), "", "");
        dialog.setOnDialogShownListener(() -> {
            Log.d("Main", "다이얼로그 완전히 표시됨 → 버튼 재활성화");
            setButtonsEnabled(true);
            releaseClick();
        });
        dialog.show(getParentFragmentManager(), "call_unit");

        if(getActivity() instanceof Lobby2Activity) {
            ((Lobby2Activity)getActivity()).refreshScreenOffTimer_for_fragment();
        }
        clearInputTextView();
        /*
        try {
            String building = dialNumber.substring(0, dialNumber.indexOf("*"));
            String unit = dialNumber.substring(dialNumber.indexOf("*") + 1);
            CallSessionDialog.residentCall(requireContext(), building, unit)
                    .show(getParentFragmentManager(), "resident_calls");
        } catch(StringIndexOutOfBoundsException e) {
            e.printStackTrace();
        }

         */
    }
    private void onCertifyQRClicked(View view) {
        if(!acquireClick()) return;
        setButtonsEnabled(false);
        CertifyCommonDialog dialog = CertifyCommonDialog.certifyQr(requireContext(), "101", "100");
        dialog.show(getParentFragmentManager(), "security_call");
        dialog.setOnDialogShownListener(() -> {
            setButtonsEnabled(true);
            releaseClick();
        });

        if (getActivity() instanceof Lobby2Activity) {
            ((Lobby2Activity) getActivity()).refreshScreenOffTimer_for_fragment();
        }
    }
    private void onVerifyPasswordCalled2(String dialNumber2, String authentication_type) {
        //비밀번호 비교, 문열림
        onVerifyPasswordCalled("0", "0", dialNumber2, authentication_type);
    }
    private void onVerifyPasswordCalled(String building, String unit, String dialNumber2, String authentication_type ) {
        //비밀번호 비교, 문열림
        try {
            Log.d(TAG, dialNumber2);
            String ndong = "NO";
            String nho = "NO";
            String res = "ok"; //fail

            if(Objects.equals(authentication_type, "qr1")) {

                if (QrNumberDBHelper.hasPwNumberCount(building, unit, dialNumber2) == 0) {
                    QrNumberDBHelper.insertItem(TimeHelper.current().getTime(), building, unit, dialNumber2, "");
                    ndong = building;
                    nho = unit;
                } else {
                    ndong = "NO";
                    nho = "NO";
                    res = "fail";
                    AlertDialog("인증에 실패하였습니다");
                }
            } else if (Objects.equals(authentication_type, "qr2")) {
                ndong = building;
                nho = unit;

            } else if( Objects.equals(authentication_type,"password")){
                boolean checkPW = false;

                if( dialNumber2.length() == 7 || dialNumber2.length() == 5 ) {

                    String dailNumber = dialNumber2.substring(0,dialNumber2.length()-1);
                    Log.d(TAG, " onVerifyPasswordCalled dailNumber : " + dailNumber);
                    Log.d(TAG, " onVerifyPasswordCalled managerPwd : " + SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_PASSWORD, "0000"));

                    if( dailNumber.equals(SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_PASSWORD, "0000"))) {
                        ndong = "100";
                        nho = "100";
                        checkPW = true;
                    } else {
                        String dongho = PasswordDBHelper.hasPwNumber(dailNumber);
                        Log.d(TAG, " onVerifyPasswordCalled dongho : " + dongho);

                        ndong = dongho.split("&")[0];
                        nho = dongho.split("&")[1];

                        checkPW = !ndong.equals("NO") || !nho.equals("NO");

                    }
                }

                if(!checkPW) {
                    SoundHelper.voicePlayer(requireContext(), SoundHelper.VOICE_PASSWORD_CHECK, false);




                    clearInputTextView();
                    return;
                }

            } else if(Objects.equals(authentication_type, "card")) {

                Log.d(TAG, " onVerify Card number : " + (dialNumber2.substring(0,8)));
                dialNumber2 = dialNumber2.substring(0,8);
                String dongho = RFCardDBHelper.hasCardNumber2(dialNumber2);
                ndong = dongho.split("&")[0];
                nho = dongho.split("&")[1];

            } else if(Objects.equals(authentication_type, "ble") ||
                Objects.equals(authentication_type, "autodoor")) {
                ndong = "999";
                nho = "999";

            } else if (Objects.equals(authentication_type, "patrol")) {
                ndong = building;
                nho = unit;
            }

            Log.d(TAG, " onVerifyPasswordCalled nho : " + nho);
            if(!nho.equals("NO") && !ndong.equals("NO")) {

                showDoorOpenDialog();
                clearInputTextView();
                //elevatorCall();
                if( EntranceLogHelper.insertItem(TimeHelper.current().getTime(), authentication_type,
                        ndong+"&"+nho,dialNumber2, "") > -1 ) {

                    Log.d(TAG, "saved entrance history");
                } else {
                    Log.d(TAG, "failed to save entrance history");
                };


            } else {
                clearInputTextView();
                Log.d(TAG, "wrong password");
            }

            RestFulApiRequestHelper.getInstance(getContext()).sendEntranceHistory(ndong,
                    nho, dialNumber2, authentication_type, res);

        } catch(StringIndexOutOfBoundsException e) {
            Log.e(TAG, "onVerifyPasswordCalled error", e);
        } catch (JSONException e) {
            throw new RuntimeException(e);
        }

    }
    private DoorOpenDialog doorOpenDialog;
    public synchronized void showDoorOpenDialog() {
        if(doorOpenDialog == null) {
            doorOpenDialog = DoorOpenDialog.make(requireContext());
            doorOpenDialog.setOnDismissListener((dialog, result) -> doorOpenDialog = null);
            doorOpenDialog.show();
            SensorService.setDoorOpen(false);
            SensorService.getInstance().openAutoDoor(true, false);
        }
    }
    private void elevatorCall() {
        SocketClientHelper.getInstance().sendElevatorDoorOpen(1, new SocketClientHelper.ConnectionCallback() {
            @Override
            public void onConnectionSuccess() {
                // 연결 성공 및 메시지 전송 완료
                Logger.d(TAG, "elevatorCall success");
            }

            @Override
            public void onConnectionFailed(String reason) {
                // 연결 실패 처리
                Logger.d(TAG, "elevatorCall failed: " + reason);
            }
        });
    }
    private void clearInputTextView() {
        dialNumber = "";

    }

    private void onDialPadClicked(View view, String tag) {
        switch(tag) {
            case "0":
            case "1":
            case "2":
            case "3":
            case "4":
            case "5":
            case "6":
            case "7":
            case "8":
            case "9":
                dialNumber += tag;
                break;
            case "asterisk":
                dialNumber += "*";
                onVerifyPasswordCalled2(dialNumber, "password");
                break;
            case "backspace":
                if(!dialNumber.isEmpty()) {
                    dialNumber = dialNumber.substring(0, dialNumber.length()-1);
                }
                break;
        }

        lastInputTextTime = System.currentTimeMillis();
    }
    /**
     * 버튼 일괄 활성/비활성
     */
    private void setButtonsEnabled(boolean enabled) {

        binding.callOffice.setEnabled(enabled);

        // DialPad는 계속 활성 상태 유지 가능 (원하면 같이 제어 가능)
        // binding.dialPad.setEnabled(enabled);
    }
}