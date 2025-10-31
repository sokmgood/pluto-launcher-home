/*
 * Copyright (c) 2025 PLUTO.CO,LTD. All rights reserved.
 *
 * This source code is protected by Republic of Korea and International copyright laws.
 * Reproduction and distribution of the source code without written permission of
 * PLUTO. CO, LTD. is prohibited.
 *
 * 본 소스는 대한민국 저작권 법에 의해 보호를 받는 저작물 이므로
 * PLUTO. CO, LTD.의 허락 없이 무단 전재와 무단 복제를 엄금 합니다.
 *
 */

package com.pluto.hn.home.commonlib.model;

import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.commonlib.utils.Logger;

import org.json.JSONException;
import org.json.JSONObject;

public class BleData {
    public String initValue = "0";
    public String aptCode = "0000";
    public String building = "0000";
    public String line1 = "0000";
    public String line2 = "0000";
    public String bleId = "0000";

    public String senSorSensivity ="00";
    public String senSorDistance = "00";
    public String senSorBrightness = "00";

    public String F1 = "00";
    public String F2 = "00";

    public String macAddress = "000000";

    /**
     * 모든 필드를 초기화하는 메서드
     * @param aptCode 아파트 코드
     * @param building 건물 정보
     * @param line1 라인1 정보
     * @param line2 라인2 정보
     * @param bleId BLE ID
     * @param senSorSensivity 센서 감도
     * @param senSorDistance 센서 거리
     * @param senSorBrightness 센서 밝기
     * @param F1 F1 값
     * @param F2 F2 값
     */
    public void initialize(
            String aptCode,
            String building,
            String line1,
            String line2,
            String bleId,
            String senSorSensivity,
            String senSorDistance,
            String senSorBrightness,
            String F1,
            String F2,
            String macAddress
    ) {
        this.aptCode = aptCode;
        this.building = building;
        this.line1 = line1;
        this.line2 = line2;
        this.bleId = bleId;
        this.senSorSensivity = senSorSensivity;
        this.senSorDistance = senSorDistance;
        this.senSorBrightness = senSorBrightness;
        this.F1 = F1;
        this.F2 = F2;
        this.macAddress = macAddress;
    }

    /**
     * 모든 필드를 기본값으로 초기화하는 메서드
     */
    public void reset(String initValue) {
        if( initValue == "0") {
            this.initValue = "0";
        } else {
            this.initValue = "1";
            this.aptCode = "0000";
            this.building = "0000";
            this.line1 = "0000";
            this.line2 = "0000";
            this.bleId = "0000";
            this.senSorSensivity = "00";
            this.senSorDistance = "00";
            this.senSorBrightness = "00";
            this.F1 = "00";
            this.F2 = "00";
            this.macAddress = "000000";
        }
    }
    public void initValue(String initValue) {
        this.initValue = initValue;
    }

    public JSONObject toJsonObjectForBleSettings() {
        JSONObject json = new JSONObject();
        try {
            json.put("serialCode", (String) SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE,"0000"));
            json.put("builCode", this.aptCode);
            json.put("builDong", this.building);
            json.put("productNumber", this.bleId);
            json.put("startLine", this.line1);
            json.put("endLine", (this.line2 == null || this.line2.isEmpty()) ? "0000" : this.line2);

            int sensitivity = parseIntOrDefault(this.senSorSensivity, 0, 0, 14);
            json.put("sensitivityLevel", sensitivity);

            int maxRange = parseIntOrDefault(this.senSorDistance, 0, 0, 3);
            json.put("sensorMaxRange", maxRange);

            json.put("btMacAddress", this.macAddress);
            json.put("firmwareVersion", this.F1);
            json.put("slaveFirmwareVersion", this.F2);

        } catch (JSONException e) {
            e.printStackTrace();
        }

        return json;
    }
    private int parseIntOrDefault(String value, int defaultValue, int min, int max) {
        try {
            int parsed = Integer.parseInt(value);
            if (parsed < min || parsed > max) return defaultValue;
            return parsed;
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    public static BleData parsetHexStringToBleData(String hexString) {

        hexString = hexString.substring(6);
        Logger.d("BLeData", "hexString = " + hexString);
        // 콤마로 분리
        String[] hexValues = hexString.split(",");

        // 결과 저장할 BleData 객체 생성
        BleData bleData = new BleData();

        // aptCode (인덱스 0-1)
        bleData.aptCode = (String)SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,"0000");

        // building (인덱스 2-3)
        bleData.building = String.format("%02X%02X",
                Integer.parseInt(hexValues[2], 16),
                Integer.parseInt(hexValues[3], 16));

        // line1 (인덱스 4-5)
        bleData.line1 = String.format("%02X%02X",
                Integer.parseInt(hexValues[4], 16),
                Integer.parseInt(hexValues[5], 16));

        // line2 (인덱스 6-7)
        bleData.line2 = String.format("%02X%02X",
                Integer.parseInt(hexValues[6], 16),
                Integer.parseInt(hexValues[7], 16));

        // bleId (인덱스 8-9)
        bleData.bleId = String.format("%02X%02X",
                Integer.parseInt(hexValues[8], 16),
                Integer.parseInt(hexValues[9], 16));

        // senSorSensivity (인덱스 10) - 정수로 변환
        int sensivity = Integer.parseInt(hexValues[10], 16);
        bleData.senSorSensivity = String.valueOf(sensivity);

        // senSorDistance (인덱스 11) - 정수로 변환
        int distance = Integer.parseInt(hexValues[11], 16);
        bleData.senSorDistance = String.valueOf(distance);

        // F1 (인덱스 13)
        bleData.F1 = String.format("%02X",
                Integer.parseInt(hexValues[12], 16));

        // F2 (인덱스 14)
        bleData.F2 = String.format("%02X",
                Integer.parseInt(hexValues[13], 16));

        // F2 (인덱스 14)
        bleData.macAddress = String.format("%02X%02X%02X%02X%02X%02X",
                Integer.parseInt(hexValues[14], 16),
                Integer.parseInt(hexValues[15], 16),
                Integer.parseInt(hexValues[16], 16),
                Integer.parseInt(hexValues[17], 16),
                Integer.parseInt(hexValues[18], 16),
                Integer.parseInt(hexValues[19], 16));
        return bleData;
    }
}
