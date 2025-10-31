package com.pluto.hn.home.settings;

import static com.pluto.hn.home.settings.SettingsBaseFragment.FragmentMembers;

import android.content.Context;
import android.graphics.Color;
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
import com.pluto.hn.home.commonlib.utils.Logger;
import com.pluto.hn.home.databinding.FragmentSettingsMenuBinding;
import com.pluto.hn.home.databinding.LayoutSettingsMainMenuBinding;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link SettingsMenuFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class SettingsMenuFragment extends SettingsChildFragment {

    private FragmentSettingsMenuBinding binding;

    public SettingsMenuFragment(SettingsBaseFragment baseFragment) {
        // Required empty public constructor
        super(baseFragment);
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param bundle Parameter 1.
     * @return A new instance of fragment SettingsMainFragment.
     */
    // TODO: Rename and change types and number of parameters
    public static SettingsMenuFragment newInstance(SettingsBaseFragment baseFragment, Bundle bundle) {
        SettingsMenuFragment fragment = new SettingsMenuFragment(baseFragment);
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
        binding = FragmentSettingsMenuBinding.inflate(inflater, container, false);
        RecyclerAdapter recyclerAdapter = new RecyclerAdapter();
        binding.recyclerView.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.VERTICAL, false));
        binding.recyclerView.setAdapter(recyclerAdapter);
        recyclerAdapter.setOnItemClickListener( fragment_index -> {
            //if( fragment_index >= 2) fragment_index = fragment_index+1;
            switch(fragment_index) {
                case SettingsBaseFragment.FRAGMENT_1_NETWORK:
                    baseFragment.showNetworkSettingsView();
                    break;
                case SettingsBaseFragment.FRAGMENT_2_USAGE:
                    baseFragment.showUsageSettingsView();
                    break;
                case SettingsBaseFragment.FRAGMENT_3_DOOROPEN:
                    baseFragment.showDoorOpenSettingsView();
                    break;
                case SettingsBaseFragment.FRAGMENT_4_SOUND:
                    baseFragment.showSoundSettingsView();
                    break;
                case SettingsBaseFragment.FRAGMENT_5_SCREEN:
                    baseFragment.showScreenSettingsView();
                    break;
                case SettingsBaseFragment.FRAGMENT_6_SYSTEM:
                    baseFragment.showSystemSettingsView(false);
                    break;
                case SettingsBaseFragment.FRAGMENT_7_PASSWORD:
                    baseFragment.showPasswordAndRfCardSettingsView();
                    break;
                case SettingsBaseFragment.FRAGMENT_8_UPDATE:
                    baseFragment.showUpdateAndResetSettingsView();
                    break;

            }
        });

        View statusBarWidget = getActivity().findViewById(R.id.status_bar);
        if (statusBarWidget != null) {
            statusBarWidget.setBackgroundColor(Color.parseColor("#EAEDEF"));
        }
        // Inflate the layout for this fragment
        return binding.getRoot();
    }

    @Override
    public void onBackClick(SettingsBaseFragment parent) {
        baseFragment.backToMainFragment();
    }

    private static class RecyclerAdapter extends RecyclerView.Adapter<RecyclerAdapter.ViewHolder> {

        public interface OnItemClickListener {
            void onClick(int fragment_index);
        }
        private OnItemClickListener onItemClickListener;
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
            //Logger.d("...","onBindViewHolder" + position);
            //Logger.d("...","onBindViewHolder" + FragmentMembers.size());
            holder.setIcon(FragmentMembers.get(position).iconRes);
            holder.setTitle(FragmentMembers.get(position).stringRes);
            holder.binding.menuMain.setOnClickListener( v -> {
                if(onItemClickListener != null) {
                    onItemClickListener.onClick(position);
                }
            });
        }

        @Override
        public int getItemCount() {
            return SettingsBaseFragment.FRAGMENT_MAX;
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