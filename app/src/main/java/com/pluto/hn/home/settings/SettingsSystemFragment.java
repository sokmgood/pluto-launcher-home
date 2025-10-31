package com.pluto.hn.home.settings;

import static com.pluto.hn.home.settings.SettingsBaseFragment.SystemMembers;

import android.content.Context;
import android.os.Bundle;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import com.pluto.hn.home.R;
import com.pluto.hn.home.databinding.FragmentSettingsSystemBinding;
import com.pluto.hn.home.databinding.LayoutSettingsMainMenuBinding;

import java.util.ArrayList;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link SettingsSystemFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class SettingsSystemFragment extends SettingsChildFragment {

    private FragmentSettingsSystemBinding binding;

    public SettingsSystemFragment(SettingsBaseFragment baseFragment) {
        // Required empty public constructor
        super(baseFragment);
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param bundle Parameter 1.
     * @return A new instance of fragment SettingsSystemFragment.
     */
    // TODO: Rename and change types and number of parameters
    public static SettingsSystemFragment newInstance(SettingsBaseFragment baseFragment, Bundle bundle) {
        SettingsSystemFragment fragment = new SettingsSystemFragment(baseFragment);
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
        binding = FragmentSettingsSystemBinding.inflate(inflater, container, false);
        RecyclerAdapter recyclerAdapter = new RecyclerAdapter();
        binding.recyclerView.setLayoutManager(new LinearLayoutManager(getContext(),
                LinearLayoutManager.VERTICAL, false));
        binding.recyclerView.setAdapter(recyclerAdapter);
        recyclerAdapter.setOnItemClickListener( position -> {
            int fragment_index = SettingsBaseFragment.SYSTEM_0_IO_CONFIG + position;
            switch(fragment_index) {
                case SettingsBaseFragment.SYSTEM_0_IO_CONFIG:
                    baseFragment.showSystemIOSettingsView();
                    break;
                case SettingsBaseFragment.SYSTEM_1_SLEEP_TIME:
                    baseFragment.showSystemSleepTimeSettingsView();
                    break;
                case SettingsBaseFragment.SYSTEM_2_MOTION_SENSOR:
                    baseFragment.showSystemMotionSensorSettingsView();
                    break;
                case SettingsBaseFragment.SYSTEM_3_ELEVATOR_CALL:
                    baseFragment.showSystemElevatorSettingsView();
                    break;
                case SettingsBaseFragment.SYSTEM_4_DOOR_OPEN:
                    baseFragment.showSystemDoorOpenTimeSettingsView();
                    break;
                case SettingsBaseFragment.SYSTEM_5_QR_SCANNER:
                    baseFragment.showSystemQRScannerSettingsView();
                    break;
                case SettingsBaseFragment.SYSTEM_6_BLUETOOTH:
                    baseFragment.showSystemBluetoothSettingsView();
                    break;
                case SettingsBaseFragment.SYSTEM_7_ENTRANCE_LOG:
                    baseFragment.showSystemEntranceLogView();
                    break;
                case SettingsBaseFragment.SYSTEM_8_PING_TEST:
                    baseFragment.showSystemPingTestView();
                    break;
//                case SettingsBaseFragment.SYSTEM_9_DATA_MGMT:
//                    break;
                case SettingsBaseFragment.SYSTEM_A_CAMERA_CONFIG:
                    baseFragment.showSystemCameraSettingsView();
                    break;
                case SettingsBaseFragment.SYSTEM_B_PARCEL_CONFIG:
                    baseFragment.showSystemParcelSettingsView();
                    break;
                case SettingsBaseFragment.SYSTEM_C_USB_UPLOAD:
                    baseFragment.showSystemUsbUploadingView();
                    break;
                case SettingsBaseFragment.SYSTEM_D_MOVE_OUT_MODE:
                    baseFragment.showSystemMoveModeSettingsView();
                    break;
            }
        });

        return binding.getRoot();
    }

    @Override
    public void onBackClick(SettingsBaseFragment parent) {
        baseFragment.showSettingsMenuView();
    }


    private static class RecyclerAdapter extends RecyclerView.Adapter<RecyclerAdapter.ViewHolder> {

        public interface OnItemClickListener {
            void onClick(int fragment_index);
        }
        private RecyclerAdapter.OnItemClickListener onItemClickListener;
        public void setOnItemClickListener(OnItemClickListener listener) {
            onItemClickListener = listener;
        }
        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            Context context = parent.getContext();
            return new ViewHolder(LayoutInflater.from(context)
                    .inflate(R.layout.layout_settings_main_menu, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            holder.setIcon(SystemMembers.get(position).iconRes);
            holder.setTitle(SystemMembers.get(position).stringRes);
            holder.binding.menuMain.setOnClickListener( v -> {
                if(onItemClickListener != null) {
                    onItemClickListener.onClick(position);
                }
            });
        }

        @Override
        public int getItemCount() {
            return SystemMembers.size();
        }

        public static class ViewHolder extends RecyclerView.ViewHolder {
            private LayoutSettingsMainMenuBinding binding;
            public ViewHolder(@NonNull View itemView) {
                super(itemView);
                binding = LayoutSettingsMainMenuBinding.bind(itemView);
            }

            public void setIcon(@DrawableRes int iconRes) {
                binding.menuIcon.setImageResource(iconRes);
            }

            public void setTitle(@StringRes int stringRes) {
                binding.menuText.setText(stringRes);
            }
        }
    }
}