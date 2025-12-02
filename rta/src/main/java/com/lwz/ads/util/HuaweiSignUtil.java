package com.lwz.ads.util;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.Charsets;
import org.apache.commons.codec.binary.Hex;

import javax.crypto.Mac;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.text.MessageFormat;

/**
 * @author liweizhou 2024/5/16
 */
@Slf4j
public class HuaweiSignUtil {
    
    /**
     * 计算请求头中的 Authorization
     *
     * @param body 消息体 json
     * @param key 秘钥
     * @return Authorization 鉴权头
     */
    public static String buildAuthorizationHeader(String body, String key) {
        // 请求头 header 中的 Authorization 格式
        final String authorizationFormat = "Digest validTime=\"{0}\", response=\"{1}\"";
        String authorization = null;
        try {
            byte[] keyBytes = key.getBytes(Charsets.UTF_8);
            byte[] bodyBytes = body.getBytes(Charsets.UTF_8);
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKey secretKey = new SecretKeySpec(keyBytes, "HmacSHA256");
            mac.init(secretKey);
            byte[] signatureBytes = mac.doFinal(bodyBytes);
            final String timestamp = String.valueOf(System.currentTimeMillis());
            final String signature = (signatureBytes == null) ? null : Hex.encodeHexString(signatureBytes);
            authorization = MessageFormat.format(authorizationFormat, timestamp, signature);
        } catch (Exception e) {
            log.warn("buildAuthorizationHeader err:{}", e.getMessage(), e);
        }
        return authorization;
    }
    
}
