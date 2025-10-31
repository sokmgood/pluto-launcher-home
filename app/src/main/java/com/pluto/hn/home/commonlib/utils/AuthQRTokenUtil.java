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

package com.pluto.hn.home.commonlib.utils;

import android.os.Parcel;
import android.os.Parcelable;
import android.util.Log;

import com.pluto.hn.home.commonlib.gui.CertifyCommonDialog;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.Objects;

public class AuthQRTokenUtil {
    private final static String TAG = CertifyCommonDialog.class.getSimpleName();
    // ===== AES-256-GCM 설정 =====
    private static final int NONCE_LEN = 12;        // 96-bit
    private static final int TAG_LEN_BITS = 128;    // 16B
    private static final ZoneId ZONE_SEOUL = ZoneId.of("Asia/Seoul");
    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // ===== 결과 객체 =====
    public static final class AuthInfo implements Parcelable {
        public final String apartmentCode;  // 아파트 코드
        public final String dong;           // 동
        public final String ho;             // 호
        public final LocalDateTime start;   // 인증 시작 시각 (Asia/Seoul)
        public final LocalDateTime end;     // 인증 만료 시각 (Asia/Seoul)
        public final String personalId;     // 개인 식별 코드
        public final boolean activeNow;     // 지금 시점이 [start, end] 에 포함되는가 (포함)

        private static final ZoneId ZONE_SEOUL = ZoneId.of("Asia/Seoul");

        public AuthInfo(String apartmentCode, String dong, String ho,
                        LocalDateTime start, LocalDateTime end,
                        String personalId, boolean activeNow) {
            this.apartmentCode = apartmentCode;
            this.dong = dong;
            this.ho = ho;
            this.start = start;
            this.end = end;
            this.personalId = personalId;
            this.activeNow = activeNow;
        }

        // ===== Parcelable 구현 =====
        protected AuthInfo(Parcel in) {
            apartmentCode = in.readString();
            dong = in.readString();
            ho = in.readString();

            long startEpoch = in.readLong();
            long endEpoch = in.readLong();
            start = LocalDateTime.ofInstant(Instant.ofEpochMilli(startEpoch), ZONE_SEOUL);
            end = LocalDateTime.ofInstant(Instant.ofEpochMilli(endEpoch), ZONE_SEOUL);

            personalId = in.readString();
            activeNow = in.readByte() != 0;
        }

        @Override
        public void writeToParcel(Parcel dest, int flags) {
            dest.writeString(apartmentCode);
            dest.writeString(dong);
            dest.writeString(ho);
            dest.writeLong(start.atZone(ZONE_SEOUL).toInstant().toEpochMilli());
            dest.writeLong(end.atZone(ZONE_SEOUL).toInstant().toEpochMilli());
            dest.writeString(personalId);
            dest.writeByte((byte) (activeNow ? 1 : 0));
        }

        @Override
        public int describeContents() {
            return 0;
        }

        public static final Creator<AuthInfo> CREATOR = new Creator<AuthInfo>() {
            @Override
            public AuthInfo createFromParcel(Parcel in) {
                return new AuthInfo(in);
            }

            @Override
            public AuthInfo[] newArray(int size) {
                return new AuthInfo[size];
            }
        };

        @Override
        public String toString() {
            return "AuthInfo{" +
                    "apartmentCode='" + apartmentCode + '\'' +
                    ", dong='" + dong + '\'' +
                    ", ho='" + ho + '\'' +
                    ", start=" + start +
                    ", end=" + end +
                    ", personalId='" + personalId + '\'' +
                    ", activeNow=" + activeNow +
                    '}';
        }
    }

