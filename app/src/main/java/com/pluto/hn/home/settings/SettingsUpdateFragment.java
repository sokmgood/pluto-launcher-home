package com.pluto.hn.home.settings;


import android.app.AlertDialog;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;


import com.pluto.hn.home.BuildConfig;
import com.pluto.hn.home.commonlib.helper.ComplexWsHelper;
import com.pluto.hn.home.commonlib.helper.RFCardDBHelper;
import com.pluto.hn.home.commonlib.helper.RestFulApiRequestHelper;
import com.pluto.hn.home.commonlib.helper.SettingsHelper;

import com.pluto.hn.home.commonlib.helper.StorageHelper;
import com.pluto.hn.home.commonlib.helper.UpdateHelper;

import com.pluto.hn.home.commonlib.helper.UsbStorageHelper;
import com.pluto.hn.home.commonlib.utils.Logger;
import com.pluto.hn.home.databinding.FragmentSettingsUpdateBinding;
import com.pluto.hn.home.db.Repository;
import com.pluto.hn.home.dialog.LoadingDialog;


import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;


/**
 * A simple {@link Fragment} subclass.
 * Use the {@link SettingsUpdateFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class SettingsUpdateFragment extends SettingsChildFragment implements ToggleButton.OnSelectionChangedListener, Handler.Callback  {
    private AlertDialog loadingDialog;
    private static final String TAG = "UpdateSetting";

    private FragmentSettingsUpdateBinding binding;

    private static final int MSG_UPDATE_TRIAL_FAILED = 1000;
    private final Handler handler = new Handler(Looper.getMainLooper(), this);

    RestFulApiRequestHelper. OnApiCallResultListener callbackListener;

    public SettingsUpdateFragment(SettingsBaseFragment baseFragment) {
        // Required empty public constructor
        super(baseFragment);
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param bundle Parameter 1.
     * @return A new instance of fragment SettingsUpdateFragment.
     */
    // TODO: Rename and change types and number of parameters
    public static SettingsUpdateFragment newInstance(SettingsBaseFragment baseFragment, Bundle bundle) {
        SettingsUpdateFragment fragment = new SettingsUpdateFragment(baseFragment);
        fragment.setArguments(bundle);
        return fragment;
    }
    private void initLoadingDialog() {
        loadingDialog = new AlertDialog.Builder(requireContext())
                .setMessage("업데이트 중입니다")
                .setCancelable(false)
                .create();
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
        // Inflate the layout for this fragment

        binding = FragmentSettingsUpdateBinding.inflate(inflater, container, false);
        binding.autoUpdate.setOnSelectionChangedListener(this);
        binding.manualUpdate.setOnSelectionChangedListener(this);
        binding.swupdateButton.setOnClickListener(this::doSoftwareUpdate);
        binding.rfupdateButton.setOnClickListener(this::doRFCardDBUpdate);
        binding.resetButton.setOnClickListener(this::askInitialization);
        binding.usbReset.setOnClickListener(this::doUsbUpdate);
        binding.labelVersion.setText("현재버전:" + BuildConfig.VERSION_NAME);

        initLoadingDialog();
        return binding.getRoot();
    }
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

    }
    @Override
    public void onResume() {
        super.onResume();
        boolean autoUpdate = (boolean) SettingsHelper.get(SettingsHelper.ADMIN__AUTO_SW_UPDATE, false);
        binding.autoUpdate.setSelected(autoUpdate);
        binding.manualUpdate.setSelected(!autoUpdate);
    }

    @Override
    public void onChanged(ToggleButton button, boolean selected) {
        if(button.getTag() == null) return;
        String tag = button.getTag().toString();
        if(tag.equals("auto_update")) {
            binding.autoUpdate.setSelected(true);
            binding.manualUpdate.setSelected(false);
            SettingsHelper.set(SettingsHelper.ADMIN__AUTO_SW_UPDATE, true);
        }
        else if(tag.equals("manual_update")) {
            binding.autoUpdate.setSelected(false);
            binding.manualUpdate.setSelected(true);
            SettingsHelper.set(SettingsHelper.ADMIN__AUTO_SW_UPDATE, false);
        }

    }

    @Override
    public void onBackClick(SettingsBaseFragment parent) {
        baseFragment.showSettingsMenuView();
    }

    private void doSoftwareUpdate(View view) {
        UserQuestionDialog.build("로비폰을 업데이트 하시겠습니까?",
                "중단 하기", "계속 하기",
                (result -> {
                    if (result.equals("okay")) {
                        JSONObject jResult = new JSONObject();
                        try {
                            jResult.putOpt("result", "true");
                        } catch (JSONException e) {
                            throw new RuntimeException(e);
                        }

                        new Thread(new Runnable() {
                            @Override
                            public void run() {
                                // 네트워크 작업
                                localUpdateProcess(jResult);
                                //UpdateHelper.actUpdateProcess();
                                handler.post(new Runnable() {
                                    @Override
                                    public void run() {
                                        // UI 업데이트
                                    }
                                });
                            }
                        }).start();



//                        callbackListener = this::onCallback;
//
//                        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
//                            RestFulApiRequestHelper apiHelper = new RestFulApiRequestHelper(getContext(), (RestFulApiRequestHelper.OnApiCallResultListener) callbackListener);
//                            @Override
//                            public void run() {
//                                if( (Boolean)SettingsHelper.get(SettingsHelper.ADMIN__ENABLE_NETWORK,false) ) {
//                                    apiHelper.sendRegistrationInfoToServer("lastversion", callbackListener);
//                                } else {
//                                    apiHelper.sendRegistrationInfoDisk("lastversion",callbackListener);
//                                }
//                            }
//                        }, 2000);
                    }
                })).show(getParentFragmentManager(), "question_dialog");
    }

    private void localUpdateProcess(JSONObject result) {
        try {
            if (result.getString("result").equals("true")) {
                int res = UpdateHelper.isVersionUpdated();

                switch (res) {
                    case 1:
                        Logger.d(TAG, "Update Required");
                        UpdateHelper.showUpdateConfirmDialog();
                        if(ComplexWsHelper.isServerConnected()) {
                            handler.removeMessages(MSG_UPDATE_TRIAL_FAILED);
                            handler.sendEmptyMessageDelayed(MSG_UPDATE_TRIAL_FAILED, 5000);
                        } else {
                            handler.sendEmptyMessage(MSG_UPDATE_TRIAL_FAILED);
                        }
                        break;
                    case 2:
                        UserNotifyDialog.newInstance("업데이트 버전 확인을\n" +
                                " 해주시기 바랍니다.").show(getParentFragmentManager(), "settings_fail");
                        break;
                    case 3:
                        UserNotifyDialog.newInstance("업데이트 패키지 정보 확인을\n" +
                                " 해주시기 바랍니다.").show(getParentFragmentManager(), "settings_fail");
                        break;
                    case 4:
                        UserNotifyDialog.newInstance("업데이트 서버 접속 정보 확인을\n" +
                                " 해주시기 바랍니다.").show(getParentFragmentManager(), "settings_fail");
                        break;
                }
            } else  {
                UserNotifyDialog.newInstance("업데이트 장애 확인을\n" +
                        " 해주시기 바랍니다.").show(getParentFragmentManager(), "settings_fail");
            }
        } catch (JSONException e) {
            throw new RuntimeException(e);
        }
    }

    private void UsbUpdateProcess(JSONObject result) {
        try {
            //Log.d(TAG, "USB storage mounted");
            if (result.getString("result").equals("true")) {
                //usb 마운트, USB 패치 파일(apk) 가 있니? 있으면
                UsbStorageHelper usbHelper = new UsbStorageHelper(requireContext());

                if (usbHelper.isUsbStorageMounted()) {
                    Log.d(TAG, "USB patch start");
                    String targetPath = "/Homenetwork/patch";
                    String patchFileName = getApkFileFromFolder(usbHelper.getUsbStoragePath(), targetPath);

                    if(patchFileName.equals("NoFile")) {
                        UserNotifyDialog.newInstance("파일의 경로를 확인\n" +
                                " 해주시기 바랍니다.").show(getParentFragmentManager(), "settings_fail");
                    } else {
                        UpdateHelper.showUsbUpdateConfirmDialog(patchFileName);
                    }

                } else {
                    UserNotifyDialog.newInstance("USB 마운트 여부를 확인\n" +
                            " 해주시기 바랍니다.").show(getParentFragmentManager(), "settings_fail");
                    Log.d(TAG, "USB storage not mounted");
                }

            } else  {
                UserNotifyDialog.newInstance("업데이트 설정 확인을\n" +
                        " 해주시기 바랍니다.").show(getParentFragmentManager(), "settings_fail");
            }
        } catch (JSONException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     *
     * @param usbPath
     *
     * @return
     */
    public String getApkFileFromFolder(String usbPath, String targetPath) {
        try {
            File folder = new File(usbPath, targetPath);
            Log.d(TAG, folder.getAbsolutePath());
            if (folder.exists() && folder.isDirectory()) {
                File[] files = folder.listFiles();

                if (files != null && files.length > 0) {
                    boolean hasPackageConf = false;
                    String apkFileName = null;

                    for (File file : files) {
                        if (file.isFile()) {
                            String fileName = file.getName().toLowerCase();
                            if (fileName.equals("package.conf")) {
                                hasPackageConf = true;
                            } else if (fileName.endsWith(".apk")) {
                                apkFileName = file.getName();
                            }
                        }
                    }

                    if (hasPackageConf && apkFileName != null) {
                        return apkFileName;
                    }
                }
            }

            return "NoFile";
        } catch (Exception e) {
            Log.e("LauncherApp", "APK 파일 확인 중 오류", e);
            return "NoFile";
        }
    }
    private void doRFCardDBUpdate(View view) {
        UserQuestionDialog.build("카드정보를 업데이트 하시겠습니까?",
                "중단 하기", "계속 하기",
                (result -> {
                    if (result.equals("okay")) {
                        JSONObject jResult = new JSONObject();
                        try {
                            jResult.putOpt("result", "true");
                        } catch (JSONException e) {
                            throw new RuntimeException(e);
                        }
                        loadingDialog.show();
                        new Thread(new Runnable() {
                            @Override
                            public void run() {
                                // 네트워크 작업
                                localCardDBupdateProcess();
                                //UpdateHelper.actUpdateProcess();
                            }
                        }).start();

                    }
                })).show(getParentFragmentManager(), "question_dialog");

    }



    private void localCardDBupdateProcess() {


        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            RestFulApiRequestHelper apiHelper = new RestFulApiRequestHelper(getContext(), (RestFulApiRequestHelper.OnApiCallResponseListener) this::onCallback);

            private void onCallback(JSONObject jsonObject) {
                try {
                    JSONArray jsonArray = jsonObject.getJSONArray("data");

                    for (int i = 0; i < jsonArray.length(); i++) {
                        JSONObject card = jsonArray.getJSONObject(i);
                        String dong = card.getString("builDong");
                        String ho = card.getString("builHo");
                        String cardNo = card.getString("cardNo");
                        RFCardDBHelper.insertItem(System.currentTimeMillis(),dong, ho, cardNo,"server");
                        Logger.d(TAG, " rfcard saved by remote " + dong +"," + ho + "," + cardNo);
                    }
                    loadingDialog.dismiss();
                } catch (JSONException e) {
                    loadingDialog.dismiss();
                    throw new RuntimeException(e);
                }


            }

            @Override
            public void run() {
                if( (Boolean)SettingsHelper.get(SettingsHelper.ADMIN__ENABLE_NETWORK,false) ) {
                    apiHelper.getRegistrationInfoToServer("cardinfo");
                }
            }
        }, 2000);

    }

    private void askInitialization(View view) {
        UserQuestionDialog.build("로비폰을 초기화 하시겠습니까? \n" +
                        "초기화를 진행하시면 \n" +
                        "로비폰의 정보가 모두 삭제 됩니다.",
                "중단 하기", "계속 하기",
                (result -> {
                    if (result.equals("okay")) {
                        doInitialization();
                    }
                })).show(getParentFragmentManager(), "question_dialog");

    }

    private void doInitialization() {
        new Thread(() -> {
            SettingsHelper.factoryReset(getContext());
            // clear database
            if(Repository.getInstance() != null) {
                Repository.getInstance().clearAll();
            }
            UserNotifyDialog dialog = UserNotifyDialog.newInstance("로비폰을 초기화 하시겠습니까?\n" +
                    "초기화를 진행하시면\n" +
                    "로비폰의 정보가 모두 삭제 됩니다.");
            dialog.show(getParentFragmentManager(), "initialize_done");
        }).start();
    }

    private void doUsbUpdate(View view)  {

        UserQuestionDialog.build("로비폰을 USB로 \n"+"업데이트 하시겠습니까?\n" ,
                "중단 하기", "계속 하기",
                (result -> {
                    if (result.equals("okay")) {
                        JSONObject result2 = new JSONObject();
                        try {
                            Log.d(TAG, "USB storage mounted0");
                            result2.putOpt("result", "true");
                        } catch (JSONException e) {
                            throw new RuntimeException(e);
                        }
                        UsbUpdateProcess(result2);
                    }
                })).show(getParentFragmentManager(), "question_dialog");





    }

    @Override
    public boolean handleMessage(@NonNull Message msg) {
        switch(msg.what) {
            case MSG_UPDATE_TRIAL_FAILED:
                UserNotifyDialog dialog = UserNotifyDialog.newInstance("업데이트를 \n" +
                        "실패하였습니다..");
                dialog.show(getParentFragmentManager(), "update_fail");
                break;
        }
        return false;
    }
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (loadingDialog != null && loadingDialog.isShowing()) {
            loadingDialog.dismiss();
        }
    }

}