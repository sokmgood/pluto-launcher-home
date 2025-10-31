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

import static java.lang.annotation.RetentionPolicy.SOURCE;

import android.os.Bundle;

import androidx.annotation.IntDef;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import com.pluto.hn.home.Lobby2Activity;
import com.pluto.hn.home.R;
import com.pluto.hn.home.databinding.FragmentSettingsBaseBinding;

import java.lang.annotation.Retention;
import java.util.ArrayList;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link SettingsBaseFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class SettingsBaseFragment extends Fragment {


    public static final int FRAGMENT_MAIN_MENU = 1000;
    @Retention(SOURCE)
    @IntDef({FRAGMENT_1_NETWORK, FRAGMENT_2_USAGE, FRAGMENT_3_DOOROPEN, FRAGMENT_4_SOUND, FRAGMENT_5_SCREEN, FRAGMENT_6_SYSTEM,
            FRAGMENT_7_PASSWORD, FRAGMENT_8_UPDATE})
    public @interface Fragments {}
    public static final int FRAGMENT_1_NETWORK = 0;
    public static final int FRAGMENT_2_USAGE = 1;
    public static final int FRAGMENT_3_DOOROPEN = 2;
    public static final int FRAGMENT_4_SOUND = 3;
    public static final int FRAGMENT_5_SCREEN = 4;
    public static final int FRAGMENT_6_SYSTEM = 5;
    public static final int FRAGMENT_7_PASSWORD = 6;
    public static final int FRAGMENT_8_UPDATE = 7;


    public static final int FRAGMENT_MAX = FRAGMENT_8_UPDATE + 1;
    // System menu
    public static final int SYSTEM_0_IO_CONFIG = 400;
    public static final int SYSTEM_1_SLEEP_TIME = 401;
    public static final int SYSTEM_2_MOTION_SENSOR = 402;
    public static final int SYSTEM_3_ELEVATOR_CALL = 403;
    public static final int SYSTEM_4_DOOR_OPEN = 404;
    public static final int SYSTEM_5_QR_SCANNER = 999;
    public static final int SYSTEM_6_BLUETOOTH = 405;
    public static final int SYSTEM_7_ENTRANCE_LOG = 406;
    public static final int SYSTEM_8_PING_TEST = 407;
  //  public static final int SYSTEM_9_DATA_MGMT = 409;
    public static final int SYSTEM_A_CAMERA_CONFIG = 408;
    public static final int SYSTEM_B_PARCEL_CONFIG = 409;
    public static final int SYSTEM_C_USB_UPLOAD = 410;
    public static final int SYSTEM_D_MOVE_OUT_MODE = 411;

    public static final int PASSWD_0_MANGER = 500;
    public static final int PASSWD_1_COMMON = 501;
    //public static final int PASSWD_2_MASTER = 502;
    public static final int PASSWD_3_RFCARD = 502;
    public static final int PASSWD_4_RFCARD = 503;

    public static class Members {
        int index;
        int iconRes;
        int stringRes;

        public Members(int index, int iconRes, int stringRes) {
            this.index = index;
            this.iconRes = iconRes;
            this.stringRes = stringRes;
        }
    }

    public static ArrayList<Members> FragmentMembers = new ArrayList<>() {{
        add(new Members(FRAGMENT_1_NETWORK, R.drawable.menu_icon_1, R.string.settings_1_network));
        add(new Members(FRAGMENT_2_USAGE, R.drawable.menu_icon_2, R.string.settings_2_usage));
        add(new Members(FRAGMENT_3_DOOROPEN, R.drawable.menu_icon_2, R.string.settings_10_dooropenusage));
        //add(new Members(FRAGMENT_3_WIFI, R.drawable.wifi_menu_icon, R.string.settings_9_wifi));
        add(new Members(FRAGMENT_4_SOUND, R.drawable.menu_icon_3, R.string.settings_3_sound));
        add(new Members(FRAGMENT_5_SCREEN, R.drawable.menu_icon_4, R.string.settings_4_screen));
        add(new Members(FRAGMENT_6_SYSTEM, R.drawable.menu_icon_5, R.string.settings_5_system));
        add(new Members(FRAGMENT_7_PASSWORD, R.drawable.menu_icon_6, R.string.settings_6_password));
        add(new Members(FRAGMENT_8_UPDATE, R.drawable.menu_icon_7, R.string.settings_7_update));
        //add(new Members(FRAGMENT_9_PROTOCOL, R.drawable.menu_icon_13, R.string.settings_8_communication));
    }};

    public static ArrayList<SettingsBaseFragment.Members> SystemMembers = new ArrayList<>() {{
        add(new SettingsBaseFragment.Members(SYSTEM_0_IO_CONFIG, R.drawable.system_6_menu_icon_13, R.string.settings_system_menu_1));
        add(new SettingsBaseFragment.Members(SYSTEM_1_SLEEP_TIME, R.drawable.system_6_menu_icon_12, R.string.settings_system_menu_2));
        add(new SettingsBaseFragment.Members(SYSTEM_2_MOTION_SENSOR, R.drawable.system_6_menu_icon_11, R.string.settings_system_menu_3));
        add(new SettingsBaseFragment.Members(SYSTEM_3_ELEVATOR_CALL, R.drawable.system_6_menu_icon_10, R.string.settings_system_menu_4));
        add(new SettingsBaseFragment.Members(SYSTEM_4_DOOR_OPEN, R.drawable.system_6_menu_icon_9, R.string.settings_system_menu_5));
        //add(new SettingsBaseFragment.Members(SYSTEM_5_QR_SCANNER, R.drawable.system_6_menu_icon_7, R.string.settings_system_menu_6));
        add(new SettingsBaseFragment.Members(SYSTEM_6_BLUETOOTH, R.drawable.system_6_menu_icon_8, R.string.settings_system_menu_7));
        add(new SettingsBaseFragment.Members(SYSTEM_7_ENTRANCE_LOG, R.drawable.system_6_menu_icon_6, R.string.settings_system_menu_8));
        add(new SettingsBaseFragment.Members(SYSTEM_8_PING_TEST, R.drawable.system_6_menu_icon_5, R.string.settings_system_menu_9));
        //add(new SettingsBaseFragment.Members(SYSTEM_9_DATA_MGMT, R.drawable.system_6_menu_icon_5_1, R.string.settings_system_menu_A));
        add(new SettingsBaseFragment.Members(SYSTEM_A_CAMERA_CONFIG, R.drawable.system_6_menu_icon_1, R.string.settings_system_menu_B));
        add(new SettingsBaseFragment.Members(SYSTEM_B_PARCEL_CONFIG, R.drawable.system_6_menu_icon_3, R.string.settings_system_menu_C));
        add(new SettingsBaseFragment.Members(SYSTEM_C_USB_UPLOAD, R.drawable.system_6_menu_icon_4, R.string.settings_system_menu_D));
        add(new SettingsBaseFragment.Members(SYSTEM_D_MOVE_OUT_MODE, R.drawable.system_6_menu_icon_2, R.string.settings_system_menu_E));
    }};

    public static ArrayList<SettingsBaseFragment.Members> PasswordMembers = new ArrayList<>() {{
        add(new SettingsBaseFragment.Members(PASSWD_0_MANGER, R.drawable.passwd_20_menu_icon_1, R.string.settings_passwd_menu_1));
        add(new SettingsBaseFragment.Members(PASSWD_1_COMMON, R.drawable.passwd_20_menu_icon_2, R.string.settings_passwd_menu_2));
        //add(new SettingsBaseFragment.Members(PASSWD_2_MASTER, R.drawable.passwd_20_menu_icon_4, R.string.settings_passwd_menu_3));
        add(new SettingsBaseFragment.Members(PASSWD_3_RFCARD, R.drawable.passwd_20_menu_icon_3, R.string.settings_passwd_menu_4));
    }};

    public interface OnBackClickListener {
        void onBackClick(SettingsBaseFragment fragment);
    }
    private OnBackClickListener backClickListener;
    public void setOnBackClickListener(OnBackClickListener listener) {
        backClickListener = listener;
    }

    private FragmentSettingsBaseBinding binding;
    private int currentIndex = FRAGMENT_MAIN_MENU;
    public SettingsBaseFragment() {
        // Required empty public constructor
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param bundle Parameter 1.
     * @return A new instance of fragment SettingsBaseFragment.
     */
    // TODO: Rename and change types and number of parameters
    public static SettingsBaseFragment newInstance(Bundle bundle) {
        SettingsBaseFragment fragment = new SettingsBaseFragment();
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
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        binding = FragmentSettingsBaseBinding.inflate(inflater, container, false);
        binding.backButton.setOnClickListener( v -> {
            if(currentIndex == FRAGMENT_MAIN_MENU) {
                backToMainFragment();
            } else if(backClickListener != null) {
                backClickListener.onBackClick(this);
            }
        });

        View statusBarWidgetLogo = getActivity().findViewById(R.id.main_icon);
        if (statusBarWidgetLogo != null) {
            statusBarWidgetLogo.setVisibility(View.VISIBLE);

        }

        if (savedInstanceState == null) {

            showSettingsMenuView();
        }

        return binding.getRoot();
    }

    public void setMainTitle(String title) {
        binding.fragmentTitle.setText(title);
    }

    public void setMainTitle(@StringRes int resId) {
        binding.fragmentTitle.setText(resId);
    }

    public void backToMainFragment() {
        if (getActivity() instanceof Lobby2Activity) {
            ((Lobby2Activity) getActivity()).showGayoMainFragment();
        }
    }

    public void showSettingsMenuView() {
        SettingsMenuFragment fragment = SettingsMenuFragment.newInstance(this,null);
        getParentFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .setCustomAnimations(R.anim.anim_slide_in_left, R.anim.anim_slide_out_right)
                .replace(R.id.settings_fragment_container, fragment, "settings_menu")
                .commit();
        setMainTitle(R.string.settings_lobby);
        currentIndex = FRAGMENT_MAIN_MENU;
        backClickListener = null;
    }

    public void showNetworkSettingsView() {
        SettingsNetworkFragment networkFragment = SettingsNetworkFragment.newInstance(this,null);
        getParentFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .setCustomAnimations(R.anim.anim_slide_in_right, R.anim.anim_slide_out_left)
                .replace(R.id.settings_fragment_container, networkFragment, "settings_network")
                .commit();
        setMainTitle(R.string.settings_1_network);
        currentIndex = FRAGMENT_1_NETWORK;
    }

    public void showUsageSettingsView() {
        SettingsUsageFragment fragment =
                SettingsUsageFragment.newInstance(this, null);
        getParentFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .setCustomAnimations(R.anim.anim_slide_in_right, R.anim.anim_slide_out_left)
                .replace(R.id.settings_fragment_container, fragment, "settings_usage")
                .commit();
        setMainTitle(R.string.settings_2_usage);
        currentIndex = FRAGMENT_2_USAGE;
    }

    public void showSoundSettingsView() {
        SettingsSoundFragment fragment = SettingsSoundFragment.newInstance(this, null);
        getParentFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .setCustomAnimations(R.anim.anim_slide_in_right, R.anim.anim_slide_out_left)
                .replace(R.id.settings_fragment_container, fragment, "settings_sound")
                .commit();
        setMainTitle(R.string.settings_3_sound);
        currentIndex = FRAGMENT_4_SOUND;
    }

    public void showScreenSettingsView() {
        SettingsScreenFragment screenFragment = SettingsScreenFragment.newInstance(this, null);
        getParentFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .setCustomAnimations(R.anim.anim_slide_in_right, R.anim.anim_slide_out_left)
                .replace(R.id.settings_fragment_container, screenFragment, "settings_screen")
                .commit();
        setMainTitle(R.string.settings_4_screen);
        currentIndex = FRAGMENT_5_SCREEN;
    }

    public void showSystemSettingsView(boolean reversed) {
        SettingsSystemFragment systemFragment
                = SettingsSystemFragment.newInstance(this,null);
        if(reversed) {
            getParentFragmentManager().beginTransaction()
                    .setReorderingAllowed(true)
                    .setCustomAnimations(R.anim.anim_slide_in_left, R.anim.anim_slide_out_right)
                    .replace(R.id.settings_fragment_container, systemFragment, "settings_system")
                    .commit();
        } else {
            getParentFragmentManager().beginTransaction()
                    .setReorderingAllowed(true)
                    .setCustomAnimations(R.anim.anim_slide_in_right, R.anim.anim_slide_out_left)
                    .replace(R.id.settings_fragment_container, systemFragment, "settings_system")
                    .commit();
        }
        setMainTitle(R.string.settings_5_system);
        currentIndex = FRAGMENT_6_SYSTEM;

    }

    public void showSystemIOSettingsView() {
        SettingsSystemIoConfigFragment fragment
                = SettingsSystemIoConfigFragment.newInstance(this, null);
        getParentFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .setCustomAnimations(R.anim.anim_slide_in_right, R.anim.anim_slide_out_left)
                .replace(R.id.settings_fragment_container, fragment, "settings_io")
                .commit();
        setMainTitle(R.string.settings_system_menu_1);
        currentIndex = SYSTEM_0_IO_CONFIG;
    }

    public void showSystemSleepTimeSettingsView() {
        SettingsSystemSleepTimeFragment fragment =
                SettingsSystemSleepTimeFragment.newInstance(this, null);
        getParentFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .setCustomAnimations(R.anim.anim_slide_in_right, R.anim.anim_slide_out_left)
                .replace(R.id.settings_fragment_container, fragment, "settings_sleeptime")
                .commit();
        setMainTitle(R.string.settings_system_menu_2);
        currentIndex = SYSTEM_1_SLEEP_TIME;
    }

    public void showSystemMotionSensorSettingsView() {
        SettingsSystemMotionSensorFragment fragment =
                SettingsSystemMotionSensorFragment.newInstance(this, null);
        getParentFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .setCustomAnimations(R.anim.anim_slide_in_right, R.anim.anim_slide_out_left)
                .replace(R.id.settings_fragment_container, fragment, "settings_motionsensor")
                .commit();
        setMainTitle(R.string.settings_system_menu_3);
        currentIndex = SYSTEM_2_MOTION_SENSOR;
    }

    public void showSystemElevatorSettingsView() {
        SettingsSystemElevatorFragment fragment
                = SettingsSystemElevatorFragment.newInstance(this, null);
        getParentFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .setCustomAnimations(R.anim.anim_slide_in_right, R.anim.anim_slide_out_left)
                .replace(R.id.settings_fragment_container, fragment, "settings_elevator")
                .commit();
        setMainTitle(R.string.settings_system_menu_4);
        currentIndex = SYSTEM_3_ELEVATOR_CALL;
    }

    public void showSystemDoorOpenTimeSettingsView() {
        SettingsSystemDoorFragment fragment
                = SettingsSystemDoorFragment.newInstance(this, null);
        getParentFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .setCustomAnimations(R.anim.anim_slide_in_right, R.anim.anim_slide_out_left)
                .replace(R.id.settings_fragment_container, fragment, "settings_dooropen")
                .commit();
        setMainTitle(R.string.settings_system_menu_5);
        currentIndex = SYSTEM_4_DOOR_OPEN;
    }

    public void showSystemBluetoothSettingsView() {
        SettingsSystemBluetoothFragment fragment
                = SettingsSystemBluetoothFragment.newInstance(this, null);
        getParentFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .setCustomAnimations(R.anim.anim_slide_in_right, R.anim.anim_slide_out_left)
                .replace(R.id.settings_fragment_container, fragment, "settings_bluetooth")
                .commit();
        setMainTitle(R.string.settings_system_menu_7);
        currentIndex = SYSTEM_6_BLUETOOTH;
    }

    public void showSystemQRScannerSettingsView() {
        SettingsSystemQRScannerFragment fragment =
                SettingsSystemQRScannerFragment.newInstance(this, null);
        getParentFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .setCustomAnimations(R.anim.anim_slide_in_right, R.anim.anim_slide_out_left)
                .replace(R.id.settings_fragment_container, fragment, "settings_qr")
                .commit();
        setMainTitle(R.string.settings_system_menu_6);
        currentIndex = SYSTEM_5_QR_SCANNER;
    }

    public void showSystemEntranceLogView() {
        SettingsSystemEntranceLogFragment fragment
                = SettingsSystemEntranceLogFragment.newInstance(this, null);
        getParentFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .setCustomAnimations(R.anim.anim_slide_in_right, R.anim.anim_slide_out_left)
                .replace(R.id.settings_fragment_container, fragment, "settings_entrancelog")
                .commit();
        setMainTitle(R.string.settings_system_menu_8);
        currentIndex = SYSTEM_7_ENTRANCE_LOG;
    }

    public void showSystemPingTestView() {
        SettingsPingTestFragment fragment
                = SettingsPingTestFragment.newInstance(this, null);
        getParentFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .setCustomAnimations(R.anim.anim_slide_in_right, R.anim.anim_slide_out_left)
                .replace(R.id.settings_fragment_container, fragment, "settings_pingtest")
                .commit();
        setMainTitle(R.string.settings_system_menu_9);
        currentIndex = SYSTEM_8_PING_TEST;
    }


    public void showSystemCameraSettingsView() {
        SettingsSystemCameraFragment fragment
                = SettingsSystemCameraFragment.newInstance(this, null);
        getParentFragmentManager().beginTransaction()
                .setReorderingAllowed(false)
                .setCustomAnimations(R.anim.anim_slide_in_right, R.anim.anim_slide_out_left)
                .replace(R.id.settings_fragment_container, fragment, "settings_camera")
                .commit();
        setMainTitle(R.string.settings_system_menu_B);
        currentIndex = SYSTEM_A_CAMERA_CONFIG;
    }

    public void showSystemParcelSettingsView() {
        SettingsSystemParcelFragment fragment =
                SettingsSystemParcelFragment.newInstance(this, null);
        getParentFragmentManager().beginTransaction()
                .setReorderingAllowed(false)
                .setCustomAnimations(R.anim.anim_slide_in_right, R.anim.anim_slide_out_left)
                .replace(R.id.settings_fragment_container, fragment, "settings_parcel")
                .commit();
        setMainTitle(R.string.settings_system_menu_C);
        currentIndex = SYSTEM_B_PARCEL_CONFIG;
    }

    public void showSystemUsbUploadingView() {
        SettingsSystemUsbUploadFragment fragment =
                SettingsSystemUsbUploadFragment.newInstance(this, null);
        getParentFragmentManager().beginTransaction()
                .setReorderingAllowed(false)
                .setCustomAnimations(R.anim.anim_slide_in_right, R.anim.anim_slide_out_left)
                .replace(R.id.settings_fragment_container, fragment, "settings_usbuploading")
                .commit();
        setMainTitle(R.string.settings_system_menu_D);
        currentIndex = SYSTEM_C_USB_UPLOAD;
    }

    public void showSystemMoveModeSettingsView() {
        SettingsSystemMoveModeFragment fragment =
                SettingsSystemMoveModeFragment.newInstance(this, null);
        getParentFragmentManager().beginTransaction()
                .setReorderingAllowed(false)
                .setCustomAnimations(R.anim.anim_slide_in_right, R.anim.anim_slide_out_left)
                .replace(R.id.settings_fragment_container, fragment, "settings_movemode")
                .commit();
        setMainTitle(R.string.settings_system_menu_E);
        currentIndex = SYSTEM_D_MOVE_OUT_MODE;
    }

    public void showPasswordAndRfCardSettingsView() {
        SettingsPasswordFragment fragment = SettingsPasswordFragment.newInstance(this, null);
        getParentFragmentManager().beginTransaction()
                .setReorderingAllowed(false)
                .setCustomAnimations(R.anim.anim_slide_in_right, R.anim.anim_slide_out_left)
                .replace(R.id.settings_fragment_container, fragment, "settings_password")
                .commit();
        setMainTitle(R.string.settings_6_password);
        currentIndex = FRAGMENT_7_PASSWORD;
    }

    public void showUpdateAndResetSettingsView() {
        SettingsUpdateFragment fragment = SettingsUpdateFragment.newInstance(this, null);
        getParentFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .setCustomAnimations(R.anim.anim_slide_in_right, R.anim.anim_slide_out_left)
                .replace(R.id.settings_fragment_container, fragment, "settings_update")
                .commit();
        setMainTitle(R.string.settings_7_update);
        currentIndex = FRAGMENT_8_UPDATE;
    }

    public void showDoorOpenSettingsView() {
        SettingsDoorOpenUsageFragment fragment = SettingsDoorOpenUsageFragment.newInstance(this, null);
        getParentFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .setCustomAnimations(R.anim.anim_slide_in_right, R.anim.anim_slide_out_left)
                .replace(R.id.settings_fragment_container, fragment, "settings_dooropen")
                .commit();
        setMainTitle(R.string.settings_10_dooropenusage);
        currentIndex = FRAGMENT_3_DOOROPEN;
    }

    public void showPasswordManagerSettingsView() {
        SettingsManagerPasswordFragment fragment = SettingsManagerPasswordFragment.newInstance(this, null);
        getParentFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .setCustomAnimations(R.anim.anim_slide_in_right, R.anim.anim_slide_out_left)
                .replace(R.id.settings_fragment_container, fragment, "settings_passwordmanager")
                .commit();
        setMainTitle(R.string.settings_passwd_menu_1);
        currentIndex = PASSWD_0_MANGER;
    }

    public void showPasswordCommonSettingsView() {
        SettingsCommonPasswordFragment fragment = SettingsCommonPasswordFragment.newInstance(this, null);
        getParentFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .setCustomAnimations(R.anim.anim_slide_in_right, R.anim.anim_slide_out_left)
                .replace(R.id.settings_fragment_container, fragment, "settings_passwordcommon")
                .commit();
        setMainTitle(R.string.settings_passwd_menu_2);
        currentIndex = PASSWD_1_COMMON;
    }

    public void showPasswordAndRfCardSettingsView2(Bundle bundle) {
        SettingsMemberPasswordFragment fragment = SettingsMemberPasswordFragment.newInstance(this, bundle);
        getParentFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .setCustomAnimations(R.anim.anim_slide_in_right, R.anim.anim_slide_out_left)
                .replace(R.id.settings_fragment_container, fragment, "settings_card2")
                .commit();
        setMainTitle(R.string.settings_passwd_menu_4);
        currentIndex = PASSWD_3_RFCARD;
    }

    public void showPasswordAndRfCardSettingsView3(Bundle bundle) {
        SettingsMemberDetailPasswordFragment fragment = SettingsMemberDetailPasswordFragment.newInstance(this, bundle);
        getParentFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .setCustomAnimations(R.anim.anim_slide_in_right, R.anim.anim_slide_out_left)
                .replace(R.id.settings_fragment_container, fragment, "settings_card3")
                .commit();
        setMainTitle(R.string.settings_passwd_menu_4);
        currentIndex = PASSWD_3_RFCARD;
    }

    public void showPasswordAndRfCardSettingsView4(Bundle bundle) {
        SettingsMemberDetailCardFragment fragment = SettingsMemberDetailCardFragment.newInstance(this, bundle);
        getParentFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .setCustomAnimations(R.anim.anim_slide_in_right, R.anim.anim_slide_out_left)
                .replace(R.id.settings_fragment_container, fragment, "settings_card4")
                .commit();
        setMainTitle(R.string.settings_passwd_menu_4);
        currentIndex = PASSWD_4_RFCARD;
    }

//    public void showPasswordMasterSettingsView() {
//        SettingsMasterPasswordFragment fragment = SettingsMasterPasswordFragment.newInstance(this, null);
//        getParentFragmentManager().beginTransaction()
//                .setReorderingAllowed(true)
//                .setCustomAnimations(R.anim.anim_slide_in_right, R.anim.anim_slide_out_left)
//                .replace(R.id.settings_fragment_container, fragment, "settings_passwordmaster")
//                .commit();
//        setMainTitle(R.string.settings_passwd_menu_3);
//        currentIndex = PASSWD_2_MASTER;
//    }

//    public void showCommunSettingsView() {
//        SettingsCommunicationTypeFragment fragment = SettingsCommunicationTypeFragment.newInstance(this, null);
//        getParentFragmentManager().beginTransaction()
//                .setReorderingAllowed(true)
//                .setCustomAnimations(R.anim.anim_slide_in_right, R.anim.anim_slide_out_left)
//                .replace(R.id.settings_fragment_container, fragment, "settings_communication")
//                .commit();
//        setMainTitle(R.string.settings_8_communication);
//        currentIndex = FRAGMENT_9_PROTOCOL;
//    }
//    public void showWifiSettingsView() {
//        SettingsNetworkWifiFragment fragment = SettingsNetworkWifiFragment.newInstance(this, null);
//        getParentFragmentManager().beginTransaction()
//                .setReorderingAllowed(true)
//                .setCustomAnimations(R.anim.anim_slide_in_right, R.anim.anim_slide_out_left)
//                .replace(R.id.settings_fragment_container, fragment, "settings_wifi")
//                .commit();
//        setMainTitle(R.string.settings_9_wifi);
//        currentIndex = FRAGMENT_3_WIFI;
//    }

}