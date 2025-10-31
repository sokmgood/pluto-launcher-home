package com.pluto.hn.home.settings;

import android.os.Bundle;

import androidx.fragment.app.Fragment;

import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import com.pluto.hn.home.R;
import com.pluto.hn.home.commonlib.helper.ApiCallbackListener;
import com.pluto.hn.home.commonlib.helper.RestFulApiRequestHelper;
import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.databinding.FragmentSettingsSystemParcelBinding;

import org.json.JSONObject;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link SettingsSystemParcelFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class SettingsSystemParcelFragment extends SettingsChildFragment  {

    private FragmentSettingsSystemParcelBinding binding;
    private boolean settingsChanged;
    RestFulApiRequestHelper.OnApiCallResultListener callbackListener;

    public SettingsSystemParcelFragment(SettingsBaseFragment baseFragment) {
        // Required empty public constructor
        super(baseFragment);
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param bundle Parameter 1.
     * @return A new instance of fragment SettingsSystemParcelFragment.
     */
    // TODO: Rename and change types and number of parameters
    public static SettingsSystemParcelFragment newInstance(SettingsBaseFragment baseFragment, Bundle bundle) {
        SettingsSystemParcelFragment fragment = new SettingsSystemParcelFragment(baseFragment);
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
        binding = FragmentSettingsSystemParcelBinding.inflate(inflater, container, false);
        binding.radioNotification.setOnToggledListener( (view, tag) -> {
            settingsChanged = true;
        });
        binding.saveButton.setOnClickListener(this::saveSettings);
        return binding.getRoot();
    }


    @Override
    public void onResume() {
        super.onResume();
        boolean notification = (boolean) SettingsHelper.get(SettingsHelper.ADMIN__MAIN_SCREEN_PARCEL, false);
        binding.radioNotification.setSelected(notification ? "notify_on" : "notify_off" );
    }


    @Override
    public void onBackClick(SettingsBaseFragment parent) {
        if(settingsChanged) {
            UserQuestionDialog.build("택배 알림 설정을 중단하시겠습니까?\n" +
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
    }
    
    
    private void saveSettings(View view) {
        showLoadingSpinner();
        SettingsHelper.set(SettingsHelper.ADMIN__MAIN_SCREEN_PARCEL,
                binding.radioNotification.getSelectedTag().equals("notify_on"));

        callbackListener = this::onCallback;
        RestFulApiRequestHelper apiHelper = new RestFulApiRequestHelper(getActivity(),callbackListener);
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                //IpConfigure ipConfigure = EthernetHelper.getIpConfiguration(getContext());
                //Toast.makeText(getContext(), ipConfigure.toString(), Toast.LENGTH_SHORT).show();

                apiHelper.sendRegistrationInfoToServer("delivery",callbackListener);
            }
        }, 2000);
        settingsChanged = false;
    }

    public void onCallback(JSONObject result) {
        //String result = object.toString();

        if (result.optString("result").equals("true")) {
            UserNotifyDialog.newInstance("택배 설정이 정상적으로\n" +
                    " 저장 되었습니다.").show(getParentFragmentManager(), "settings_done");
        } else {
            UserNotifyDialog.newInstance("택배 설정이 로비에 저장되었으나, \n" +
                    " 서버에는 전송되지 않았습니다. 인터넷 연결 확인 후 다시 저장해 주세요").show(getParentFragmentManager(), "settings_done");
        }
        hideLoadingSpinner();
    }
}