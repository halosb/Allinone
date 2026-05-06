package com.cdcas.textbook.util;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

/**
 * TOTP (Time-based One-Time Password) 工具类
 * 实现 RFC 6238 标准
 */
public class TotpUtil {

    private static final String ALGORITHM = "HmacSHA1";
    private static final int DIGITS = 6;
    private static final int PERIOD = 30; // 30秒有效期

    private static final char[] BASE32_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567".toCharArray();

    /**
     * 生成随机密钥（Base32编码，兼容Google Authenticator等标准TOTP应用）
     */
    public static String generateSecret() {
        // 生成20字节随机数据（160位），Base32编码后为32个字符
        byte[] buffer = new byte[20];
        new SecureRandom().nextBytes(buffer);
        return base32Encode(buffer);
    }

    /**
     * 生成当前 TOTP 验证码
     */
    public static String generateCode(String secret) {
        return generateCode(secret, System.currentTimeMillis() / 1000);
    }

    /**
     * 生成指定时间的 TOTP 验证码
     */
    public static String generateCode(String secret, long timeSeconds) {
        long timeWindow = timeSeconds / PERIOD;
        byte[] timeBytes = longToBytes(timeWindow);
        // 使用Base32解码密钥（兼容标准TOTP应用）
        byte[] secretBytes = base32Decode(secret);

        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(secretBytes, ALGORITHM));
            byte[] hash = mac.doFinal(timeBytes);

            int offset = hash[hash.length - 1] & 0x0F;
            int binary = ((hash[offset] & 0x7F) << 24)
                    | ((hash[offset + 1] & 0xFF) << 16)
                    | ((hash[offset + 2] & 0xFF) << 8)
                    | (hash[offset + 3] & 0xFF);

            int otp = binary % (int) Math.pow(10, DIGITS);
            return String.format("%0" + DIGITS + "d", otp);
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 验证 TOTP 验证码
     * 允许前后各一个时间窗口的误差
     */
    public static boolean verifyCode(String secret, String code) {
        long currentTime = System.currentTimeMillis() / 1000;
        // 检查当前时间窗口和前后各一个窗口
        for (int i = -1; i <= 1; i++) {
            String generated = generateCode(secret, currentTime + i * PERIOD);
            if (generated != null && generated.equals(code)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 生成 otpauth URI（用于生成二维码）
     * 密钥使用Base32编码，符合RFC标准
     */
    public static String generateOtpAuthUri(String secret, String account, String issuer) {
        return String.format("otpauth://totp/%s:%s?secret=%s&issuer=%s&algorithm=SHA1&digits=%d&period=%d",
                issuer, account, secret, issuer, DIGITS, PERIOD);
    }

    // ==================== Base32 编解码 ====================

    /**
     * Base32编码（RFC 4648）
     */
    private static String base32Encode(byte[] data) {
        if (data == null || data.length == 0) return "";

        StringBuilder result = new StringBuilder();
        int i = 0;
        int index = 0;
        int digit;
        int currByte;
        int nextByte;

        while (i < data.length) {
            currByte = data[i] & 0xFF;

            if (index > 3) {
                if ((i + 1) < data.length) {
                    nextByte = data[i + 1] & 0xFF;
                } else {
                    nextByte = 0;
                }
                digit = currByte & (0xFF >> index);
                index = (index + 5) % 8;
                digit <<= index;
                digit |= nextByte >> (8 - index);
                i++;
            } else {
                digit = (currByte >> (8 - (index + 5))) & 0x1F;
                index = (index + 5) % 8;
                if (index == 0) i++;
            }
            result.append(BASE32_CHARS[digit]);
        }

        return result.toString();
    }

    /**
     * Base32解码（RFC 4648）
     */
    private static byte[] base32Decode(String encoded) {
        if (encoded == null || encoded.isEmpty()) return new byte[0];

        // 移除空格和分隔符，转大写
        encoded = encoded.replaceAll("[\\s-]", "").toUpperCase();

        // 移除填充字符
        encoded = encoded.replaceAll("=", "");

        int encodedLength = encoded.length();
        int outLength = encodedLength * 5 / 8;
        byte[] result = new byte[outLength];

        int buffer = 0;
        int bitsLeft = 0;
        int count = 0;

        for (int i = 0; i < encodedLength; i++) {
            char c = encoded.charAt(i);
            int val;

            if (c >= 'A' && c <= 'Z') {
                val = c - 'A';
            } else if (c >= '2' && c <= '7') {
                val = c - '2' + 26;
            } else {
                continue; // 跳过无效字符
            }

            buffer = (buffer << 5) | val;
            bitsLeft += 5;
            if (bitsLeft >= 8) {
                result[count++] = (byte) (buffer >> (bitsLeft - 8));
                bitsLeft -= 8;
            }
        }

        if (count < outLength) {
            byte[] trimmed = new byte[count];
            System.arraycopy(result, 0, trimmed, 0, count);
            return trimmed;
        }

        return result;
    }

    // ==================== 辅助方法 ====================

    private static byte[] longToBytes(long value) {
        byte[] result = new byte[8];
        for (int i = 7; i >= 0; i--) {
            result[i] = (byte) (value & 0xFF);
            value >>= 8;
        }
        return result;
    }
}
