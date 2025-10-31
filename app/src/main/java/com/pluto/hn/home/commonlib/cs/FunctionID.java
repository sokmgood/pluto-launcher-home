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


package com.pluto.hn.home.commonlib.cs;

public class FunctionID {
    /* PART 1 */
    /**
     * 6.1.1	로비폰 초기화 인증 요청
     */
    public static final String LOGIN_REQ = "LoginReq";
    /**
     * 6.2.1	최신 업그레이드 버전정보 요청
     * 6.2.3	업그레이드 실행 요청
     */
    public static final String APPLY_REQUEST = "ApplyRequest";

    public static final String APPLY_NOTI = "ApplyNoti";
    /**
     * 6.3.1	개별 설정정보 조회 요청
     * 6.3.2	개별 설정정보 조회 요청 결과(응답)
     */
    public static final String SPECIFIC_INFO_REQ = "SpecificInfoReq";
    /**
     * 6.3.3	개별 설정 요청
     * 6.3.4	개별 설정 요청 결과(응답)
     */
    public static final String SPECIFIC_INFO_SET = "SpecificInfoSetReq";
    /**
     * 6.4.1	기타옵션정보 요청
     * 6.4.2	기타옵션 정보 요청 결과(응답)
     */
    public static final String OPTION_INFO_REQ = "OptionInfoReq";
    /**
     * 6.5.1	기타옵션 정보 설정변경 요청
     * 6.5.2	기타옵션 정보 설정변경 요청 결과(응답)
     */
    public static final String OPTION_INFO_SET = "OptionInfoSet";
    /**
     * 6.6.1	공동현관 출입 사용자 정보(출입권한) 요청
     * 6.6.2	공동현관 출입 사용자 정보(출입권한) 요청 결과(응답)
     */
    public static final String LOBBY_IO_USER_REQ = "LobbyIOUserReq";

    public static final String LOBBY_IO_USER_REQ_CARD = "LobbyIOUserReq_Card";
    public static final String LOBBY_IO_USER_REQ_PWD = "LobbyIOUserReq_Pwd";
    /**
     * 6.7.1	공동현관 출입 사용자 정보(출입권한) 등록 /삭제 요청
     * 6.7.2	공동현관 출입 사용자 정보(출입권한) 등록 /삭제 요청 결과(응답)
     */
    public static final String LOBBY_IO_USER_SET = "LobbyIOUserSet";
    /**
     * 6.8.1	전화 환경 정보 요청
     * 6.8.2	전화 환경 정보 요청 결과(응답)
     */
    public static final String PHONE_CONFIG_REQ = "PhoneConfigInfoReq";
    /**
     * 6.9.1	전화 환경 설정 요청
     * 6.9.2	전화 환경 설정 요청 결과(응답)
     */
    public static final String PHONE_CONFIG_SET = "PhoneConfigSet";
    /**
     * 6.10.1	재시작 요청
     * 6.10.2	재시작 요청 결과(응답)
     */
    public static final String RESTART_REQ = "RestartReq";
    /**
     * 6.10.3	초기화 후 재시작 요청
     * 6.10.4	초기화 후 재시작 결과(응답)
     */
    public static final String RESET_REQ = "ResetReq";
    /**
     * 6.11	로비폰 재시작 통보
     */
    public static final String RESTART_NOTIFY = "RestartNoti";
    /**
     * 6.12.1	버전정보 요청
     * 6.12.2	버전정보 요청 결과(응답)
     */
    public static final String VERSION_INFO_REQ = "VersionInfoRequest";
    /**
     * 6.13.1	 화재 발생 알림 요청
     * 6.13.2	 화재 발생 알림 요청 결과(응답)
     */
    public static final String FIRE_ALARM_NOTIFY = "FireAlarmNoti";
    /**
     * 6.13.3	 화재 정상복귀 요청(화재상태  정상상태)
     * 6.13.4	 화재 정상복귀 요청 결과(응답)
     */
    public static final String FIRE_TO_NORMAL_REQ = "FireToNormalReq";
    /**
     * 6.14.1	 미수령 택배정보 요청
     * 6.14.2	 미수령 택배정보 요청 결과(응답)
     */
    public static final String UNRECEIVED_PARCEL_REQ = "UnreceivedParcelReq";
    /**
     * 6.14.3	 미수령 택배정보 동기화
     * 6.14.4	 미수령 택배정보 동기화 결과(응답)
     */
    public static final String UNRECEIVED_PARCEL_SYNC_REQ= "UnreceivedParcelSyncReq";
    /**
     * 6.15.1	 공동현관 방문자 통보
     * 6.15.2	 공동현관 방문자 통보 결과(응답
     */
    public static final String LOBBY_VISITOR_NOTIFY = "LobbyVisitorNoti";
    /**
     * 6.16.1	 공동현관 출입정보 통보
     * 6.16.2	 공동현관 출입정보 전송 결과(응답)
     */
    public static final String LOBBY_ENTRANCE_NOTIFY = "LobbyEntranceNoti";
    public static final String TIMESTAMP_REQ = "TimestampReq";


    /**
     * 6.16.3	 미전송 출입이력정보 전송
     * 6.16.4	 미전송 출입정보 전송 결과(응답)
     */
    public static final String LOBBY_ENTRANCE_LOG ="LobbyEntranceLog";

    /**
     * 6.10	날씨 정보 요청
     */
    public static final String WEATHER_INFO_REQ = "WeatherInfo";

    /**
     * lobby
     */
    public static final String LOGIN_LOBBY_REQ = "connect";

}
