package com.cdcas.textbook.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * AES加密/解密工具类
 * 使用AES/CBC/PKCS5Padding模式
 */
public class CryptoUtil {

    private static final String ALGORITHM = "AES";
    private static final String TRANSFORMATION = "AES/CBC/PKCS5Padding";
    private static final int IV_LENGTH = 16;

    /**
     * 使用密码加密文本
     * @param plainText 明文
     * @param password 密码
     * @return Base64编码的密文（包含IV）
     */
    public static String encrypt(String plainText, String password) {
        try {
            // 从密码派生密钥
            byte[] keyBytes = deriveKey(password);
            SecretKeySpec keySpec = new SecretKeySpec(keyBytes, ALGORITHM);

            // 生成随机IV
            byte[] iv = new byte[IV_LENGTH];
            new SecureRandom().nextBytes(iv);
            IvParameterSpec ivSpec = new IvParameterSpec(iv);

            // 加密
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, keySpec, ivSpec);
            byte[] encrypted = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));

            // 将IV和密文合并，然后Base64编码
            byte[] combined = new byte[iv.length + encrypted.length];
            System.arraycopy(iv, 0, combined, 0, iv.length);
            System.arraycopy(encrypted, 0, combined, iv.length, encrypted.length);

            return android.util.Base64.encodeToString(combined, android.util.Base64.NO_WRAP);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 使用密码解密文本
     * @param cipherText Base64编码的密文（包含IV）
     * @param password 密码
     * @return 解密后的明文，失败返回null
     */
    public static String decrypt(String cipherText, String password) {
        try {
            // Base64解码
            byte[] combined = android.util.Base64.decode(cipherText, android.util.Base64.NO_WRAP);

            // 提取IV
            byte[] iv = Arrays.copyOfRange(combined, 0, IV_LENGTH);
            IvParameterSpec ivSpec = new IvParameterSpec(iv);

            // 提取密文
            byte[] encrypted = Arrays.copyOfRange(combined, IV_LENGTH, combined.length);

            // 从密码派生密钥
            byte[] keyBytes = deriveKey(password);
            SecretKeySpec keySpec = new SecretKeySpec(keyBytes, ALGORITHM);

            // 解密
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, keySpec, ivSpec);
            byte[] decrypted = cipher.doFinal(encrypted);

            return new String(decrypted, StandardCharsets.UTF_8);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 从密码派生256位密钥
     * 使用SHA-256哈希
     */
    private static byte[] deriveKey(String password) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        return digest.digest(password.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 验证密码是否正确（尝试解密）
     * @param cipherText 密文
     * @param password 密码
     * @return 密码是否正确
     */
    public static boolean verifyPassword(String cipherText, String password) {
        try {
            String decrypted = decrypt(cipherText, password);
            return decrypted != null;
        } catch (Exception e) {
            return false;
        }
    }
}
