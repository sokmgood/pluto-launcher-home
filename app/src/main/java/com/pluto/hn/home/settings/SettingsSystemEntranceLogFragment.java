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

import static com.google.android.material.internal.ViewUtils.hideKeyboard;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.DatePickerDialog;
import android.content.Context;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatEditText;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.DatePicker;

import com.pluto.hn.home.R;
import com.pluto.hn.home.commonlib.helper.EntranceLogHelper;
import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.commonlib.helper.TimeHelper;
import com.pluto.hn.home.commonlib.utils.SystemInfo;
import com.pluto.hn.home.databinding.FragmentSettingsSystemEntranceLogBinding;
import com.pluto.hn.home.databinding.LayoutEntranceLogItemViewBinding;

import java.util.Calendar;
import java.util.LinkedList;
import java.util.List;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link SettingsSystemEntranceLogFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class SettingsSystemEntranceLogFragment extends SettingsChildFragment {

    private FragmentSettingsSystemEntranceLogBinding binding;
    private LiveEntranceLogData liveData;
    private RecyclerAdapter recyclerAdapter;

    private int currentPage = 1;
    private static final int ITEMS_PER_PAGE = 1000;
    private static final int INITIAL_LOAD_SIZE = 20;
    private int currentOffset = 0;
    private boolean isLastPage = false;

    public SettingsSystemEntranceLogFragment(SettingsBaseFragment baseFragment) {
        // Required empty public constructor
        super(baseFragment);
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param args Parameter 1.
     * @return A new instance of fragment SettingsSystemEntranceLogFragment.
     */
    // TODO: Rename and change types and number of parameters
    public static SettingsSystemEntranceLogFragment newInstance(SettingsBaseFragment baseFragment, Bundle args) {
        SettingsSystemEntranceLogFragment fragment = new SettingsSystemEntranceLogFragment(baseFragment);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
        }
    }

    @SuppressLint("SetTextI18n")
    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        binding = FragmentSettingsSystemEntranceLogBinding.inflate(inflater, container, false);
        recyclerAdapter = new RecyclerAdapter();
        liveData = new ViewModelProvider(this).get(LiveEntranceLogData.class);
        liveData.getAll().observe(getViewLifecycleOwner(), data -> {
//            if(recyclerAdapter.items.isEmpty()) {
//                recyclerAdapter.putItems(data);
//            } else {
//                for (LiveEntranceLogData.Item item : data) {
//                    if (item.changed) {
//                        recyclerAdapter.replaceItem(item);
//                    }
//                }
//            }
//            liveData.resetChange();
            if (data == null) {
                recyclerAdapter.putItems(new LinkedList<>());  // 빈 리스트
            } else {
                recyclerAdapter.putItems(new LinkedList<>(data)); // 항상 전체 교체
            }
        });
        binding.recyclerView.setLayoutManager(new LinearLayoutManager(getContext(),
                LinearLayoutManager.VERTICAL, false));
        binding.recyclerView.setAdapter(recyclerAdapter);
        recyclerAdapter.setOnItemSelectedListener( (r, position, item) -> {
            EntranceLogDialog dialog = EntranceLogDialog.newInstance(item);
            dialog.show(getParentFragmentManager(), "entrance_log_dialog");
        });

        recyclerAdapter.setOnLoadMoreListener(() -> {
            if (!recyclerAdapter.isLoading && !isLastPage) {
                loadMoreItems();
            }
        });
        String building = (String) SettingsHelper.get(SettingsHelper.ADMIN__BUILDING_NUMBER, SettingsHelper.DEFAULT_APTBUILDING);
        binding.addressDong.setText(building);

        binding.startingDate.setOnClickListener( v -> {

            String monthDate = binding.startingDate.getText().toString();

            // "." 기준으로 분리
            String[] parts = monthDate.split("\\.");
            int pYear = Integer.parseInt(parts[0]);
            int pMonth = Integer.parseInt(parts[1]); // 1부터 시작하는 월 (예: 5월)
            int pDay = Integer.parseInt(parts[2]);

            DatePickerDialog datePickerDialog = new DatePickerDialog(getActivity(),
                    new DatePickerDialog.OnDateSetListener() {
                        public void onDateSet(DatePicker datePicker, int year, int month, int day) {
                            month = month + 1;
                            String date = year + "." + month + "." + day;
                            binding.startingDate.setText(date);
                        }
                    }, pYear, pMonth, pDay);
            datePickerDialog.show();
        });

        binding.endingDate.setOnClickListener( v -> {
            String monthDate = binding.endingDate.getText().toString();

            // "." 기준으로 분리
            String[] parts = monthDate.split("\\.");
            int pYear = Integer.parseInt(parts[0]);
            int pMonth = Integer.parseInt(parts[1]); // 1부터 시작하는 월 (예: 5월)
            int pDay = Integer.parseInt(parts[2]);

            DatePickerDialog datePickerDialog = new DatePickerDialog(getActivity(),
                    new DatePickerDialog.OnDateSetListener() {
                        public void onDateSet(DatePicker datePicker, int year, int month, int day) {
                            month = month + 1;
                            String date = year + "." + month + "." + day;
                            binding.endingDate.setText(date);
                        }
                    }, pYear, pMonth, pDay);
            datePickerDialog.show();
        });

        binding.searchButton.setOnClickListener( v -> {
            liveData.clearData();
            liveData.notifyUpdate();
            currentOffset = 0;
            loadMoreItems();
        });

        binding.addressDong.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                if (!hasFocus) {
                    hideKeyboard(binding.addressInput);
                }
            }
        });
        binding.addressInput.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                if (!hasFocus) {
                    hideKeyboard(binding.addressInput);
                }
            }
        });


        return binding.getRoot();
    }

    private void hideKeyboard(AppCompatEditText editText) {
        Activity activity = getActivity();
        if (activity != null && editText != null) {
            InputMethodManager imm = (InputMethodManager) activity
                    .getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.hideSoftInputFromWindow(editText.getWindowToken(), 0);
                editText.clearFocus();
            }
        }
    }
    private static String[] parseDongHo(String dongho) {
        if (dongho == null) return new String[]{"",""};
        String[] p = dongho.split("&", 2);
        String dong = p.length > 0 ? p[0].trim() : "";
        String ho   = p.length > 1 ? p[1].trim() : "";
        return new String[]{dong, ho};
    }
    private void loadMoreItems() {
        recyclerAdapter.setLoading(true);

        String dong = binding.addressDong.getText().toString().trim();
        String ho   = binding.addressInput.getText().toString().trim();

        if (dong.isEmpty() || ho.isEmpty()) {
            recyclerAdapter.setLoading(false); // ← 검증 실패 시 로딩 해제
            UserNotifyDialog.newInstance("동 과 호를 입력 하여 주세요")
                    .show(getParentFragmentManager(), "settings_done");
            return;
        }

        String dongho = dong + "&" + ho;

        // 메인 스레드에서 실행 보장
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            List<EntranceLogHelper.Item> raw = EntranceLogHelper.loadPasing(
                    currentOffset, ITEMS_PER_PAGE, dongho);

            // 배치로 변환 후 한 번에 LiveData 교체
            List<LiveEntranceLogData.Item> cur  = liveData.liveData.getValue();
            if (cur == null) cur = new LinkedList<>();
            LinkedList<LiveEntranceLogData.Item> next = new LinkedList<>(cur);

            for (EntranceLogHelper.Item it : raw) {
                String[] dh = parseDongHo(it.dongho);
                next.add(new LiveEntranceLogData.Item(
                        it.id,
                        it.lobbyIOUserType,
                        "라인",
                        dh[0],                 // dong
                        dh[1],                 // ho
                        System.currentTimeMillis(),
                        ""
                ));
                Log.d("TAG", "dongho=" + it.dongho + " -> " + dh[0] + "/" + dh[1]);
            }

            // ★ 여기서 한 번만 setValue/postValue (UI 스레드면 setValue)
            liveData.liveData.setValue(next);

            currentOffset += ITEMS_PER_PAGE;

            // 마지막 페이지 체크
            int totalCount = EntranceLogHelper.getCount(getContext().getContentResolver());
            isLastPage = currentOffset >= totalCount;

            recyclerAdapter.setLoading(false);
            currentPage++;

            if (recyclerAdapter.getItemCount() >= 50) {
                isLastPage = true;
            }
        }, 1000);
    }
    private void loadMoreItems2() {
        recyclerAdapter.setLoading(true);
        String dong = binding.addressDong.getText().toString().trim();
        String ho = binding.addressInput.getText().toString().trim();
        String dongho = dong +"&" + ho;

        if( dong.equals("") || ho.equals("")) {
            UserNotifyDialog.newInstance("동 과 호를 입력 하여 주세요").show(getParentFragmentManager(), "settings_done");
            return;
        }

        // 실제 구현시에는 API 호출이나 DB 쿼리로 대체
        new Handler().postDelayed(() -> {

            List<EntranceLogHelper.Item> moreItems = EntranceLogHelper.loadPasing(currentOffset, ITEMS_PER_PAGE, dongho);
            moreItems.forEach( item ->
                    liveData.putItem(new LiveEntranceLogData.Item(item.id,
                            item.lobbyIOUserType,
                            "라인",
                            item.dongho.split("&")[0],
                            item.dongho.split("&")[0],
                            System.currentTimeMillis(),
                            ""))
            );


            currentOffset += ITEMS_PER_PAGE;

            // 마지막 페이지 체크
            int totalCount = EntranceLogHelper.getCount(getContext().getContentResolver());
            if (currentOffset >= totalCount) {
                isLastPage = true;
            }

            recyclerAdapter.setLoading(false);
            currentPage++;

            // 예시: 총 50개 이상 로드되면 마지막 페이지로 설정l
            if (recyclerAdapter.getItemCount() >= 50) {
                isLastPage = true;
            }
        }, 1000); // 시뮬레이션을 위한 딜레이
        liveData.notifyUpdate();

    }
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Calendar calendar = Calendar.getInstance();
        int pYear = calendar.get(Calendar.YEAR);
        int pMonth = calendar.get(Calendar.MONTH); // 0부터 시작 (0 = 1월)
        int pDay = calendar.get(Calendar.DAY_OF_MONTH);
        String oneMonth = pYear + "." + (pMonth + 1) + "." + pDay;
        binding.endingDate.setText(oneMonth);

        calendar.add(Calendar.DATE, -1);
        pYear = calendar.get(Calendar.YEAR);
        pMonth = calendar.get(Calendar.MONTH); // 0부터 시작 (0 = 1월)
        pDay = calendar.get(Calendar.DAY_OF_MONTH);
        String oneMonthAgo = pYear + "." + (pMonth + 1) + "." + pDay;
        binding.startingDate.setText(oneMonthAgo);

    }
    @Override
    public void onStart() {
        super.onStart();
        if(SystemInfo.isEmulator()) {
//
//            liveData.putItem(new LiveEntranceLogData.Item(1, "블루투스", "5라인", "201동", "105호", System.currentTimeMillis(), ""));
//            liveData.putItem(new LiveEntranceLogData.Item(2, "QR", "2라인", "201동", "402호", System.currentTimeMillis(), ""));
//            liveData.putItem(new LiveEntranceLogData.Item(3, "출입카드", "4라인", "202동", "1204호", System.currentTimeMillis(), ""));
//            liveData.putItem(new LiveEntranceLogData.Item(4, "비밀번호", "5라인", "201동", "905호", System.currentTimeMillis(), ""));
//            liveData.putItem(new LiveEntranceLogData.Item(5, "비밀번호", "5라인", "201동", "505호", System.currentTimeMillis(), ""));
//            liveData.putItem(new LiveEntranceLogData.Item(6, "QR", "5라인", "201동", "1505호", System.currentTimeMillis(), ""));
//            liveData.notifyUpdate();
              //loadMoreItems();
        }
    }

    @Override
    public void onBackClick(SettingsBaseFragment parent) {
        hideKeyboardThen(() -> {
            baseFragment.showSystemSettingsView(true);
        });
    }

    // must be public (all the time)
    public static class LiveEntranceLogData extends ViewModel {

        public static class Item {
            public boolean changed;
            public boolean selected;
            public long id;
            public String method;
            public String line;
            public String building;
            public String unit;
            public long date;
            public String snapshot;

            public Item(long id, String method, String line, String building, String unit, long date, String snapshot) {
                this.id = id;
                this.method = method;
                this.line = line;
                this.building = building;
                this.unit = unit;
                this.date = date;
                this.snapshot = snapshot;
                this.changed = true;
                this.selected = false;
            }
        }

        private final MutableLiveData<LinkedList<Item>> liveData = new MutableLiveData<>();

        public LiveEntranceLogData() {
            LinkedList<Item> items = new LinkedList<>();
            liveData.setValue(items);
        }

        public void clearData() {
//            LinkedList<Item> items = liveData.getValue();
//            if(items == null) return;
//            items.clear();
//            liveData.postValue(items);
            liveData.setValue(new LinkedList<>());  // BG 스레드라면 postValue

        }

        public void putItem(Item item) {
//            LinkedList<Item> items = liveData.getValue();
//            if(items == null) {
//                items = new LinkedList<>();
//            }
//            items.add(item);
            List<Item> cur = liveData.getValue();
            if (cur == null) cur = new LinkedList<>();

            // 반드시 새 리스트로 복사 → 교체
            LinkedList<Item> next = new LinkedList<>(cur);
            Log.d("TAG", "add item " + item.building);
            next.add(item);

        }

        public void pullAll(List<Item> data) {
            LinkedList<Item> items = liveData.getValue();
            if(items == null) {
                items = new LinkedList<>();
            }
            items.addAll(data);
            liveData.postValue(items);
        }

        public void notifyUpdate() {
//            LinkedList<Item> items = liveData.getValue();
//            if(items != null) {
//                liveData.postValue(items);
//            }
            List<Item> items = liveData.getValue();
            if (items == null) return;

            // 새 인스턴스로 복사 → 참조가 달라지므로 옵저버가 무조건 반응
            LinkedList<Item> next = new LinkedList<>(items);
            liveData.postValue(next);
        }

        public Item getItem(int position) {
            LinkedList<Item> items = liveData.getValue();
            if(items != null && items.size() > position) {
                return items.get(position);
            }
            return null;
        }

        public int getCount() {
            LinkedList<Item> items = liveData.getValue();
            if(items != null) return items.size();
            return 0;
        }

        public void removeItem(Item item) {
            LinkedList<Item> items = liveData.getValue();
            if(items != null) {
                items.remove(item);
                for(Item m : items) {
                    m.changed = true;
                }
                liveData.postValue(items);
            }
        }

        public void resetChange() {
            LinkedList<Item> items = liveData.getValue();
            if(items != null) {
                for(Item item : items) {
                    item.changed = false;
                }
            }
        }

        public void setSelected(int index) {
            LinkedList<Item> items = liveData.getValue();
            if(items != null) {
                for(int i=0; i<items.size(); i++) {
                    items.get(i).selected = (i == index);
                }
            }
        }

        public MutableLiveData<LinkedList<Item>> getAll() {
            return liveData;
        }
    }

    private static class RecyclerAdapter extends RecyclerView.Adapter<RecyclerAdapter.ViewHolder> {

        LinkedList<LiveEntranceLogData.Item> items = new LinkedList<>();
        private boolean isLoading = false;
        public interface OnItemSelectedListener {
            void itemSelected(RecyclerAdapter adapter, int position, LiveEntranceLogData.Item item);
        }
        private OnItemSelectedListener itemSelectedListener;
        public void setOnItemSelectedListener(OnItemSelectedListener listener) {
            itemSelectedListener = listener;
        }
        private OnLoadMoreListener loadMoreListener;
        public void setOnLoadMoreListener(OnLoadMoreListener listener) {
            this.loadMoreListener = listener;
        }

        public interface OnLoadMoreListener {
            void onLoadMore();
        }
        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            Context context = parent.getContext();
            return new ViewHolder(LayoutInflater.from(context)
                    .inflate(R.layout.layout_entrance_log_item_view, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            holder.setViewItem(items.get(position));
            holder.binding.mainLayout.setOnClickListener( v -> {
                setItemSelected(position);
                if(itemSelectedListener != null) {
                    itemSelectedListener.itemSelected(this, position, items.get(position));
                }
            });

            // 마지막 아이템에 도달하면 더 로드
            if (position == items.size() - 1 && !isLoading && loadMoreListener != null) {
                loadMoreListener.onLoadMore();
            }
        }

        public void putItems(LinkedList<LiveEntranceLogData.Item> items) {
            this.items.clear();
            this.items.addAll(items);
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

        public void replaceItem(LiveEntranceLogData.Item item) {
            int index = this.items.indexOf(item);
            if(index >= 0) {
                this.items.set(index, item);
                notifyItemChanged(index, "replaced");
            } else {
                this.items.add(item);
                notifyItemInserted(this.items.size()-1);
            }
        }

        @Override
        public int getItemCount() {
            return items.size();
        }
        public void setLoading(boolean loading) {
            isLoading = loading;
        }
        public static class ViewHolder extends RecyclerView.ViewHolder {
            public LayoutEntranceLogItemViewBinding binding;
            public int itemPosition;
            public ViewHolder(@NonNull View itemView) {
                super(itemView);
                binding = LayoutEntranceLogItemViewBinding.bind(itemView);
            }

            public void setViewItem(LiveEntranceLogData.Item item) {
                binding.methodText.setText(item.method);
                binding.addressText.setText(item.unit);
                binding.dateText.setText(TimeHelper.timeInMillisToString(item.date, "yy-MM-dd"));
                binding.mainLayout.setSelected(item.selected);
            }
        }
    }
}