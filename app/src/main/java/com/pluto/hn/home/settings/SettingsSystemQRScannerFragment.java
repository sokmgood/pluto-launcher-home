package com.pluto.hn.home.settings;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.SeekBar;

import androidx.fragment.app.Fragment;

import com.pluto.hn.home.commonlib.helper.ApiCallbackListener;
import com.pluto.hn.home.commonlib.helper.RestFulApiRequestHelper;
import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.databinding.FragmentSettingsSystemQrScannerBinding;

import org.json.JSONObject;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link SettingsSystemQRScannerFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class SettingsSystemQRScannerFragment extends SettingsChildFragment  {

    private static final String TAG = SettingsSystemQRScannerFragment.class.getSimpleName();

    private FragmentSettingsSystemQrScannerBinding binding;
    private boolean settingsChanged;
    RestFulApiRequestHelper.OnApiCallResultListener callbackListener;
    public SettingsSystemQRScannerFragment(SettingsBaseFragment baseFragment) {
        // Required empty public constructor
        super(baseFragment);
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param bundle Parameter 1.
     * @return A new instance of fragment SettingsScreenFragment.
     */
    // TODO: Rename and change types and number of parameters
    public static SettingsSystemQRScannerFragment newInstance(SettingsBaseFragment baseFragment, Bundle bundle) {
        SettingsSystemQRScannerFragment fragment = new SettingsSystemQRScannerFragment(baseFragment);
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
        // Inflate the layout for this fragment
        binding = FragmentSettingsSystemQrScannerBinding.inflate(inflater, container, false);
        binding.radioAction.setOnToggledListener( (view, tag) -> {
            Log.d(TAG, "option changed: " + tag);
            settingsChanged = true;
        });

        binding.dimmer.setOnClickListener( v -> {
            int currentProgress = binding.brightnessSlider.getProgress();
            binding.brightnessSlider.setProgress(--currentProgress);
            settingsChanged = true;
        });
        binding.brighter.setOnClickListener( v -> {
            int currentProgress = binding.brightnessSlider.getProgress();
            binding.brightnessSlider.setProgress(++currentProgress);
            settingsChanged = true;
        });
        binding.brightnessSlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if(fromUser) {
                    settingsChanged = true;
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        binding.saveButton.setOnClickListener(this::saveSettings);
        return binding.getRoot();
    }

   @Override
    public void onBackClick(SettingsBaseFragment parent) {
       hideKeyboardThen(() -> {
           if (settingsChanged) {
               UserQuestionDialog.build("QR 스캐너 설정을 중단 하시겠습니까?\n" +
                               "설정한 내용은 모두 삭제 됩니다.",
                       "중단 하기", "계속 하기",
                       (result -> {
                           if (result.equals("cancel")) {
                               baseFragment.showSystemSettingsView(true);
                           }
                       })).show(getParentFragmentManager(), "question_dialog");
               return;
           }
           baseFragment.showSystemSettingsView(true);
       });
    }

    private void saveSettings(View view) {

        showLoadingSpinner();
        String iEnable = binding.radioAction.getSelectedTag().equals("always")?"1":"0";
        int brSlider = binding.brightnessSlider.getProgress();
        SettingsHelper.set(SettingsHelper.ADMIN__ENABLE_QR, iEnable);
        SettingsHelper.set(SettingsHelper.ADMIN__LED_QR, brSlider);


        callbackListener = this::onCallback;
        RestFulApiRequestHelper apiHelper = new RestFulApiRequestHelper(getActivity(),callbackListener);
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                //IpConfigure ipConfigure = EthernetHelper.getIpConfiguration(getContext());
                //Toast.makeText(getContext(), ipConfigure.toString(), Toast.LENGTH_SHORT).show();
                if( (Boolean)SettingsHelper.get(SettingsHelper.ADMIN__ENABLE_NETWORK,false) ) {
                    apiHelper.sendRegistrationInfoToServer("qrscanner", callbackListener);
                } else {
                    apiHelper.sendRegistrationInfoDisk("qrscanner",callbackListener);
                }

            }
        }, 2000);


        settingsChanged = false;
    }

    public void onCallback(JSONObject result) {
        //String result = object.toString();  

        if (result.optString("result").equals("true")) {
            UserNotifyDialog.newInstance("QR 스캐너 설정이 정상적으로\n" +
                    " 저장 되었습니다.").show(getParentFragmentManager(), "settings_done");
        } else {
            UserNotifyDialog.newInstance("QR 스캐너 설정이 로비에 저장되었으나\n" +
                    "서버에는 전송되지 않았습니다. 인터넷 연결 확인 후 다시 저장해 주세요").show(getParentFragmentManager(), "settings_done");
        }
        hideLoadingSpinner();
    }
}