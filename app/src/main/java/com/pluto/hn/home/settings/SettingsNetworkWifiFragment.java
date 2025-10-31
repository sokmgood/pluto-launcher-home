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

package com.pluto.hn.home.settings;

import static android.app.Activity.RESULT_CANCELED;
import static android.app.Activity.RESULT_OK;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.graphics.Color;
import android.net.ConnectivityManager;
import android.net.DhcpInfo;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.net.Uri;
import android.net.wifi.ScanResult;
import android.net.wifi.WifiConfiguration;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.net.wifi.WifiNetworkSpecifier;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputFilter;
import android.text.TextUtils;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.widget.AppCompatEditText;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.Fragment;

import com.pluto.hn.home.R;
import com.pluto.hn.home.commonlib.helper.EthernetHelper;
import com.pluto.hn.home.commonlib.helper.RestFulApiRequestHelper;
import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.commonlib.helper.StorageHelper;
import com.pluto.hn.home.commonlib.helper.UsbStorageHelper;
import com.pluto.hn.home.commonlib.utils.SystemInfo;
import com.pluto.hn.home.databinding.FragmentSettingsNetworkWifiBinding;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link SettingsNetworkWifiFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class SettingsNetworkWifiFragment extends SettingsChildFragment {

    private static final String TAG = "NetworkSetting";
    private FragmentSettingsNetworkWifiBinding binding;
    private boolean settingsChanged;
    private boolean isAdvancedSettingsVisible = false;
    private final InputFilter[] textFilter = new InputFilter[1];

    private Context context;
    private WifiManager wifiManager;
    private ConnectivityManager connectivityManager;
    private String currentConnectedSSID = "";
    private static final int REQUEST_WIFI_SCAN = 100;
    private ConnectivityManager.NetworkCallback networkCallback;

    public SettingsNetworkWifiFragment(SettingsBaseFragment baseFragment) {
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
    public static SettingsNetworkWifiFragment newInstance(SettingsBaseFragment baseFragment, Bundle bundle) {
        SettingsNetworkWifiFragment fragment = new SettingsNetworkWifiFragment(baseFragment);
        fragment.setArguments(bundle);
        return fragment;
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        this.context = context;
        wifiManager = (WifiManager) context.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
        connectivityManager = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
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
        binding = FragmentSettingsNetworkWifiBinding.inflate(inflater, container, false);
        textFilter[0] = (source, start, end, dest, dstart, dend) -> {
            // Log.d(TAG, source + ", " + dest);
            settingsChanged = true;
            return source;
        };

        binding.editPassword.setFilters(textFilter);
        binding.editSecurity.setFilters(textFilter);
        binding.editIpAddress.setFilters(textFilter);
        binding.editProxy.setFilters(textFilter);
        binding.editMacType.setFilters(textFilter);
        binding.editMacAddress.setFilters(textFilter);

        binding.btnSave.setOnClickListener(v -> {
            saveSettings();
            settingsChanged = false;
        });
        setupMoreButton();
        //setupSpinner();
        setupConnectButton();
        setupPasswordVisibility();
        startWifiScan();

        String curretnConnected = getConnectedWifiSSID(requireContext());
        if( !curretnConnected.equals("not connected")) {
            updateWifiInfo(curretnConnected);
            currentConnectedSSID = curretnConnected;
            updateConnectedStatus(curretnConnected, true);
        }
        return binding.getRoot();
    }

    @Override
    public void onResume() {
        super.onResume();
        IntentFilter filter = new IntentFilter(WifiManager.NETWORK_STATE_CHANGED_ACTION);
        requireContext().registerReceiver(wifiStateReceiver, filter);
    }

    @Override
    public void onPause() {
        super.onPause();
        try {
            requireContext().unregisterReceiver(wifiStateReceiver);
        } catch (IllegalArgumentException e) {
            // Receiver not registered
        }
    }

    @Override
    public void onStart() {
        super.onStart();

        // rewrite the flag that's been changed by text filters
        settingsChanged = false;

    }

    @Override
    public void onBackClick(SettingsBaseFragment parent) {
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
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (networkCallback != null) {
            try {
                connectivityManager.unregisterNetworkCallback(networkCallback);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        binding = null;
    }

    // WiFi 상태 변경 모니터링을 위한 BroadcastReceiver 추가
    private final BroadcastReceiver wifiStateReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            Log.d(TAG, "Received WiFi broadcast: " + action);

            if (WifiManager.SCAN_RESULTS_AVAILABLE_ACTION.equals(action)) {
                boolean success = intent.getBooleanExtra(WifiManager.EXTRA_RESULTS_UPDATED, false);
                Log.d(TAG, "Scan results available. Success: " + success);

                if (ActivityCompat.checkSelfPermission(context,
                        Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                    List<ScanResult> results = wifiManager.getScanResults();
                    Log.d(TAG, "Scan results count: " + (results != null ? results.size() : "null"));

                    if (results != null && !results.isEmpty()) {
                        updateWifiList(results);
                    } else {
                        Log.d(TAG, "No WiFi networks found");
                    }
                } else {
                    Log.d(TAG, "Location permission not granted");
                }
            }
        }
    };

    // 설정된 네트워크 정보 가져오기
    @SuppressLint("MissingPermission")
    private WifiConfiguration getConfiguredNetwork(String ssid) {
        if (wifiManager == null) return null;

        List<WifiConfiguration> configuredNetworks = wifiManager.getConfiguredNetworks();
        if (configuredNetworks != null) {
            for (WifiConfiguration config : configuredNetworks) {
                if (config.SSID.equals("\"" + ssid + "\"")) {
                    return config;
                }
            }
        }
        return null;
    }

    private void setupSpinner() {
        // 초기 빈 어댑터 생성
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_spinner_item,
                new ArrayList<>()
        ) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View view = super.getView(position, convertView, parent);
                TextView text = view.findViewById(android.R.id.text1);
                text.setTextSize(34);
                text.setTextColor(Color.BLACK);
                return view;
            }

            @Override
            public View getDropDownView(int position, View convertView, ViewGroup parent) {
                View view = super.getDropDownView(position, convertView, parent);
                TextView text = view.findViewById(android.R.id.text1);
                text.setTextSize(34);
                text.setTextColor(Color.BLACK);
                text.setPadding(20, 20, 20, 20);
                return view;
            }
        };

        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.txtSsid.setAdapter(adapter);

        // 아이템 선택 리스너 설정
        binding.txtSsid.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String selectedSsid = (String) parent.getItemAtPosition(position);
                Log.d(TAG, "Selected SSID: " + selectedSsid);
                // 필요한 경우 추가 작업 수행
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // 아무것도 선택되지 않았을 때의 처리
            }
        });

        // WiFi 스캔 시작
        startWifiScan();
    }

    private void startWifiScan() {

        if (getActivity() == null) return;
        Log.d(TAG, "startWifiScan getActivity()");
        if (ActivityCompat.checkSelfPermission(getActivity(),
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    REQUEST_WIFI_SCAN);
            return;
        }
        Log.d(TAG, "startWifiScan checkSelfPermission()");

        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION);
        requireContext().registerReceiver(wifiStateReceiver, intentFilter);

        boolean success = wifiManager.startScan();
        if (!success) {
            Log.d(TAG, "startWifiScan scanFailure()");
            scanFailure();
        }
    }

    private void scanFailure() {
        // 스캔 실패 처리
        Toast.makeText(context, "WiFi 스캔 실패", Toast.LENGTH_SHORT).show();
    }

    private void hideKeyboardOnFocus(View view) {
        if (view instanceof ViewGroup) {
            int childCnt = ((ViewGroup) view).getChildCount();
            for (int i = 0; i < childCnt; i++) {
                View childView = ((ViewGroup) view).getChildAt(i);
                if (childView instanceof ViewGroup) {
                    hideKeyboardOnFocus(childView);
                } else if (!(childView instanceof AppCompatEditText)) {
                    registerTouchListener(view);
                }
            }
        } else {
            registerTouchListener(view);
        }
    }

    private void setupMoreButton() {
        binding.btnShowMore.setOnClickListener(v -> {
            isAdvancedSettingsVisible = !isAdvancedSettingsVisible;

            // 애니메이션으로 회전
            float rotation = isAdvancedSettingsVisible ? 180f : 0f;
            binding.btnShowMore.animate()
                    .rotation(rotation)
                    .setDuration(300)
                    .start();

            // 고급 설정 표시/숨김
            binding.layoutAdvancedSettings.setVisibility(
                    isAdvancedSettingsVisible ? View.VISIBLE : View.GONE);
        });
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

    }

    public boolean isSettingsChanged() {
        return settingsChanged;
    }

    private void applyNetwork(String ipAddress, String subnet, String gateway, String macAddress) {
        try {
            if (!SystemInfo.isEmulator()) {
                EthernetHelper.setStaticIpConfiguration(ipAddress, subnet, gateway,
                        SettingsHelper.IP_DNS1, SettingsHelper.IP_DNS2);
            }
            SettingsHelper.set(SettingsHelper.ADMIN__IS_STATIC_ADDRESS, true);
            SettingsHelper.set(SettingsHelper.ADMIN__NETWORK_IPADDRESS, ipAddress);
            SettingsHelper.set(SettingsHelper.ADMIN__NETWORK_MACADDRESS, macAddress);
            SettingsHelper.set(SettingsHelper.ADMIN__NETWORK_GATEWAY, gateway);
            SettingsHelper.set(SettingsHelper.ADMIN__NETWORK_NETMASK, subnet);
        } catch (IllegalArgumentException e) {
            Log.e(TAG, e.getMessage(), e);

        }
    }


    public void onCallback(JSONObject result) {
        //String result = object.toString();

        try {
            if (result.getString("result").equals("true")) {
                UserNotifyDialog.newInstance("네트워크 설정이 정상적으로\n" +
                        " 저장 되었습니다.").show(getParentFragmentManager(), "settings_done");
            } else {
                UserNotifyDialog.newInstance("네트워크 설정이 서버로 정상적으로\n" +
                        " 전송되지 않았습니다..").show(getParentFragmentManager(), "settings_fail");
            }
        } catch (JSONException e) {
            throw new RuntimeException(e);
        }
    }

    private void configFromGayoProcedure() {

        if ((Boolean) SettingsHelper.get(SettingsHelper.ADMIN__ENABLE_NETWORK, false)) {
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
                if (result.getResultCode() == RESULT_OK) {
                    //ToDo
                    Uri uri = null;
                    if (result.getData() != null) {
                        uri = result.getData().getData();
                        readConfig(uri);
                    }
                }
                if (result.getResultCode() == RESULT_CANCELED) {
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


    private void setupConnectButton() {
        binding.btnSave.setOnClickListener(v -> {
            String selectedSSID = binding.txtSsid.getSelectedItem().toString();
            String password = binding.editPassword.getText().toString();
            connectToWifi(selectedSSID, password);
        });
    }

    private void connectToWifi(String ssid, String password) {
        WifiNetworkSpecifier.Builder builder = null;
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            builder = new WifiNetworkSpecifier.Builder()
                    .setSsid(ssid)
                    .setWpa2Passphrase(password);
        }

        NetworkRequest request = null;
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            request = new NetworkRequest.Builder()
                    .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                    .setNetworkSpecifier(builder.build())
                    .build();
        }

        if (networkCallback != null) {
            connectivityManager.unregisterNetworkCallback(networkCallback);
        }

        networkCallback = new ConnectivityManager.NetworkCallback() {
            @Override
            public void onAvailable(@NonNull Network network) {
                super.onAvailable(network);
                // WiFi 연결 성공
                connectivityManager.bindProcessToNetwork(network);
                getActivity().runOnUiThread(() -> {
                    updateConnectedStatus(ssid, true);
                    Toast.makeText(context, "WiFi 연결 성공", Toast.LENGTH_SHORT).show();
                });
            }

            @Override
            public void onLost(@NonNull Network network) {
                super.onLost(network);
                getActivity().runOnUiThread(() -> {
                    updateConnectedStatus("", false);
                    Toast.makeText(context, "WiFi 연결 해제", Toast.LENGTH_SHORT).show();
                });
            }

            @Override
            public void onUnavailable() {
                super.onUnavailable();
                getActivity().runOnUiThread(() -> {
                    updateConnectedStatus("", false);
                    Toast.makeText(context, "WiFi 연결 실패", Toast.LENGTH_SHORT).show();
                });
            }
        };

        connectivityManager.requestNetwork(request, networkCallback);
    }

    private void updateConnectedStatus(String ssid, boolean isConnected) {
        currentConnectedSSID = isConnected ? ssid : "";
        String statusText = "현재 네트워크" + (isConnected ? " - " + ssid + " 연결됨" : "");
        binding.networkStatusText.setText(statusText);
        updateWifiInfo(ssid);
    }

    private void updateWifiList(List<ScanResult> results) {
        // 중복 제거를 위한 Set 사용
        Set<String> uniqueSSIDs = new HashSet<>();
        List<String> wifiList = new ArrayList<>();

        wifiList.add("무선 AP를 선택하세요");

        for (ScanResult result : results) {
            // 빈 SSID 제거 및 중복 제거
            if (!TextUtils.isEmpty(result.SSID) && uniqueSSIDs.add(result.SSID)) {
                Log.d(TAG, "Adding SSID: " + result.SSID);
                wifiList.add(result.SSID);
            }
        }

        wifiList.add("WIFI 재검색");

        Log.d(TAG, "Total unique WiFi networks: " + wifiList.size());

        // UI 스레드에서 어댑터 업데이트
        requireActivity().runOnUiThread(() -> {
            ArrayAdapter<String> adapter = (ArrayAdapter<String>) binding.txtSsid.getAdapter();

            if (adapter != null) {
                adapter.clear();
                adapter.addAll(wifiList);
                adapter.notifyDataSetChanged();
            } else {
                // 어댑터가 없는 경우 새로 생성
                adapter = new ArrayAdapter<>(
                        requireContext(),
                        android.R.layout.simple_spinner_item,
                        wifiList
                ) {
                    @Override
                    public View getView(int position, View convertView, ViewGroup parent) {
                        View view = super.getView(position, convertView, parent);
                        TextView text = view.findViewById(android.R.id.text1);
                        text.setTextSize(34);
                        text.setTextColor(Color.BLACK);
                        return view;
                    }

                    @Override
                    public View getDropDownView(int position, View convertView, ViewGroup parent) {
                        View view = super.getDropDownView(position, convertView, parent);
                        TextView text = view.findViewById(android.R.id.text1);
                        // 드롭다운 배경색 설정
                        // 드롭다운 스타일 적용
                        text.setTextColor(Color.BLACK);
                        text.setTextSize(34);
                        view.setBackgroundColor(Color.WHITE);
                        return view;
                    }
                };

                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                binding.txtSsid.setAdapter(adapter);
                binding.txtSsid.setSelection(0);
            }

            Log.d(TAG, "Spinner adapter updated with " + wifiList.size() + " networks");
        });
    }

    private void updateWifiInfo(String ssid) {
        if (wifiManager == null) return;

        // 현재 연결된 WiFi 정보 가져오기
        WifiInfo wifiInfo = wifiManager.getConnectionInfo();
        DhcpInfo dhcpInfo = wifiManager.getDhcpInfo();

        if (wifiInfo != null) {
            // MAC 주소
            String macAddress;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                // Android 12 이상에서는 MAC 주소 가져오기 제한
                macAddress = getMacAddress(requireContext()); // 프라이버시 보호를 위한 기본값
            } else {
                macAddress = wifiInfo.getMacAddress();
            }
            binding.editMacAddress.setText(macAddress);

            // IP 주소
            int ipAddress = wifiInfo.getIpAddress();
            String ip = String.format(Locale.US, "%d.%d.%d.%d",
                    (ipAddress & 0xff),
                    (ipAddress >> 8 & 0xff),
                    (ipAddress >> 16 & 0xff),
                    (ipAddress >> 24 & 0xff));
            binding.editIpAddress.setText(ip);

            // 보안 타입 확인
            String securityType = getWifiSecurityType(ssid);
            binding.editSecurity.setText(securityType);
        }

        if (dhcpInfo != null) {
            // DHCP 서버 정보
            binding.editIpSettings.setText("DHCP");
        }

        // 프록시 설정 확인
        try {
            Resources res = context.getResources();
            int identifier = res.getIdentifier("global_http_proxy_host", "string", "android");
            if (identifier > 0) {
                String proxyHost = res.getString(identifier);
                if (!TextUtils.isEmpty(proxyHost)) {
                    binding.editProxy.setText(proxyHost);
                } else {
                    binding.editProxy.setText("설정 안 함");
                }
            }
        } catch (Exception e) {
            binding.editProxy.setText("설정 안 함");
        }

        // 랜덤 MAC 주소 사용 여부 확인
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            WifiConfiguration wifiConfig = getConfiguredNetwork(ssid);
            if (wifiConfig != null) {

                binding.editMacType.setText(checkMacRandomization(ssid));
            }
        }
    }
    public String getMacAddress(Context context) {
        try {
            String filePath = "/sys/class/net/wlan0/address";
            BufferedReader reader = new BufferedReader(new FileReader(filePath));
            String macAddress = reader.readLine();
            reader.close();
            return macAddress;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
    private void setupPasswordVisibility() {
        // 비밀번호 표시/숨기기 토글 버튼 설정
        binding.btnShowPassword.setOnClickListener(v -> {
            if (binding.editPassword.getTransformationMethod() instanceof PasswordTransformationMethod) {
                // 현재 비밀번호가 숨겨져 있다면 표시
                binding.editPassword.setTransformationMethod(HideReturnsTransformationMethod.getInstance());
                binding.btnShowPassword.setImageResource(R.drawable.ic_visibility_off);
            } else {
                // 현재 비밀번호가 표시되어 있다면 숨김
                binding.editPassword.setTransformationMethod(PasswordTransformationMethod.getInstance());
                binding.btnShowPassword.setImageResource(R.drawable.ic_visibility);
            }

            // 커서 위치 유지
            binding.editPassword.setSelection(binding.editPassword.length());
        });
    }
    private String checkMacRandomization(String ssid) {

        if (ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            // TODO: Consider calling
            //    ActivityCompat#requestPermissions
            // here to request the missing permissions, and then overriding
            //   public void onRequestPermissionsResult(int requestCode, String[] permissions,
            //                                          int[] grantResults)
            // to handle the case where the user grants the permission. See the documentation
            // for ActivityCompat#requestPermissions for more details.
            return "false";
        }
        List<WifiConfiguration> configuredNetworks =
                wifiManager.getConfiguredNetworks();

        for (WifiConfiguration config : configuredNetworks) {
            if (config.SSID.equals("\"" + ssid + "\"")) {
                try {
                    // 리플렉션을 사용한 안전한 접근
                    Field field = WifiConfiguration.class
                            .getDeclaredField("macRandomizationSetting");
                    field.setAccessible(true);

                    int value = (int) field.get(config);
                    return (value == 1) ? "랜덤 MAC" : "기기 MAC";
                } catch (Exception e) {
                    return "확인 불가";
                }
            }
        }

        return "네트워크 없음";
    }
    private String getWifiSecurityType(String ssid) {
        if (wifiManager == null) return "";

        if (ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            // TODO: Consider calling
            //    ActivityCompat#requestPermissions
            // here to request the missing permissions, and then overriding
            //   public void onRequestPermissionsResult(int requestCode, String[] permissions,
            //                                          int[] grantResults)
            // to handle the case where the user grants the permission. See the documentation
            // for ActivityCompat#requestPermissions for more details.
            return "false";
        }
        List<ScanResult> scanResults = wifiManager.getScanResults();
        for (ScanResult result : scanResults) {
            if (result.SSID.equals(ssid)) {
                if (result.capabilities.contains("WEP")) {
                    return "WEP";
                } else if (result.capabilities.contains("WPA3")) {
                    return "WPA3";
                } else if (result.capabilities.contains("WPA2")) {
                    return "WPA2";
                } else if (result.capabilities.contains("WPA")) {
                    return "WPA";
                }
            }
        }
        return "OPEN";
    }

    public String getConnectedWifiSSID(Context context) {
        try {
            WifiManager wifiManager = (WifiManager) context.getSystemService(Context.WIFI_SERVICE);

            // WiFi가 활성화되어 있는지 확인
            if (wifiManager == null || !wifiManager.isWifiEnabled()) {
                return "not connected";
            }

            // 현재 연결된 WiFi 정보 가져오기
            WifiInfo wifiInfo = wifiManager.getConnectionInfo();
            if (wifiInfo == null) {
                return "not connected";
            }

            String currentSsid = wifiInfo.getSSID();
            // SSID가 큰따옴표로 둘러싸여 있는 경우 제거
            if (currentSsid != null && currentSsid.startsWith("\"") && currentSsid.endsWith("\"")) {
                currentSsid = currentSsid.substring(1, currentSsid.length() - 1);
            }

            // 연결된 SSID가 targetSsid와 일치하는지 확인
            if (currentSsid != null ) {
                return currentSsid;
            }

            return "not connected";
        } catch (Exception e) {
            e.printStackTrace();
            return "not connected";
        }
    }
}