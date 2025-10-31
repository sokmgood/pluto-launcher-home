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

import static android.app.Activity.RESULT_CANCELED;
import static android.app.Activity.RESULT_OK;

import static androidx.core.content.ContextCompat.getSystemService;

import android.content.Context;
import android.content.Intent;
import android.net.DhcpInfo;
import android.net.Uri;
import android.net.wifi.WifiManager;
import android.os.Bundle;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.widget.AppCompatEditText;
import androidx.fragment.app.Fragment;

import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.text.InputFilter;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.Toast;

import com.pluto.hn.home.commonlib.cs.CsUtils;
import com.pluto.hn.home.commonlib.helper.ApiCallbackListener;
import com.pluto.hn.home.commonlib.helper.EthernetHelper;
import com.pluto.hn.home.commonlib.helper.RestFulApiRequestHelper;
import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.commonlib.helper.StorageHelper;
import com.pluto.hn.home.commonlib.helper.StringHelper;
import com.pluto.hn.home.commonlib.helper.UsbStorageHelper;
import com.pluto.hn.home.commonlib.utils.IpConfigure;
import com.pluto.hn.home.commonlib.utils.SystemInfo;
import com.pluto.hn.home.databinding.FragmentSettingsNetworkBinding;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.Locale;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link SettingsNetworkFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class SettingsNetworkFragment extends SettingsChildFragment {

    private static final String TAG = "NetworkSetting";
    private FragmentSettingsNetworkBinding binding;
    private boolean settingsChanged;
    private final InputFilter[] textFilter = new InputFilter[1];
    RestFulApiRequestHelper. OnApiCallResultListener callbackListener;
    RestFulApiRequestHelper.OnApiCallResponseListener callResponseListener;
    public void setListener(RestFulApiRequestHelper.OnApiCallResponseListener listener) {
        this.callResponseListener = listener;
    }

    public SettingsNetworkFragment(SettingsBaseFragment baseFragment) {
        // Required empty public constructor
        super(baseFragment);
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param bundle Parameter 1.
     * @return A new instance of fragment SettingsNetworkFragment.
     */
    // TODO: Rename and change types and number of parameters
    public static SettingsNetworkFragment newInstance(SettingsBaseFragment baseFragment, Bundle bundle) {
        SettingsNetworkFragment fragment = new SettingsNetworkFragment(baseFragment);
        fragment.setArguments(bundle);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentSettingsNetworkBinding.inflate(inflater, container, false);
        textFilter[0] = (source, start, end, dest, dstart, dend) -> {
           // Log.d(TAG, source + ", " + dest);
            settingsChanged = true;
            return source;
        };

        binding.inputAptName.setFocusable(false);
        binding.inputAptName.setCursorVisible(false);
        binding.inputAptName.setFocusable(false);
        binding.inputAptName.setLongClickable(false);

        binding.inputDong.setFilters(textFilter);
        binding.inputLine.setFilters(textFilter);
        binding.inputFloor.setFilters(textFilter);
        binding.inputIpAddress.setFilters(textFilter);
        binding.inputGateway.setFilters(textFilter);
        binding.inputSubnet.setFilters(textFilter);
        binding.inputName.setFilters(textFilter);

        binding.saveButton.setOnClickListener( v -> {
            saveSettings();
            settingsChanged = false;
        });

        binding.cfgSvrButton.setOnClickListener( v -> {
            UserQuestionDialog dialog = UserQuestionDialog.newInstance("네트워크 정보 이외의 "+
                            "설정정보를 \n Gayo 에서 다운로드 하시겠습니까?",
                    "취 소", "진행 하기");
            dialog.setOnDialogDismissListener( result -> {
                if(result.equals("okay")) {
                    configFromGayoProcedure();
                }
            });
            dialog.show(getParentFragmentManager(), "question_dialog");
        });

        binding.usbButton.setOnClickListener( v -> {
            UserQuestionDialog dialog = UserQuestionDialog.newInstance("일괄 등록을 진행할 USB를 연결 후,\n"+
                    "하단의 [ 진행 하기 ] 버튼을\n선택하여 진행해 주세요.",
                    "취 소", "진행 하기");
            dialog.setOnDialogDismissListener( result -> {
                if(result.equals("okay")) {
                    usbRegistrationProcedure();
                }
            });
            dialog.show(getParentFragmentManager(), "question_dialog");
        });
        hideKeyboardOnFocus(binding.mainLayout);
        return binding.getRoot();
    }

    @Override
    public void onStart() {
        super.onStart();
        String aptName = (String)SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_NAME,SettingsHelper.DEFAULT_APTNAME);
        String aptCode = (String)SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,SettingsHelper.DEFAULT_APTCODE);
        String building = (String) SettingsHelper.get(SettingsHelper.ADMIN__BUILDING_NUMBER, SettingsHelper.DEFAULT_APTBUILDING);
        String unit = (String)SettingsHelper.get(SettingsHelper.ADMIN__UNIT_NUMBER, SettingsHelper.DEFAULT_APTUNIT);
        String floor = (String)SettingsHelper.get(SettingsHelper.ADMIN__FLOOR_NUMBER, "1");
        String line = (String)SettingsHelper.get(SettingsHelper.ADMIN__LINE_NUMBER, "1");
        String name = (String)SettingsHelper.get(SettingsHelper.ADMIN__DEVICE_NAME, "");
        String serial = (String)SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE, SettingsHelper.DEFAULT_APTSERIAL);
        String signalServerIp = (String)SettingsHelper.get(SettingsHelper.ADMIN__SIGNAL_SERVER_IP,SettingsHelper.WSSERVER);
        String restfulServerIp= (String)SettingsHelper.get(SettingsHelper.ADMIN__RESTAPI_SERVER_IP,SettingsHelper.WEBSERVER);
        String meidaServerIp = (String)SettingsHelper.get(SettingsHelper.ICESERVER1_IPV4,SettingsHelper.ICESERVER1_IPV4);
        binding.inputAptName.setText(aptName);
        binding.inputAptCode.setText(aptCode);
        binding.inputDong.setText(building);
        binding.inputHo.setText(unit);
        binding.inputFloor.setText(floor);
        binding.inputLine.setText(line);
        binding.inputName.setText(name);
        binding.inputSerial.setText(serial);
        binding.inputSignalIp.setText(signalServerIp);
        binding.inputRestfulServerIp.setText(restfulServerIp);
        binding.inputIceserverIp.setText(meidaServerIp);

        if(SystemInfo.isEmulator()) {
            WifiManager wifiManager = (WifiManager) getContext().getSystemService(Context.WIFI_SERVICE);
            DhcpInfo d = wifiManager.getDhcpInfo();
            //binding.inputIpAddress.setText(StringHelper.intToIpAddress(d.ipAddress));
            binding.inputIpAddress.setText((String)SettingsHelper.get(SettingsHelper.ADMIN__NETWORK_IPADDRESS,StringHelper.intToIpAddress(d.ipAddress)));
            binding.inputSubnet.setText("255.255.255.0"); // subnet always 24
            binding.inputGateway.setText(StringHelper.intToIpAddress(d.gateway));
        } else {
            IpConfigure ipConfigure = EthernetHelper.getIpConfiguration(getContext());
            binding.inputIpAddress.setText(ipConfigure.ipAddress);
            binding.inputSubnet.setText(ipConfigure.netmask);
            binding.inputGateway.setText(ipConfigure.gateway);
        }

        String serverIp = (String)SettingsHelper.get(SettingsHelper.ADMIN__COMPLEX_SERVER_IP, SettingsHelper.WSSERVER_EVT);
        binding.inputServerIp.setText(serverIp);
        String macAddress = EthernetHelper.getHardwareAddress();
        binding.inputMacAddress.setText(macAddress);
        binding.inputMacAddress.setEnabled(false);
        // rewrite the flag that's been changed by text filters

        getApartName();
        settingsChanged = false;

    }
    @Override
    public void onBackClick(SettingsBaseFragment parent) {

        hideKeyboardThen(() -> {

            if (settingsChanged) {
                UserQuestionDialog.build("네트워크 설정을 중단하시겠습니까?\n" +
                                "작성된 내용은 모두 삭제 됩니다.",
                        "중단 하기", "계속 하기",
                        (result -> {
                            if (result.equals("cancel")) {
                                baseFragment.showSettingsMenuView();
                            }
                        })).show(getParentFragmentManager(), "question_dialog");
            } else {
                baseFragment.showSettingsMenuView();
            }
        });
    }

    private void getApartName() {
        if( (Boolean)SettingsHelper.get(SettingsHelper.ADMIN__ENABLE_NETWORK,true) ) {
            //callResponseListener = this::onCallbackResponse;
            RestFulApiRequestHelper apiHelper = new RestFulApiRequestHelper(getContext(), (RestFulApiRequestHelper.OnApiCallResponseListener) this::onCallbackResponse);
            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                @Override
                public void run() {
                    //IpConfigure ipConfigure = EthernetHelper.getIpConfiguration(getContext());
                    //Toast.makeText(getContext(), ipConfigure.toString(), Toast.LENGTH_SHORT).show();
                    apiHelper.getRegistrationInfoToServer("aptName");
                }
            }, 1000);
        }
    }
    private void hideKeyboardOnFocus(View view) {
        if(view instanceof ViewGroup) {
            int childCnt = ((ViewGroup)view).getChildCount();
            for(int i=0; i<childCnt; i++) {
                View childView = ((ViewGroup)view).getChildAt(i);
                if(childView instanceof ViewGroup) {
                    hideKeyboardOnFocus(childView);
                }
                else if(!(childView instanceof AppCompatEditText)) {
                    registerTouchListener(view);
                }
            }
        } else {
            registerTouchListener(view);
        }
    }

    private void registerTouchListener(View view) {
        view.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                InputMethodManager imm = (InputMethodManager) getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
                imm.hideSoftInputFromWindow(binding.getRoot().getWindowToken(), 0);
                return false;
            }
        });
    }

    private void saveSettings() {
        String aptName = String.valueOf(binding.inputAptName.getText()).strip();
        if(aptName.isEmpty()) {
            UserNotifyDialog.newInstance("아파트 이름 다시 확인해 주세요.")
                    .show(getParentFragmentManager(), "save_error");
            return;
        }
        String aptCode = String.valueOf(binding.inputAptCode.getText()).strip();
        if(aptCode.isEmpty()) {
            UserNotifyDialog.newInstance("아파트 코드 다시 확인해 주세요.")
                    .show(getParentFragmentManager(), "save_error");
            return;
        }
        String building = String.valueOf(binding.inputDong.getText()).strip();
        if(building.isEmpty()) {
            UserNotifyDialog.newInstance("동번호를 다시 확인해 주세요.")
                    .show(getParentFragmentManager(), "save_error");
            return;
        }
        String unit = String.valueOf(binding.inputHo.getText()).strip();
        if(unit.isEmpty()) {
            UserNotifyDialog.newInstance("호번호를 다시 확인해 주세요.")
                    .show(getParentFragmentManager(), "save_error");
            return;
        }
        String floor = String.valueOf(binding.inputFloor.getText()).strip();
        if(floor.isEmpty()) {
            UserNotifyDialog.newInstance("층번호를 다시 확인해 주세요.")
                    .show(getParentFragmentManager(), "save_error");
            return;
        }
        String line = String.valueOf(binding.inputLine.getText()).strip();
        if(line.isEmpty()) {
            UserNotifyDialog.newInstance("라인번호를 다시 확인해 주세요.")
                    .show(getParentFragmentManager(), "save_error");
            return;
        }
        String serial = String.valueOf(binding.inputSerial.getText()).strip();

        if(serial.isEmpty()) {
            UserNotifyDialog.newInstance("로비폰 시리얼번호를 다시 확인해 주세요.")
                    .show(getParentFragmentManager(), "save_error");
            return;
        }
        String ipAddress = String.valueOf(binding.inputIpAddress.getText()).strip();
        if(!StringHelper.validateIpAddress(ipAddress)) {
            UserNotifyDialog.newInstance("IP주소를 다시 확인해 주세요.")
                    .show(getParentFragmentManager(), "save_error");
            return;
        }
        String macAddress = String.valueOf(binding.inputMacAddress.getText()).strip();

        String subnetMask = String.valueOf(binding.inputSubnet.getText());
        if(!StringHelper.validateIpAddress(subnetMask)) {
            UserNotifyDialog.newInstance("Subnet을 다시 확인해 주세요.")
                    .show(getParentFragmentManager(), "save_error");
            return;
        }
        String gateway = String.valueOf(binding.inputGateway.getText()).strip();
        if(!StringHelper.validateIpAddress(gateway)) {
            UserNotifyDialog.newInstance("Gateway를 다시 확인해 주세요.")
                    .show(getParentFragmentManager(), "save_error");
            return;
        }
        String complexIp = String.valueOf(binding.inputServerIp.getText()).strip();
        if(complexIp.isEmpty()) {
            UserNotifyDialog.newInstance("서버 IP 주소를 다시 확인해 주세요.")
                    .show(getParentFragmentManager(), "save_error");
            return;
        }
        String signalIp = String.valueOf(binding.inputSignalIp.getText()).strip();
        if(signalIp.isEmpty()) {
            UserNotifyDialog.newInstance("signal 서버 IP 주소를 다시 확인해 주세요.")
                    .show(getParentFragmentManager(), "save_error");
            return;
        }
        String restFulIp = String.valueOf(binding.inputRestfulServerIp.getText()).strip();
        if(restFulIp.isEmpty()) {
            UserNotifyDialog.newInstance("restful IP 주소를 다시 확인해 주세요.")
                    .show(getParentFragmentManager(), "save_error");
            return;
        }

        showLoadingSpinner();;

        SettingsHelper.set(SettingsHelper.ADMIN__LOBBY_APT_NAME, aptName);
        SettingsHelper.set(SettingsHelper.ADMIN__LOBBY_APT_CODE, aptCode);
        SettingsHelper.set(SettingsHelper.ADMIN__BUILDING_NUMBER, building);
        SettingsHelper.set(SettingsHelper.ADMIN__UNIT_NUMBER, unit);
        SettingsHelper.set(SettingsHelper.ADMIN__FLOOR_NUMBER, floor);
        SettingsHelper.set(SettingsHelper.ADMIN__LINE_NUMBER, line);
        String deviceId = String.format(Locale.getDefault(), "9%02d%02d", Integer.parseInt(floor), Integer.parseInt(line));
        SettingsHelper.set(SettingsHelper.ADMIN__ID_DEVICE, deviceId);
        SettingsHelper.set(SettingsHelper.ADMIN__SERIAL_DEVICE,serial);
        SettingsHelper.set(SettingsHelper.ADMIN__DEVICE_NAME, String.valueOf(binding.inputName.getText()));
        SettingsHelper.set(SettingsHelper.ADMIN__COMPLEX_SERVER_IP, complexIp);
        SettingsHelper.set(SettingsHelper.ADMIN__SIGNAL_SERVER_IP, signalIp);
        SettingsHelper.set(SettingsHelper.ADMIN__RESTAPI_SERVER_IP, restFulIp);

        //임시
        Log.d(TAG, "saveSettings inputIceserverIp : " + binding.inputIceserverIp.getText());
        SettingsHelper.set(SettingsHelper.ICESERVER1_IPV4, binding.inputIceserverIp.getText());

        String complexPort = "28098";
        SettingsHelper.set(SettingsHelper.ADMIN__COMPLEX_SERVER_PORT, complexPort);
        applyNetwork(ipAddress, subnetMask, gateway, macAddress);

        callbackListener = this::onCallback;
        RestFulApiRequestHelper apiHelper = new RestFulApiRequestHelper(getContext(), (RestFulApiRequestHelper.OnApiCallResultListener) this::onCallback);
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                //IpConfigure ipConfigure = EthernetHelper.getIpConfiguration(getContext());
                //Toast.makeText(getContext(), ipConfigure.toString(), Toast.LENGTH_SHORT).show();
                if( (Boolean)SettingsHelper.get(SettingsHelper.ADMIN__ENABLE_NETWORK,false) ) {
                    apiHelper.sendRegistrationInfoToServer("network", callbackListener);
                } else {
                    apiHelper.sendRegistrationInfoDisk("network",callbackListener);
                }

            }
        }, 2000);


        settingsChanged = false;
    }

    public boolean isSettingsChanged() {
        return settingsChanged;
    }

    private void applyNetwork(String ipAddress, String subnet, String gateway, String macAddress) {
        try {
            if(!SystemInfo.isEmulator()) {
                EthernetHelper.setStaticIpConfiguration(ipAddress, subnet, gateway,
                        SettingsHelper.IP_DNS1, SettingsHelper.IP_DNS2);
            }
            SettingsHelper.set(SettingsHelper.ADMIN__IS_STATIC_ADDRESS, true);
            SettingsHelper.set(SettingsHelper.ADMIN__NETWORK_IPADDRESS, ipAddress);
            SettingsHelper.set(SettingsHelper.ADMIN__NETWORK_MACADDRESS, macAddress);
            SettingsHelper.set(SettingsHelper.ADMIN__NETWORK_GATEWAY, gateway);
            SettingsHelper.set(SettingsHelper.ADMIN__NETWORK_NETMASK, subnet);
        }
        catch(IllegalArgumentException e) {
            Log.e(TAG, e.getMessage(), e);

        }
    }


    public void onCallback(JSONObject result) {
        //String result = object.toString();
        String api = result.optString("api","");

        try {

            if (result.getString("result").equals("true")) {
                UserNotifyDialog.newInstance("네트워크 설정이 정상적으로\n" +
                        " 저장 되었습니다.").show(getParentFragmentManager(), "settings_done");
            } else  {
                UserNotifyDialog.newInstance("네트워크 설정이 로비에 저장되었으나, \n" +
                        " 서버에 전송되지 않았습니다. 인터넷 연결 후 다시 시도해 주세요").show(getParentFragmentManager(), "settings_fail");
            }
        } catch (JSONException e) {
            throw new RuntimeException(e);
        }

        hideLoadingSpinner();
    }

    public void onCallbackResponse(JSONObject result) {

        String aptName = result.optString("aptName","-");
        String lobbyName = result.optString("lobbyPhoneName","");

        SettingsHelper.set(SettingsHelper.ADMIN__LOBBY_APT_NAME,aptName);
        SettingsHelper.set(SettingsHelper.ADMIN__DEVICE_NAME,lobbyName);

        binding.inputAptName.setText(aptName);
        binding.inputName.setText(lobbyName);
    }

    private void configFromGayoProcedure() {

        if( (Boolean)SettingsHelper.get(SettingsHelper.ADMIN__ENABLE_NETWORK,false) ) {
            Log.d(TAG, "network save to svr ");
            RestFulApiRequestHelper apiHelper = new RestFulApiRequestHelper(getContext().getApplicationContext()
                    , (RestFulApiRequestHelper.OnApiCallResultListener) this::onCallback);
            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                @Override
                public void run() {
                    //IpConfigure ipConfigure = EthernetHelper.getIpConfiguration(getContext());
                    //Toast.makeText(getContext(), ipConfigure.toString(), Toast.LENGTH_SHORT).show();

                    apiHelper.getRegistrationInfoAllToServer();
                }
            }, 2000);
        } else {
            //Log.d(TAG, "network off ");
            UserNotifyDialog.newInstance("네트워크 저장 옵션을 확인해 주세요.")
                    .show(getParentFragmentManager(), "save_error");
        }

    }

    private void usbRegistrationProcedure() {

        UsbStorageHelper usbHelper = new UsbStorageHelper(requireContext());

        if (usbHelper.isUsbStorageMounted()) {
            Log.d(TAG, "USB Config start");
            String sourcePath = usbHelper.getUsbStoragePath() + "config";
            Log.d(TAG, "sourcePath: " + sourcePath);
            String targetPath = StorageHelper.getMediaStoragePath(StorageHelper.PATH_CONFIG);

            Log.d(TAG, "targetPath: " + targetPath);
            if (usbHelper.deleteDirectoryContents(targetPath)) {
                boolean success = usbHelper.copyFolderToUsb(sourcePath, targetPath);
                if (success) {
                    Log.d(TAG, "USB Config Files copied successfully");
                } else {
                    Log.d(TAG, "Copy failed");
                }
            } else {
                Log.d(TAG, "Failed to clear destination directory");
            }

        } else {
            Log.d(TAG, "USB storage not mounted");
        }

        RestFulApiRequestHelper.getInstance(getContext());
        StorageHelper.readAllConfigFiles();

        //TODO: USB REGISTRATION PROCEDURE
        UserNotifyDialog dialog = UserNotifyDialog.newInstance("USB 설정 업로드가\n" +
                "정상적으로 업로드 되었습니다.\n" +
                "USB를 제거해 주세요.");
        dialog.show(getParentFragmentManager(), "usb_reg_success_dialog");
    }
    ActivityResultLauncher<Intent> mStartForResult = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                //result.getResultCode()를 통하여 결과값 확인
                if(result.getResultCode() == RESULT_OK) {
                    //ToDo
                    Uri uri = null;
                    if( result.getData() != null ) {
                        uri = result.getData().getData();
                        readConfig(uri);
                    }
                }
                if(result.getResultCode() == RESULT_CANCELED){
                    //ToDo
                }
            }
    );
    private void readConfig(Uri uri) {
        StringBuilder stringBuilder = new StringBuilder();
        try {
            InputStream inputStream = getContext().getContentResolver().openInputStream(uri);
            BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
            String line;
            while ((line = reader.readLine()) != null) {
                stringBuilder.append(line);
                stringBuilder.append('\n');
            }
            //To do
        } catch (IOException e) {
            Toast.makeText(getContext(), "파일 읽기 중 오류 발생: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            e.printStackTrace();
        }
    }
}