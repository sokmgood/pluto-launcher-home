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


package com.pluto.hn.home.commonlib.helper;

import android.util.Base64;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.spec.KeySpec;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

public class Crypto {

    private static final int ITERATION_COUNT = 1000;

    /** 256-bits for AES-256, 128-bits for AES-128, etc */
    private static final int KEY_LENGTH = 256;

    /** Алгоритм шифрования PBKDF2. <br>
     *  Encryption Algorithm PBKDF2.
     *  https://ru.wikipedia.org/wiki/PBKDF2 */
    private static final String PBKDF2_DERIVATION_ALGORITHM = "PBKDF2WithHmacSHA1";

    /** Имя преобразования для создания шифра. <br>
     *  The name of the transformation to create a cipher. */
    private static final String CIPHER_ALGORITHM = "AES/CBC/PKCS5Padding";

    /** Длина соли исходя из длины ключа (256 / 8 = 32). <br>
     *  Salt length depend from key length (256 / 8 = 32). */
    private static final int PKCS5_SALT_LENGTH = 32;

    private static final String DELIMITER = "]";

    /** @param plaintext текст, которы будет зашифрован. Text to be encrypted.
     *  @param password  пароль для ключа шифрования. The password for the encryption key. */
    public static String encrypt(String plaintext, String password) {
        byte[] salt  = generateSalt();
        SecretKey key = deriveKey(password, salt);

        try {
            Cipher cipher = Cipher.getInstance(CIPHER_ALGORITHM);
            byte[] iv = generateIv(cipher.getBlockSize());
            IvParameterSpec ivParams = new IvParameterSpec(iv);
            cipher.init(Cipher.ENCRYPT_MODE, key, ivParams);
            byte[] cipherText = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));

            return String.format("%s%s%s%s%s",
                    toBase64(salt),
                    DELIMITER,
                    toBase64(iv),
                    DELIMITER,
                    toBase64(cipherText));

        } catch (Exception e) {
            e.printStackTrace();
        }

        return "password";
    }


    /** @param ciphertext зашифрованный текст, который будет подвержен расшифровке.
     *                    Encrypted text, which will be subject to decoding.
     *  @param password пароль для ключа шифрования. The password for the encryption key.*/
    public static String decrypt(String ciphertext, String password) {
        String[] fields = ciphertext.split(DELIMITER);
        if(fields.length != 3) {
            throw new IllegalArgumentException("Invalid encypted text format");
        }
        byte[] salt        = fromBase64(fields[0]);
        byte[] iv          = fromBase64(fields[1]);
        byte[] cipherBytes = fromBase64(fields[2]);
        SecretKey key = deriveKey(password, salt);

        try {
            Cipher cipher = Cipher.getInstance(CIPHER_ALGORITHM);
            IvParameterSpec ivParams = new IvParameterSpec(iv);
            cipher.init(Cipher.DECRYPT_MODE, key, ivParams);
            byte[] plaintext = cipher.doFinal(cipherBytes);
            return new String(plaintext, "UTF-8");
        } catch (GeneralSecurityException | UnsupportedEncodingException e) {
            throw new RuntimeException(e);
        }
    }


    /** Salt is random data that is used as an additional
     * input to a one-way function that "hashes" a password or passphrase.*/
    private static byte[] generateSalt() {
        byte[] b = "WcAygalIQIG6UnnbphJYJWXrLkVTnrkt".getBytes();
        return b;
    }


    /** Initialization vector - to achieve semantic security, does not allow an attacker
     *  to infer relationships between segments of the encrypted message. */
    private static byte[] generateIv(int length) {
        byte[] b = "TOhOmp6sX6MJQcvx".getBytes();
        return b;
    }


    /** Use this to derive the key from the password */
    private static SecretKey deriveKey(String password, byte[] salt) {
        try {
            KeySpec keySpec = new PBEKeySpec(password.toCharArray(), salt, ITERATION_COUNT, KEY_LENGTH);
            SecretKeyFactory keyFactory = SecretKeyFactory.getInstance(PBKDF2_DERIVATION_ALGORITHM);
            byte[] keyBytes = keyFactory.generateSecret(keySpec).getEncoded();
            return new SecretKeySpec(keyBytes, "AES");
        } catch (GeneralSecurityException e) {
            throw new RuntimeException(e);
        }
    }


    /** Represent binary data in an ASCII string format*/
    private static String toBase64(byte[] bytes) {
        return Base64.encodeToString(bytes, Base64.NO_WRAP);
    }


    private static byte[] fromBase64(String base64) {
        return Base64.decode(base64, Base64.NO_WRAP);
    }
}
