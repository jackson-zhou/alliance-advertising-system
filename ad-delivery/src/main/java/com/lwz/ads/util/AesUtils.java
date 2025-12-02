package com.lwz.ads.util;

import lombok.extern.slf4j.Slf4j;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * AES加密工具类
 * 根据京东科技RTA接口文档实现
 * @author liweizhou 2025/2/23
 */
@Slf4j
public class AesUtils {
    
    public static final String KEY_ALGORITHM = "AES";
    public static final String ENCODING = "utf-8";
    
    /**
     * AES加密
     * @param content 待加密内容
     * @param key Base64编码的密钥
     * @return Base64编码的加密结果
     */
    public static String encrypt(String content, String key) {
        try {
            byte[] bytesKey = Base64.getDecoder().decode(key);
            SecretKeySpec secretKey = new SecretKeySpec(bytesKey, KEY_ALGORITHM);
            Cipher cipher = Cipher.getInstance(KEY_ALGORITHM);
            byte[] byteContent = content.getBytes(ENCODING);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey);
            byte[] result = cipher.doFinal(byteContent);
            return Base64.getEncoder().encodeToString(result);
        } catch (Exception e) {
            log.error("encrypt error", e);
        }
        return null;
    }
    
    /**
     * AES解密
     * @param content Base64编码的加密内容
     * @param key Base64编码的密钥
     * @return 解密后的明文
     */
    public static String decrypt(String content, String key) {
        try {
            byte[] bytesKey = Base64.getDecoder().decode(key);
            SecretKeySpec secretKey = new SecretKeySpec(bytesKey, KEY_ALGORITHM);
            Cipher cipher = Cipher.getInstance(KEY_ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, secretKey);
            byte[] result = cipher.doFinal(Base64.getDecoder().decode(content));
            return new String(result, StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.error("decrypt error", e);
        }
        return null;
    }
    
    /**
     * 测试方法
     */
    public static void main(String[] args) {
        String aesKey = "DgubvyViFqY54OZs0i4NTg==";  // 加密秘钥
        String body = "hello world";
        String encrypted = encrypt(body, aesKey);
        System.out.println("加密后：" + encrypted);
        String decrypted = decrypt(encrypted, aesKey);
        System.out.println("解密后：" + decrypted);
    }
}
