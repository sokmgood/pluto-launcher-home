package com.pluto.hn.home.settings;

import android.os.Bundle;

import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import com.pluto.hn.home.R;
import com.pluto.hn.home.databinding.FragmentSettingsSystemBluetoothBinding;
import com.pluto.hn.home.databinding.FragmentSettingsSystemUsbUploadBinding;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link SettingsSystemUsbUploadFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class SettingsSystemUsbUploadFragment extends SettingsChildFragment {

    private FragmentSettingsSystemUsbUploadBinding binding;
    public SettingsSystemUsbUploadFragment(SettingsBaseFragment baseFragment) {
        // Required empty public constructor
        super(baseFragment);
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param bundle Parameter 1.
     * @return A new instance of fragment SettingsSystemUsbUplaodFragment.
     */
    // TODO: Rename and change types and number of parameters
    public static SettingsSystemUsbUploadFragment newInstance(SettingsBaseFragment baseFragment, Bundle bundle) {
        SettingsSystemUsbUploadFragment fragment = new SettingsSystemUsbUploadFragment(baseFragment);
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
        binding = FragmentSettingsSystemUsbUploadBinding.inflate(inflater, container, false);
        binding.updateButton.setOnClickListener(this::usbUpdateProcedure);
        return binding.getRoot();
    }

    @Override
    public void onBackClick(SettingsBaseFragment parent) {
        baseFragment.showSystemSettingsView(true);
    }

    private void usbUpdateProcedure(View view) {
        // TODO: USB UPDATE

        UserNotifyDialog dialog = UserNotifyDialog.newInstance("USB 설정 업로드가\n" +
                "정상적으로 업로드 되었습니다.\n" +
                "USB를 제거해 주세요.");
        dialog.show(getParentFragmentManager(), "settings_done");
    }
}