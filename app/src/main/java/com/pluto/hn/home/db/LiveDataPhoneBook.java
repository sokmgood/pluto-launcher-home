/*
 * Copyright (c) 2022-2024 PLUTO.CO,LTD. All rights reserved.
 *
 * This source code is protected by Republic of Korea and International copyright laws.
 * Reproduction and distribution of the source code without written permission of
 * the person who wro is prohibited.
 *
 * 본 소스는 대한민국 저작권 법에 의해 보호를 받는 저작물 이므로
 * 저작권자의 허락 없이 무단 전재와 무단 복제를 엄금 합니다.
 *
 */


package com.pluto.hn.home.db;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

public class LiveDataPhoneBook extends ViewModel {

    public static final int ManageOfficeType = 0;
    public static final int GuardPhoneType = 1;
    
    public static class Item {
        public boolean selected;
        public boolean changed;
        public long id;
        public int type;
        public String ipAddress;
        public String port;
        public String building;
        public String unit;

        public Item() {
            this.selected = false;
            this.changed = true;
        }
    }

    private final MutableLiveData<LinkedList<Item>> liveData = new MutableLiveData<>();

    public LiveDataPhoneBook() {
        LinkedList<Item> items = new LinkedList<>();
        liveData.setValue(items);
    }

    public void clearData() {
        LinkedList<Item> items = liveData.getValue();
        if(items == null) return;
        items.clear();
        liveData.postValue(items);
    }

    public void putItem(Item item) {
        LinkedList<Item> items = liveData.getValue();
        if(items == null) {
            items = new LinkedList<>();
        }
        items.add(item);
        liveData.postValue(items);
    }
    
    public void pullAll(List<Item> data) {
        LinkedList<Item> items = liveData.getValue();
        if(items == null) {
            items = new LinkedList<>();
        }
        items.addAll(data);
        liveData.postValue(items);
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


    public void checkAllItems() {
        LinkedList<Item> items = liveData.getValue();
        if(items == null) return;
        for(Item item : items) {
            item.selected = true;
            item.changed = true;
        }
        liveData.postValue(items);
    }

    public void unCheckAllItems() {
        LinkedList<Item> items = liveData.getValue();
        if(items == null) return;
        for(Item item : items) {
            item.selected = false;
            item.changed = true;
        }
        liveData.postValue(items);
    }

    public boolean isAllSelected() {
        LinkedList<Item> items = liveData.getValue();
        if(items != null && items.size() > 0) {
            for(Item item : items) {
                if(!item.selected) return false;
            }
            return true;
        }
        return false;
    }

    public List<Integer> getSelectedIndices() {
        List<Integer> indices = new ArrayList<>();
        LinkedList<Item> items = liveData.getValue();
        if(items != null) {
            int index = 0;
            for(Item item : items) {
                if(item.selected)
                    indices.add(index);
                index++;
            }
        }
        return indices;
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

    public boolean isSelected(int position) {
        LinkedList<Item> items = liveData.getValue();
        if(items != null && position < items.size()) {
            return items.get(position).selected;
        }
        return false;
    }

    public void setSelected(int position, boolean selected) {
        LinkedList<Item> items = liveData.getValue();
        if(items != null && position < items.size()) {
            items.get(position).selected = selected;
            items.get(position).changed = true;
            liveData.postValue(items);
        }
    }

    public List<Integer> getChangedIndices() {
        int index = 0;
        List<Integer> indices = new ArrayList<>();
        LinkedList<Item> items = liveData.getValue();
        if(items != null) {
            for(Item item : items) {
                if(item.changed) indices.add(index);
                index++;
            }
        }
        return indices;
    }

    public void resetChange() {
        LinkedList<Item> items = liveData.getValue();
        if(items != null) {
            for(Item item : items) {
                item.changed = false;
            }
        }
    }

    public MutableLiveData<LinkedList<Item>> getAll() {
        return liveData;
    }
}
