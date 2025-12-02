package com.lwz.ads.util;

import lombok.extern.slf4j.Slf4j;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * 签名工具类
 * 根据京东科技RTA接口文档实现
 * @author liweizhou 2025/2/23
 */
@Slf4j
public class SignUtils {
    
    /**
     * SHA256签名
     * @param params 参数Map
     * @param secret 签名密钥
     * @return 签名结果
     */
    public static String sha256Sign(Map<String, Object> params, String secret) {
        String preSignStr = sortKeyValue(params);
        return hmacSHA256(preSignStr, secret);
    }
    
    /**
     * HmacSHA256加密
     * @param data 待加密数据
     * @param key 密钥
     * @return 加密结果（十六进制字符串）
     */
    public static String hmacSHA256(String data, String key) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKey = new SecretKeySpec(
                    key.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            mac.init(secretKey);
            byte[] hmacBytes = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return bytesToHex(hmacBytes);
        } catch (Exception e) {
            log.error("hmacSHA256 error", e);
        }
        return null;
    }
    
    /**
     * 字节数组转十六进制字符串
     * @param bytes 字节数组
     * @return 十六进制字符串
     */
    private static String bytesToHex(byte[] bytes) {
        StringBuilder hexString = new StringBuilder();
        for (byte b : bytes) {
            String hex = String.format("%02x", b);
            hexString.append(hex);
        }
        return hexString.toString();
    }
    
    /**
     * 对参数进行排序并拼接
     * @param params 参数Map
     * @return 排序后的参数字符串
     */
    public static String sortKeyValue(Map<String, Object> params) {
        Set<String> keysSet = params.keySet();
        Object[] keys = keysSet.toArray();
        // 排序key
        Arrays.sort(keys);
        StringBuilder temp = new StringBuilder();
        boolean first = true;
        for (Object key : keys) {
            if (first) {
                first = false;
            } else {
                temp.append("&");
            }
            temp.append(key).append("=");
            Object value = params.get(key);
            String valueString = "";
            if (null != value) {
                valueString = String.valueOf(value);
            }
            temp.append(valueString);
        }
        return temp.toString();
    }
    
    /**
     * 测试方法
     */
    public static void main(String[] args) {
        String secret = "581b8e22f09849c881bbe2797a3775de"; // 签名密钥
        System.out.println(secret);
        Map<String, Object> params = new HashMap<>();
        params.put("k1", "v1");
        params.put("k2", "v2");
        String sign = sha256Sign(params, secret);
        System.out.println(sign);
    }
}
