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

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.CompoundButton;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatEditText;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.pluto.hn.home.R;
import com.pluto.hn.home.commonlib.helper.PasswordDBHelper;
import com.pluto.hn.home.commonlib.helper.QrNumberDBHelper;
import com.pluto.hn.home.commonlib.helper.RFCardDBHelper;
import com.pluto.hn.home.commonlib.helper.RestFulApiRequestHelper;
import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.commonlib.utils.Logger;
import com.pluto.hn.home.commonlib.utils.SystemInfo;
import com.pluto.hn.home.databinding.FragmentSettingsPwdMemberBinding;
import com.pluto.hn.home.databinding.LayoutMemberPwdItemViewBinding;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link SettingsMemberPasswordFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class SettingsMemberPasswordFragment extends SettingsChildFragment {

    private static final String TAG = "ManagerPassword";
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable runnable;
    private FragmentSettingsPwdMemberBinding binding;
    private boolean settingsChanged;
    private final InputFilter[] textFilter = new InputFilter[1];
    RestFulApiRequestHelper. OnApiCallResultListener callbackListener;
    private SettingsMemberPasswordFragment.LiveCardPwdData liveData;
    private SettingsMemberPasswordFragment.RecyclerAdapter recyclerAdapter;
    public SettingsMemberPasswordFragment(SettingsBaseFragment baseFragment) {
        // Required empty public constructor
        super(baseFragment);
    }

    private String builDing = "";
    private String unit = "";

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param bundle Parameter 1.
     * @return A new instance of fragment SettingsNetworkFragment.
     */
    // TODO: Rename and change types and number of parameters
    public static SettingsMemberPasswordFragment newInstance(SettingsBaseFragment baseFragment, Bundle bundle) {
        SettingsMemberPasswordFragment fragment = new SettingsMemberPasswordFragment(baseFragment);
        fragment.setArguments(bundle);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
        }
        liveData = new ViewModelProvider(this).get(LiveCardPwdData.class);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentSettingsPwdMemberBinding.inflate(inflater, container, false);
        builDing = String.valueOf(SettingsHelper.get(SettingsHelper.ADMIN__BUILDING_NUMBER,""));

        Bundle args = getArguments();
        if (args != null) {
            unit = args.getString("unit", "");

        }


        recyclerAdapter = new SettingsMemberPasswordFragment.RecyclerAdapter();

        binding.recyclerView.setLayoutManager(new LinearLayoutManager(getContext(),
                LinearLayoutManager.VERTICAL, false));


        RecyclerAdapter.OnItemSelectedListener onItemSelectedCallback= new RecyclerAdapter.OnItemSelectedListener() {
            @Override
            public void itemSelected(RecyclerAdapter adapter, int position, LiveCardPwdData.Item item) {
//                Bundle bundle = new Bundle();
//                bundle.putString("building", item.building);
//                bundle.putString("unit", item.unit);
//                bundle.putString("cardNumber", item.cardNumber);
//                baseFragment.showPasswordAndRfCardSettingsView3(bundle);
            }

            @Override
            public void itemChecked(int position, LiveCardPwdData.Item item, boolean b) {
                liveData.setChecked(position, b);
            }
        };
        recyclerAdapter.setOnItemSelectedListener(onItemSelectedCallback);
        binding.recyclerView.setAdapter(recyclerAdapter);

        binding.unitNumber.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {

            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {

            }

            @Override
            public void afterTextChanged(Editable s) {
                if (runnable != null) {
                    handler.removeCallbacks(runnable);
                }

                // 새로운 runnable을 생성하고 3초 후에 실행되도록 예약합니다.
                runnable = new Runnable() {
                    @Override
                    public void run() {
                        unit = s.toString();
                        showPasswordAndRfCardSettingsView(unit);
                    }
                };
                handler.postDelayed(runnable, 2000); // 3000ms = 3초
            }
        });
        
        binding.delButton.setOnClickListener( v -> {
            UserQuestionDialog.build(" 선택 항목을 삭제하시겠습니까?\n" +
                            "선택한 항목은 모두 삭제 됩니다.",
                    "중단 하기", "삭제 하기",
                    (result -> {
                        if (result.equals("okay")) {
                            saveSettings();
                            //Log.d(TAG, "삭제를 시작합니다.");
                        }
                    })).show(getParentFragmentManager(), "question_dialog");

            settingsChanged = false;
        });

        binding.cardButton.setOnClickListener( v -> {
            Bundle bundle = new Bundle();
            bundle.putString("building",builDing);
            bundle.putString("unit", unit);
            bundle.putString("type","card");
            bundle.putString("cardNumber","NEW");
            baseFragment.showPasswordAndRfCardSettingsView4(bundle);
        });

        binding.pwdButton.setOnClickListener( v -> {
            Bundle bundle = new Bundle();
            bundle.putString("building",builDing);
            bundle.putString("unit", unit);
            bundle.putString("type","password");
            bundle.putString("cardNumber","NEW");
            baseFragment.showPasswordAndRfCardSettingsView3(bundle);
        });

        binding.unitNumber.setText(unit);
        //hideKeyboardOnFocus(binding.mainLayout);


        return binding.getRoot();
    }
    
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // 이전 observer 제거
        liveData.getAll().removeObservers(getViewLifecycleOwner());


        liveData.getAll().observe(getViewLifecycleOwner(), data -> {
            Log.d("LiveData", "Observer 호출됨, items 크기: " + data.size());
            if(recyclerAdapter.items.isEmpty()) {
                Log.d(TAG, "observe putItems called");
                recyclerAdapter.putItems(data);
            } else {
                for (SettingsMemberPasswordFragment.LiveCardPwdData.Item item : data) {
                    Log.d(TAG, "observe item.changed called" + item.changed);
                    if (item.changed) {
                        Log.d(TAG, "observe replaceItem called");
                        recyclerAdapter.replaceItem(item);
                    }
                }
            }
            liveData.resetChange();
        });

        installHideKeyboardOnTouch(requireView());
    };
    @Override
    public void onDestroy() {
        super.onDestroy();
        // 액티비티가 파괴될 때 handler의 콜백을 제거합니다.
        if (runnable != null) {
            handler.removeCallbacks(runnable);
        }
    }
    @Override
    public void onStart() {
        super.onStart();
        if(SystemInfo.isEmulator()) {
            Log.d(TAG, "live data called");
/*            liveData.clearData();
            liveData.putItem(new SettingsMemberPasswordFragment.LiveCardPwdData.Item(0,
                    "PASS", "5라인", "201동", "105호",
                    System.currentTimeMillis(), "", "11223344","password"));
            liveData.putItem(new SettingsMemberPasswordFragment.LiveCardPwdData.Item(1,
                    "RF", "5라인", "201동", "105호",
                    System.currentTimeMillis(), "", "1234567892","rf"));
            liveData.putItem(new SettingsMemberPasswordFragment.LiveCardPwdData.Item(2,
                    "RF", "5라인", "201동", "105호",
                    System.currentTimeMillis(), "", "1234567893","rf"));
            liveData.putItem(new SettingsMemberPasswordFragment.LiveCardPwdData.Item(3,
                    "RF", "5라인", "201동", "105호",
                    System.currentTimeMillis(), "", "1234567894","rf"));
            liveData.putItem(new SettingsMemberPasswordFragment.LiveCardPwdData.Item(4,
                    "RF", "5라인", "201동", "105호",
                    System.currentTimeMillis(), "", "1234567895","rf"));
            liveData.putItem(new SettingsMemberPasswordFragment.LiveCardPwdData.Item(5,
                    "RF", "5라인", "201동", "105호",
                    System.currentTimeMillis(), "", "1234567896","rf"));
            liveData.putItem(new SettingsMemberPasswordFragment.LiveCardPwdData.Item(6,
                    "RF", "5라인", "201동", "105호",
                    System.currentTimeMillis(), "", "1234567897","rf"));
             liveData.notifyUpdate();*/

        }

    }
    @Override
    public void onBackClick(SettingsBaseFragment parent) {
        hideKeyboardThen(() -> {
            if (settingsChanged) {
                UserQuestionDialog.build(" 설정을 중단하시겠습니까?\n" +
                                "작성된 내용은 모두 삭제 됩니다.",
                        "중단 하기", "계속 하기",
                        (result -> {
                            if (result.equals("cancel")) {
                                baseFragment.showSettingsMenuView();
                            }
                        })).show(getParentFragmentManager(), "question_dialog");
            } else {
                baseFragment.showPasswordAndRfCardSettingsView();
            }
        });
    }
    private void showPasswordAndRfCardSettingsView(String unit_nubmer) {
        Log.d(TAG, "리스트를 다시 그립니다. 호는" + unit_nubmer);
        liveData.getAll().setValue(new LinkedList<>());
        recyclerAdapter.putItems(new LinkedList<>());

        List<PasswordDBHelper.Item> pwdList = PasswordDBHelper.load(builDing, unit_nubmer);
        List<QrNumberDBHelper.Item> qrList = QrNumberDBHelper.load(builDing, unit_nubmer);
        List<RFCardDBHelper.Item> cardList = RFCardDBHelper.load(builDing, unit_nubmer);


        // 새 리스트 생성
        LinkedList<LiveCardPwdData.Item> newItems = new LinkedList<>();

        // 데이터 추가
        pwdList.forEach(pwd -> newItems.add(
                new LiveCardPwdData.Item(pwd.id, "password", "-",
                        pwd.building, pwd.unit, System.currentTimeMillis(),
                        "", pwd.password, "password"))
        );

        qrList.forEach(pwd -> newItems.add(
                new LiveCardPwdData.Item(pwd.id, "qrNumber", "-",
                        pwd.building, pwd.unit, System.currentTimeMillis(),
                        "", pwd.qrNumber, "qrNumber"))
        );

        cardList.forEach(card -> newItems.add(
                new LiveCardPwdData.Item(card.id, "password", "-",
                        card.building, card.unit, System.currentTimeMillis(),
                        "", card.cardNum, "rfcard"))
        );

        // LiveData에 한번에 설정
        liveData.getAll().setValue(newItems);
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
    private void installHideKeyboardOnTouch(@NonNull View root) {
        // 루트에도 붙이고(컨테이너일 수 있으니), 자식들에도 재귀로 붙임
        attachHideOnTouchIfNeeded(root);

        if (root instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) root;
            for (int i = 0; i < vg.getChildCount(); i++) {
                installHideKeyboardOnTouch(vg.getChildAt(i));
            }
        }
    }

    private void attachHideOnTouchIfNeeded(@NonNull View v) {
        // 입력창은 제외
        if (v instanceof EditText) return;

        v.setOnTouchListener((view, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                View current = requireActivity().getCurrentFocus();
                if (current instanceof EditText) {
                    // EditText 바깥 터치인지 체크(원하면 생략 가능)
                    Rect out = new Rect();
                    current.getGlobalVisibleRect(out);
                    int x = (int) event.getRawX();
                    int y = (int) event.getRawY();
                    if (!out.contains(x, y)) {
                        current.clearFocus();
                        InputMethodManager imm =
                                (InputMethodManager) requireContext().getSystemService(Context.INPUT_METHOD_SERVICE);
                        if (imm != null) {
                            imm.hideSoftInputFromWindow(current.getWindowToken(), 0);
                        }
                    }
                }
            }
            // false로 해야 스크롤/클릭 등이 정상 동작
            return false;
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
        Log.d(TAG, "삭제를 시작합니다.saveSettings");
        LinkedList<SettingsMemberPasswordFragment.LiveCardPwdData.Item> items = liveData.getAll().getValue();
        if(items != null) {
            // 삭제할 아이템들을 먼저 수집
            List<LiveCardPwdData.Item> itemsToRemove = new ArrayList<>();
            for(LiveCardPwdData.Item item : items) {
                if(item.checked) {
                    itemsToRemove.add(item);
                }
            }

            for(LiveCardPwdData.Item item : itemsToRemove) {
                int position = items.indexOf(item);
                if(position != -1) {
                    // DB에서 삭제
                    if(item.cardType.equals("password")) {
                        PasswordDBHelper.removeItem(item.id);
                    } else if (item.cardType.equals("rfcard")) {
                        RFCardDBHelper.removeItem(item.id);
                    } else if (item.cardType.equals("qrNumber")) {
                        QrNumberDBHelper.removeItem(item.id);
                    }

                    // LiveData에서 삭제
                    items.remove(item);

                    // RecyclerView에 알림
                    recyclerAdapter.items.remove(item);
                    recyclerAdapter.notifyItemRemoved(position);
                    recyclerAdapter.notifyItemRangeChanged(position, recyclerAdapter.getItemCount());
                }
            }

            // LiveData 업데이트
            liveData.getAll().setValue(items);
            /**
            for(int i=0; i<items.size(); i++) {
                //Log.d(TAG, "삭제를 시작합니다." + items.get(i).cardType);
                if(items.get(i).checked ) {
                    if(items.get(i).cardType.equals("password")) {
                        Logger.d(TAG, "비밀번호를 삭제합니다. " + items.get(i).id);
                        PasswordDBHelper.removeItem(items.get(i).id);
                        liveData.removeItem(items.get(i));
                        recyclerAdapter.notifyItemRemoved(i);
                    } else if (items.get(i).cardType.equals("rfcard")) {
                        Logger.d(TAG, "카드를 삭제합니다. " + items.get(i).id);
                        RFCardDBHelper.removeItem(items.get(i).id);
                        liveData.removeItem(items.get(i));
                        recyclerAdapter.notifyItemRemoved(i);
                    } else if (items.get(i).cardType.equals("qrNumber")) {
                        Logger.d(TAG, "QR를 삭제합니다. " + items.get(i).id);
                        QrNumberDBHelper.removeItem(items.get(i).id);
                        liveData.removeItem(items.get(i));
                        recyclerAdapter.notifyItemRemoved(i);
                    }
                    //liveData.notifyUpdate();
                }
            } */
        }

        callbackListener = this::onCallback;
        RestFulApiRequestHelper apiHelper = new RestFulApiRequestHelper(getContext(), (RestFulApiRequestHelper.OnApiCallResultListener) this::onCallback);
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                //IpConfigure ipConfigure = EthernetHelper.getIpConfiguration(getContext());
                //Toast.makeText(getContext(), ipConfigure.toString(), Toast.LENGTH_SHORT).show();
                if( (Boolean)SettingsHelper.get(SettingsHelper.ADMIN__ENABLE_NETWORK,false) ) {
                  //  apiHelper.sendRegistrationInfoToServer("managerPwd", callbackListener);
                } else {
                 //   apiHelper.sendRegistrationInfoDisk("managerPwd",callbackListener);
                }

            }
        }, 2000);


        settingsChanged = false;
    }

    public boolean isSettingsChanged() {
        return settingsChanged;
    }

    public void onCallback(JSONObject result) {
        //String result = object.toString();
        try {
            if (result.getString("result").equals("true")) {
                UserNotifyDialog.newInstance("관리자비밀번호 설정이 정상적으로\n" +
                        " 저장 되었습니다.").show(getParentFragmentManager(), "settings_done");
            } else  {
                UserNotifyDialog.newInstance("관리자비밀번호 설정이 로비에는 저장되었으나,\n" +
                        "서버에는 전송되지 않았습니다. 인터넷 연결 확인 후 다시 저장해 주세요").show(getParentFragmentManager(), "settings_fail");
            }
        } catch ( JSONException e) {
            throw new RuntimeException(e);
        }

    }

    public static class LiveCardPwdData extends ViewModel {

        public static class Item {
            public boolean changed;
            public boolean selected;
            public boolean checked;
            public long id;
            public String method;
            public String line;
            public String building;
            public String unit;
            public String cardType;
            public long date;
            public String snapshot;
            public String cardNumber;

            public Item(long id, String method, String line, String building,
                        String unit, long date, String snapshot,String cardNumber, String cardType) {
                this.id = id;
                this.method = method;
                this.line = line;
                this.building = building;
                this.unit = unit;
                this.date = date;
                this.snapshot = snapshot;
                this.changed = true;
                this.selected = false;
                this.checked = false;
                this.cardNumber = cardNumber;
                this.cardType = cardType;
            }
        }

        private final MutableLiveData<LinkedList<SettingsMemberPasswordFragment.LiveCardPwdData.Item>>
                liveData = new MutableLiveData<>();

        public LiveCardPwdData() {
            LinkedList<SettingsMemberPasswordFragment.LiveCardPwdData.Item> items = new LinkedList<>();
            liveData.setValue(items);
        }

        public void clearData() {
            LinkedList<SettingsMemberPasswordFragment.LiveCardPwdData.Item> items = liveData.getValue();
            if(items == null) return;
            items.clear();
            liveData.postValue(items);
        }

        public void putItem(SettingsMemberPasswordFragment.LiveCardPwdData.Item item) {
            LinkedList<SettingsMemberPasswordFragment.LiveCardPwdData.Item> items = liveData.getValue();
            if(items == null) {
                items = new LinkedList<>();
            }
            items.add(item);
        }

        public void pullAll(List<SettingsMemberPasswordFragment.LiveCardPwdData.Item> data) {
            LinkedList<SettingsMemberPasswordFragment.LiveCardPwdData.Item> items = liveData.getValue();
            if(items == null) {
                items = new LinkedList<>();
            }
            items.addAll(data);
            liveData.postValue(items);
        }

        public void notifyUpdate() {
            LinkedList<SettingsMemberPasswordFragment.LiveCardPwdData.Item> items = liveData.getValue();
            Log.d("LiveData", "현재 items: " + (items != null ? items.size() : "null"));
            if(items != null) {
                LinkedList<SettingsMemberPasswordFragment.LiveCardPwdData.Item> newItems =
                        new LinkedList<>(items);
                liveData.setValue(newItems);
                Log.d("LiveData", "setValue 호출됨");
            }
        }

        public SettingsMemberPasswordFragment.LiveCardPwdData.Item getItem(int position) {
            LinkedList<SettingsMemberPasswordFragment.LiveCardPwdData.Item> items = liveData.getValue();
            if(items != null && items.size() > position) {
                return items.get(position);
            }
            return null;
        }

        public int getCount() {
            LinkedList<SettingsMemberPasswordFragment.LiveCardPwdData.Item> items = liveData.getValue();
            if(items != null) return items.size();
            return 0;
        }

        public void removeItem(SettingsMemberPasswordFragment.LiveCardPwdData.Item item) {
            LinkedList<SettingsMemberPasswordFragment.LiveCardPwdData.Item> items = liveData.getValue();
            if(items != null) {
                items.remove(item);
                for(SettingsMemberPasswordFragment.LiveCardPwdData.Item m : items) {
                    m.changed = true;
                }
                liveData.postValue(items);
            }


        }

        public void resetChange() {
            LinkedList<SettingsMemberPasswordFragment.LiveCardPwdData.Item> items = liveData.getValue();
            if(items != null) {
                for(SettingsMemberPasswordFragment.LiveCardPwdData.Item item : items) {
                    item.changed = false;
                }
            }
        }

        public void setSelected(int index) {
            LinkedList<SettingsMemberPasswordFragment.LiveCardPwdData.Item> items = liveData.getValue();
            if(items != null) {
                for(int i=0; i<items.size(); i++) {
                    items.get(i).selected = (i == index);
                }
            }
        }

        public void setChecked(int index, boolean b ) {
            LinkedList<SettingsMemberPasswordFragment.LiveCardPwdData.Item> items = liveData.getValue();
            if(items != null) {
                for(int i=0; i<items.size(); i++) {
                    if( i == index ) items.get(i).checked = b;
                }
            }
        }

        public MutableLiveData<LinkedList<SettingsMemberPasswordFragment.LiveCardPwdData.Item>> getAll() {
            return liveData;
        }
    }

    private static class RecyclerAdapter extends RecyclerView.Adapter<SettingsMemberPasswordFragment.RecyclerAdapter.ViewHolder> {

        LinkedList<SettingsMemberPasswordFragment.LiveCardPwdData.Item> items = new LinkedList<>();
        public interface OnItemSelectedListener {
            void itemSelected(SettingsMemberPasswordFragment.RecyclerAdapter adapter, int position, SettingsMemberPasswordFragment.LiveCardPwdData.Item item);
            void itemChecked(int position, LiveCardPwdData.Item item, boolean b);

        }
        private SettingsMemberPasswordFragment.RecyclerAdapter.OnItemSelectedListener itemSelectedListener;
        public void setOnItemSelectedListener(SettingsMemberPasswordFragment.RecyclerAdapter.OnItemSelectedListener listener) {
            itemSelectedListener = listener;
        }

        @NonNull
        @Override
        public SettingsMemberPasswordFragment.RecyclerAdapter.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            Context context = parent.getContext();
            return new SettingsMemberPasswordFragment.RecyclerAdapter.ViewHolder(LayoutInflater.from(context)
                    .inflate(R.layout.layout_member_pwd_item_view, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull SettingsMemberPasswordFragment.RecyclerAdapter.ViewHolder holder,
                                     @SuppressLint("RecyclerView") int position) {
            holder.setViewItem(items.get(position));

            holder.binding.methodCheck.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {

                    Log.d(TAG, "onCheckedChange called" + isChecked);
                    //holder.binding.methodCheck.performClick();
                    if(itemSelectedListener != null) {
                        itemSelectedListener.itemChecked( position, items.get(position), isChecked);
                    }
                }
            });
            holder.binding.mainLayout.setOnClickListener( v -> {
                setItemSelected(position);
                setItemChecked(position);
                if(itemSelectedListener != null) {
                    itemSelectedListener.itemSelected(this, position, items.get(position));
                }

            });
        }

        public void putItems(LinkedList<SettingsMemberPasswordFragment.LiveCardPwdData.Item> items) {
            this.items.clear();
            this.items.addAll(items);
            Log.d("ManagerPasssword", "putItems called" + items.toString());
            notifyDataSetChanged();
        }

        public void setItemSelected(int position) {
            if(items != null) {
                for(int i=0; i<items.size(); i++) {
                    items.get(i).selected = (i == position);
                }
                notifyDataSetChanged();
            }
        }

        public void setItemChecked(int position) {
            if(items != null) {
                for(int i=0; i<items.size(); i++) {
                    if( i == position) {
                        items.get(i).checked = !items.get(i).checked;
                    }
                }
                notifyDataSetChanged();
            }
        }

        public void replaceItem(SettingsMemberPasswordFragment.LiveCardPwdData.Item item) {
            int index = this.items.indexOf(item);
            if(index >= 0) {
                this.items.set(index, item);
                notifyItemChanged(index, "replaced");
            } else {
                this.items.add(item);
                notifyItemInserted(this.items.size()-1);
            }
        }
        public List<SettingsMemberPasswordFragment.LiveCardPwdData.Item> getSelectedItems() {
            List<SettingsMemberPasswordFragment.LiveCardPwdData.Item> selectedItems = new ArrayList<>();
            for (SettingsMemberPasswordFragment.LiveCardPwdData.Item item : items) {
                if (item.checked) {
                    selectedItems.add(item);
                }
            }
            return selectedItems;
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        public static class ViewHolder extends RecyclerView.ViewHolder {
            public LayoutMemberPwdItemViewBinding binding;
            public int itemPosition;
            public ViewHolder(@NonNull View itemView) {
                super(itemView);
                binding = LayoutMemberPwdItemViewBinding.bind(itemView);
            }

            public void setViewItem(SettingsMemberPasswordFragment.LiveCardPwdData.Item item) {

                binding.methodCheck.setChecked(item.checked);
                binding.cardNumberText.setText(item.cardNumber);
                binding.cardTypeText.setText(item.cardType);
            }
        }
    }



}