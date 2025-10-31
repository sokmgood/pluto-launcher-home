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

import android.content.Context;
import android.content.Intent;
import android.net.DhcpInfo;
import android.net.Uri;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputFilter;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.widget.AppCompatEditText;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.pluto.hn.home.R;
import com.pluto.hn.home.commonlib.cs.CsUtils;
import com.pluto.hn.home.commonlib.helper.EthernetHelper;
import com.pluto.hn.home.commonlib.helper.RestFulApiRequestHelper;
import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.commonlib.helper.StorageHelper;
import com.pluto.hn.home.commonlib.helper.StringHelper;
import com.pluto.hn.home.commonlib.helper.UsbStorageHelper;
import com.pluto.hn.home.commonlib.utils.IpConfigure;
import com.pluto.hn.home.commonlib.utils.SystemInfo;
import com.pluto.hn.home.databinding.FragmentSettingsNetworkBinding;
import com.pluto.hn.home.databinding.FragmentSettingsPingBinding;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link SettingsPingTestFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class SettingsPingTestFragment extends SettingsChildFragment {

    private static final String TAG = "NetworkSetting";
    private FragmentSettingsPingBinding binding;
    private boolean settingsChanged;
    private final InputFilter[] textFilter = new InputFilter[1];
    RestFulApiRequestHelper. OnApiCallResultListener callbackListener;
    private PingResultAdapter adapter;
    private RecyclerView recyclerView;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private volatile boolean isRunning = false;
    private Thread pingThread;
    private Process pingProcess;
    private boolean atBottom = true;
    private String lastPingHost = null;

    public SettingsPingTestFragment(SettingsBaseFragment baseFragment) {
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
    public static SettingsPingTestFragment newInstance(SettingsBaseFragment baseFragment, Bundle bundle) {
        SettingsPingTestFragment fragment = new SettingsPingTestFragment(baseFragment);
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
        binding = FragmentSettingsPingBinding.inflate(inflater, container, false);
        textFilter[0] = (source, start, end, dest, dstart, dend) -> {
           // Log.d(TAG, source + ", " + dest);
            settingsChanged = true;
            return source;
        };
        binding.inputDong.setFilters(textFilter);
        binding.inputLine.setFilters(textFilter);
        binding.inputFloor.setFilters(textFilter);
        binding.inputIpAddress.setFilters(textFilter);
        binding.inputGateway.setFilters(textFilter);


        binding.gwPingButton.setOnClickListener( v -> {
            adapter.clear();
            startPing(binding.inputGateway.getText().toString());
        });

        binding.testPingButton.setOnClickListener( v -> {
            adapter.clear();
            startPing(binding.inputIpAddress.getText().toString());
        });

        binding.ipPingButton.setOnClickListener( v -> {

            startPing(binding.inputIpAddress.getText().toString());
        });

        recyclerView = binding.rvPingResult;
        LinearLayoutManager lm = new LinearLayoutManager(requireContext());
        lm.setStackFromEnd(false); // 초기 로딩시 하단부터 보이도록
        recyclerView.setLayoutManager(lm);


        adapter = new PingResultAdapter();
        recyclerView.setAdapter(adapter);

        recyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
                int lastCompletely = lm.findLastCompletelyVisibleItemPosition();
                atBottom = (lastCompletely >= adapter.getItemCount() - 1);
            }
        });

        adapter.registerAdapterDataObserver(new RecyclerView.AdapterDataObserver() {
            @Override public void onItemRangeInserted(int positionStart, int itemCount) {
                if (atBottom) {
                    recyclerView.smoothScrollToPosition(adapter.getItemCount() - 1); // ✅ 부드럽게 아래로
                }
            }
        });

        hideKeyboardOnFocus(binding.mainLayout);
        return binding.getRoot();
    }

    @Override
    public void onStart() {
        super.onStart();

        String building = (String) SettingsHelper.get(SettingsHelper.ADMIN__BUILDING_NUMBER, SettingsHelper.DEFAULT_APTBUILDING);
        String unit = (String)SettingsHelper.get(SettingsHelper.ADMIN__UNIT_NUMBER, SettingsHelper.DEFAULT_APTUNIT);
        String floor = (String)SettingsHelper.get(SettingsHelper.ADMIN__FLOOR_NUMBER, "1");
        String line = (String)SettingsHelper.get(SettingsHelper.ADMIN__LINE_NUMBER, "1");
        String name = (String)SettingsHelper.get(SettingsHelper.ADMIN__DEVICE_NAME, "");

        binding.inputDong.setText(building);
        binding.inputHo.setText(unit);
        binding.inputFloor.setText(floor);
        binding.inputLine.setText(line);


        if(SystemInfo.isEmulator()) {
            WifiManager wifiManager = (WifiManager) getContext().getSystemService(Context.WIFI_SERVICE);
            DhcpInfo d = wifiManager.getDhcpInfo();
            //binding.inputIpAddress.setText(StringHelper.intToIpAddress(d.ipAddress));
            binding.inputIpAddress.setText((String)SettingsHelper.get(SettingsHelper.ADMIN__NETWORK_IPADDRESS,StringHelper.intToIpAddress(d.ipAddress)));
            binding.inputGateway.setText(StringHelper.intToIpAddress(d.gateway));
        } else {
            IpConfigure ipConfigure = EthernetHelper.getIpConfiguration(getContext());
            binding.inputIpAddress.setText(ipConfigure.ipAddress);
            binding.inputGateway.setText(ipConfigure.gateway);
        }

    }

    @Override
    public void onDestroyView()  {
        super.onDestroyView();
        stopPing();
        recyclerView = null;
    }
    @Override
    public void onBackClick(SettingsBaseFragment parent) {
        if(settingsChanged) {
            UserQuestionDialog.build("네트워크 설정을 중단하시겠습니까?\n" +
                            "작성된 내용은 모두 삭제 됩니다.",
                    "중단 하기", "계속 하기",
                    (result -> {
                        if (result.equals("cancel")) {
                            baseFragment.showSettingsMenuView();
                        }
                    })).show(getParentFragmentManager(), "question_dialog");
        }
        else {
            baseFragment.showSettingsMenuView();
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


    public boolean isSettingsChanged() {
        return settingsChanged;
    }

    public void startPing(String host) {
        // 이전 호스트와 다르면 리스트 비우기
        if (lastPingHost == null || !lastPingHost.equals(host)) {
            adapter.clear();
            lastPingHost = host;
        }

        stopPing(); // 혹시 이전 실행 중이면 정리
        isRunning = true;

        pingThread = new Thread(() -> {
            BufferedReader reader = null;
            try {
                // /system/bin/ping -c 4 host
                pingProcess = new ProcessBuilder("/system/bin/ping", "-c", "4", host)
                        .redirectErrorStream(true)
                        .start();

                reader = new BufferedReader(new InputStreamReader(pingProcess.getInputStream()));
                String line;

                while (isRunning && (line = reader.readLine()) != null) {
                    final String ln = line;
                    mainHandler.post(() -> {
                        if (!isAdded() || recyclerView == null) return;
                        adapter.addLine(ln);
                        recyclerView.scrollToPosition(adapter.getItemCount() - 1);
                    });
                }

                int exit = pingProcess.waitFor();
                mainHandler.post(() -> {
                    if (!isAdded() || recyclerView == null) return;
                    adapter.addLine("Exit code: " + exit);
                    recyclerView.scrollToPosition(adapter.getItemCount() - 1);
                });

            } catch (Exception e) {
                mainHandler.post(() -> {
                    if (!isAdded() || recyclerView == null) return;
                    adapter.addLine("Error: " + e.getMessage());
                });
            } finally {
                isRunning = false;
                try { if (reader != null) reader.close(); } catch (Exception ignore) {}
                if (pingProcess != null) {
                    pingProcess.destroy();
                    pingProcess = null;
                }
            }
        }, "PingThread");

        pingThread.start();
        // 5초 후 자동 종료
        //mainHandler.postDelayed(this::stopPing, 5000);
    }

    public void stopPing() {
        isRunning = false;
        if (pingProcess != null) {
            pingProcess.destroy();
            pingProcess = null;
        }
        if (pingThread != null) {
            pingThread.interrupt();
            pingThread = null;
        }
    }

    private class PingResultAdapter extends RecyclerView.Adapter<PingResultAdapter.ViewHolder> {
        private final List<String> pingLines = new ArrayList<>();

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvLine;
            ViewHolder(View itemView) {
                super(itemView);
                tvLine = itemView.findViewById(R.id.tvLine);
            }
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_ping_line, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            holder.tvLine.setText(pingLines.get(position));
        }

        @Override
        public int getItemCount() {
            return pingLines.size();
        }

        void addLine(String line) {
            pingLines.add(line);
            notifyItemInserted(pingLines.size() - 1);
        }

        public void clear() {
            pingLines.clear();
            notifyDataSetChanged(); // 화면 갱신
        }
    }
}

