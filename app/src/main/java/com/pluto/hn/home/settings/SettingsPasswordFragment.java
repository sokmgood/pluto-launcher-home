package com.pluto.hn.home.settings;

import static com.pluto.hn.home.settings.SettingsBaseFragment.PasswordMembers;
import static com.pluto.hn.home.settings.SettingsBaseFragment.SystemMembers;

import android.content.Context;
import android.os.Bundle;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.appcompat.widget.AppCompatEditText;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;

import com.pluto.hn.home.R;
import com.pluto.hn.home.databinding.FragmentSettingsPasswordBinding;
import com.pluto.hn.home.databinding.LayoutSettingsMainMenuBinding;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link SettingsPasswordFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class SettingsPasswordFragment extends SettingsChildFragment {

    private FragmentSettingsPasswordBinding binding;

    public SettingsPasswordFragment(SettingsBaseFragment baseFragment) {
        // Required empty public constructor
        super(baseFragment);
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param bundle Parameter 1.
     * @return A new instance of fragment SettingsPasswordFragment.
     */
    // TODO: Rename and change types and number of parameters
    public static SettingsPasswordFragment newInstance(SettingsBaseFragment baseFragment, Bundle bundle) {
        SettingsPasswordFragment fragment = new SettingsPasswordFragment(baseFragment);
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
        binding = FragmentSettingsPasswordBinding.inflate(inflater, container, false);
        RecyclerAdapter recyclerAdapter = new RecyclerAdapter();
        binding.recyclerView.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.VERTICAL, false));
        binding.recyclerView.setAdapter(recyclerAdapter);
        recyclerAdapter.setOnItemClickListener( fragment_index -> {
            int N_fragment_index = SettingsBaseFragment.PASSWD_0_MANGER + fragment_index;
            switch(N_fragment_index) {
                case SettingsBaseFragment.PASSWD_0_MANGER:
                    baseFragment.showPasswordManagerSettingsView();
                    break;
                case SettingsBaseFragment.PASSWD_1_COMMON:
                    baseFragment.showPasswordCommonSettingsView();
                    break;
//                case SettingsBaseFragment.PASSWD_2_MASTER:
//                    baseFragment.showPasswordMasterSettingsView();
//                    break;
                case SettingsBaseFragment.PASSWD_3_RFCARD:
                    baseFragment.showPasswordAndRfCardSettingsView2(null);
                    break;

            }
        });

        return binding.getRoot();
    }

    @Override
    public void onBackClick(SettingsBaseFragment parent) {
        baseFragment.showSettingsMenuView();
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
    private static class RecyclerAdapter extends RecyclerView.Adapter<RecyclerAdapter.ViewHolder> {

        public interface OnItemClickListener {
            void onClick(int fragment_index);
        }
        private RecyclerAdapter.OnItemClickListener onItemClickListener;
        public void setOnItemClickListener(RecyclerAdapter.OnItemClickListener listener) {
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
            holder.setIcon(PasswordMembers.get(position).iconRes);
            holder.setTitle(PasswordMembers.get(position).stringRes);
            holder.binding.menuMain.setOnClickListener( v -> {
                if(onItemClickListener != null) {
                    onItemClickListener.onClick(position);
                }
            });
        }

        @Override
        public int getItemCount() {
            return PasswordMembers.size();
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