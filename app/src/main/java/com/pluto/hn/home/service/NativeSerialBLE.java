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


package com.pluto.hn.home.service;

import android.util.Log;

import com.pluto.hn.home.commonlib.model.BleData;

public class NativeSerialBLE {

    public static native long new_SerialBLE(String uart);

    public static native void delete_SerialBLE(long ptr);

    public static native boolean open_SerialBLE(long ptr);

    public static native boolean activate_SerialBLE(long ptr);

    public static native String readOnce_SerialBLE(long ptr, int delay);

    public static native boolean doorOpen_from_BLE(String authenType, String authSignal, String cardNumber);

    public static native String[] state_from_BLE();

    public static native boolean alive_from_BLE();

    public static native boolean alive_from_LOBBY(long ptr);

    public static native boolean is_SerialBLEOpen(long ptr);
    
    public static native boolean sendMessage(long ptr, byte[] data, String command);
    protected long cPtr = 0;

    protected static long getCPtr(NativeSerialBLE obj) {
        return (obj == null) ? 0 : obj.cPtr;
    }

    @Override
    protected void finalize() throws Throwable {
        super.finalize();
    }

    public NativeSerialBLE(String uart) {
        this.cPtr = new_SerialBLE(uart);
    }


    public boolean openDevice() {
        if(cPtr != 0)
            return open_SerialBLE(cPtr);
        return false;
    }

    public boolean activateDevice() {
        if(cPtr != 0)
            return activate_SerialBLE(cPtr);
        return false;
    }


    public void delete() {
        if(cPtr != 0) {
            delete_SerialBLE(cPtr);
        }
        cPtr = 0;
    }

    public String readDevice(int delay) {
        if(cPtr != 0)
            return readOnce_SerialBLE(cPtr, delay);
        return "";
    }

    public boolean doorOpen_fromBLE(String authenType, String authSignal, String cardNumber) {
        if(cPtr != 0)
            return doorOpen_from_BLE(authenType, authSignal, cardNumber);
        return false;
    }

    public String[] state_fromBLE() {
        if(cPtr != 0)
            return state_from_BLE();
        return null;
    }

    public boolean alive_fromBLE() {
        if(cPtr != 0)
            return alive_from_BLE();
        return false;
    }

    public void alive_fromLOBBY() {
        if(cPtr != 0) {
            alive_from_LOBBY(cPtr);
        }
    }

    public boolean isOpen() {
        if(cPtr != 0)
            return is_SerialBLEOpen(cPtr);
        return false;
    }

    public void sendMessage(BleData data, String command) {
        if(cPtr != 0) {
            //BleData 파싱하여 byte 로 전달
            byte[] byteData = convertBleDataToHexBytes(data);
            StringBuilder sb = new StringBuilder();
            for (byte b : byteData) {
                sb.append(String.format("%02X ", b)); // 각 byte를 두 자리 16진수로 출력
            }
            Log.d("NativeSerialBLE", "BLE Send Data: " + sb.toString());
            sendMessage(cPtr, byteData, command);
        }
    }

    public byte[] convertBleDataToHexBytes(BleData bleData) {
        Log.d("NativeSerialBLE", "initValue:" + bleData.initValue);
        if ( bleData.initValue.equals("0")) {
            byte[] result = new byte[1];
            result[0] = 0x30;
            return result;
        } else {
            // 20바이트 배열 선언
            byte[] result = new byte[20];

            // aptCode 처리 (앞 2자리, 뒤 2자리)
            String aptCodeFirst = bleData.aptCode.substring(0, 2);
            String aptCodeSecond = bleData.aptCode.substring(2, 4);
            result[0] = (byte) Integer.parseInt(aptCodeFirst, 16);
            result[1] = (byte) Integer.parseInt(aptCodeSecond, 16);

            // building 처리 (앞 2자리, 뒤 2자리)
            String buildingFirst = bleData.building.substring(0, 2);
            String buildingSecond = bleData.building.substring(2, 4);
            result[2] = (byte) Integer.parseInt(buildingFirst, 16);
            result[3] = (byte) Integer.parseInt(buildingSecond, 16);

            // line1 처리 (앞 2자리, 뒤 2자리)
            String line1First = bleData.line1.substring(0, 2);
            String line1Second = bleData.line1.substring(2, 4);
            result[4] = (byte) Integer.parseInt(line1First, 16);
            result[5] = (byte) Integer.parseInt(line1Second, 16);

            // line2 처리 (앞 2자리, 뒤 2자리)
            String line2First = bleData.line2.substring(0, 2);
            String line2Second = bleData.line2.substring(2, 4);
            result[6] = (byte) Integer.parseInt(line2First, 16);
            result[7] = (byte) Integer.parseInt(line2Second, 16);

            // bleId 처리 (앞 2자리, 뒤 2자리)
            String bleIdFirst = bleData.bleId.substring(0, 2);
            String bleIdSecond = bleData.bleId.substring(2, 4);
            result[8] = (byte) Integer.parseInt(bleIdFirst, 16);
            result[9] = (byte) Integer.parseInt(bleIdSecond, 16);

            // senSorSensivity 처리 (hexcode 변환)
            result[10] = (byte) Integer.parseInt(bleData.senSorSensivity);

            // senSorDistance 처리 (hexcode 변환)
            result[11] = (byte) Integer.parseInt(bleData.senSorDistance);

            // senSorBrightness 처리 (hexcode 변환)
            result[12] = (byte) Integer.parseInt(bleData.senSorBrightness);

            // F1 처리 (hexcode 변환)
            result[13] = (byte) Integer.parseInt(bleData.F1, 16);

            // F2 처리 (hexcode 변환)
            result[14] = (byte) Integer.parseInt(bleData.F2, 16);

            // 나머지 바이트는 0으로 초기화
            for (int i = 15; i < 20; i++) {
                result[i] = 0x00;
            }

            return result;
        }

    }
}
