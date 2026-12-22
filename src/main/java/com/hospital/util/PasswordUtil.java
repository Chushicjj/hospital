package com.hospital.util;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.security.spec.KeySpec;

/**
 * 密码工具：PBKDF2-HMAC-SHA256 加盐哈希。
 *
 * <p>数据库中不保存明文密码，也不使用无盐 MD5。每条账号拥有独立的 16 字节
 * 随机盐，迭代 10000 次派生 256 位密钥，以十六进制存储。
 *
 * <p>即使数据库被拖走，攻击者也无法通过彩虹表直接还原密码；
 * 相同明文在不同账号下得到的哈希也完全不同。
 */
public final class PasswordUtil {

    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final int ITERATIONS = 10000;
    private static final int KEY_LENGTH_BITS = 256;
    private static final int SALT_BYTES = 16;
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final char[] HEX = "0123456789abcdef".toCharArray();

    private PasswordUtil() {
    }

    /** 生成 16 字节随机盐，返回 32 位十六进制字符串。 */
    public static String generateSalt() {
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        return toHex(salt);
    }

    /** 对明文密码加盐派生，返回 64 位十六进制哈希。 */
    public static String hash(String rawPassword, String saltHex) {
        try {
            byte[] salt = fromHex(saltHex);
            KeySpec spec = new PBEKeySpec(rawPassword.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS);
            SecretKeyFactory factory = SecretKeyFactory.getInstance(ALGORITHM);
            return toHex(factory.generateSecret(spec).getEncoded());
        } catch (Exception e) {
            throw new IllegalStateException("密码加密失败", e);
        }
    }

    /** 校验明文密码是否与库中哈希匹配（等长常量时间比较，避免时序侧信道）。 */
    public static boolean verify(String rawPassword, String saltHex, String expectedHash) {
        if (rawPassword == null || saltHex == null || expectedHash == null) {
            return false;
        }
        String actual = hash(rawPassword, saltHex);
        return MessageDigest.isEqual(actual.getBytes(StandardCharsets.UTF_8),
                expectedHash.getBytes(StandardCharsets.UTF_8));
    }

    /** 生成随机初始密码/重置密码，便于管理员分发。 */
    public static String randomPassword(int length) {
        String chars = "abcdefghijkmnpqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(chars.charAt(RANDOM.nextInt(chars.length())));
        }
        return sb.toString();
    }

    private static String toHex(byte[] bytes) {
        char[] out = new char[bytes.length * 2];
        for (int i = 0; i < bytes.length; i++) {
            int v = bytes[i] & 0xFF;
            out[i * 2] = HEX[v >>> 4];
            out[i * 2 + 1] = HEX[v & 0x0F];
        }
        return new String(out);
    }

    private static byte[] fromHex(String hex) {
        if (hex == null || hex.length() % 2 != 0) {
            throw new IllegalArgumentException("非法的十六进制串");
        }
        byte[] out = new byte[hex.length() / 2];
        for (int i = 0; i < out.length; i++) {
            out[i] = (byte) Integer.parseInt(hex.substring(i * 2, i * 2 + 2), 16);
        }
        return out;
    }
}