    // ===== 공개 API: 복호화하고 파싱해 AuthInfo 리턴 =====
    public static AuthInfo decryptAndParse(String base64, String passphrase) {
        try {
            String plain = decryptFromBase64(base64, keyFromPassphrase(passphrase));
            Log.d(TAG, "복호화 성공: " + plain);

            // 기대 포맷: "아파트코드/동/호/시작시각/만료시각/개인식별코드"
            String[] parts = plain.split("/", -1);
            if (parts.length != 6) {
                Log.d(TAG, "토큰 형식이 올바르지 않습니다.: " + plain);
                return null;
            }

            String apartmentCode = trimOrNull(parts[0]);
            String dong          = trimOrNull(parts[1]);
            String ho            = trimOrNull(parts[2]);
            LocalDateTime start  = LocalDateTime.parse(parts[3].trim(), TS_FMT);
            LocalDateTime end    = LocalDateTime.parse(parts[4].trim(), TS_FMT);
            String personalId    = trimOrNull(parts[5]);

            // 비정상 범위 가드: start > end 이면 실패 처리
//            if (start.isAfter(end)) {
//                return null;
//            }
            // 현재 시각(서울)
            LocalDateTime nowSeoul = LocalDateTime.now(ZONE_SEOUL);
            boolean activeNow = !nowSeoul.isBefore(start) && !nowSeoul.isAfter(end);
            activeNow = true;
            return new AuthInfo(apartmentCode, dong, ho, start, end, personalId, activeNow);
        } catch (Exception e) {
            Log.e(TAG, "복호화 실패: " + e.getMessage(), e);
            return null;

        }
    }

    // ===== 필요시: 같은 포맷으로 암호화 =====
    public static String encryptAuth(String apartmentCode, String dong, String ho,
                                     LocalDateTime start, LocalDateTime end,
                                     String personalId, String passphrase) {
        try {
            String payload = String.join("/",
                    nn(apartmentCode), nn(dong), nn(ho),
                    TS_FMT.format(start), TS_FMT.format(end),
                    nn(personalId)
            );
            return encryptToBase64(payload, keyFromPassphrase(passphrase));
        } catch (Exception e) {
            throw new RuntimeException("암호화 실패: " + e.getMessage(), e);
        }
    }

    // ===== 내부 유틸 (AES) =====
    private static SecretKey keyFromPassphrase(String passphrase) throws Exception {
        MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
        byte[] keyBytes = sha256.digest(passphrase.getBytes(StandardCharsets.UTF_8));
        return new SecretKeySpec(keyBytes, "AES");
    }

    private static String encryptToBase64(String plaintext, SecretKey key) throws Exception {
        byte[] nonce = new byte[NONCE_LEN];
        new SecureRandom().nextBytes(nonce);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_LEN_BITS, nonce));
        byte[] ct = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));

        byte[] out = new byte[nonce.length + ct.length];
        System.arraycopy(nonce, 0, out, 0, nonce.length);
        System.arraycopy(ct, 0, out, nonce.length, ct.length);

        return Base64.getEncoder().encodeToString(out);
    }

    private static String decryptFromBase64(String base64, SecretKey key) throws Exception {
        byte[] all = Base64.getDecoder().decode(base64);
        if (all.length < NONCE_LEN + 16) throw new IllegalArgumentException("ciphertext too short");

        byte[] nonce = new byte[NONCE_LEN];
        System.arraycopy(all, 0, nonce, 0, NONCE_LEN);

        byte[] ct = new byte[all.length - NONCE_LEN];
        System.arraycopy(all, NONCE_LEN, ct, 0, ct.length);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_LEN_BITS, nonce));
        byte[] plain = cipher.doFinal(ct);
        return new String(plain, StandardCharsets.UTF_8);
    }

    private static String trimOrNull(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
    private static String nn(String s) { return Objects.toString(s, ""); }

    // ===== 사용 예시 =====
    public static void main(String[] args) {
        String passphrase = "Gayoloby0822!@#$aa!D@F";
        String base64 = "+BkVWto1plPee/QhB4bbO+JM6ahQFvFTHqxKkCAUimog3aNIyXdY71Pa6/oTU74yFas9AwG6Oloa8/qWdbNqQTjr/G4g5bonnNWyZO+KRC7jnegGLpuPp2DLWhybis90PRqghk8n";

        AuthInfo info = decryptAndParse(base64, passphrase);
        System.out.println(info);

        // 다시 암호화해보기 (동일 포맷)
        String reEnc = encryptAuth(info.apartmentCode, info.dong, info.ho, info.start, info.end, info.personalId, passphrase);
        System.out.println("Re-Encrypted(Base64): " + reEnc);
    }


}
