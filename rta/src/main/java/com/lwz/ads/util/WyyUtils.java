package com.lwz.ads.util;

import org.springframework.util.DigestUtils;
import org.springframework.util.MultiValueMap;

import java.util.TreeMap;

/**
 * @author liweizhou 2025/8/2
 */
public class WyyUtils {

    public static String sign(MultiValueMap<String, String> queryParams, String secretKey) {

        TreeMap<String, String> map = new TreeMap<>();
        queryParams.forEach((k, v) -> {
            if (v == null || v.isEmpty()) {
                return;
            }
            map.put(k, v.get(0));
        });

        StringBuilder sb = new StringBuilder(secretKey);
        map.forEach(( k, v) -> {
            sb.append(k).append(v).append(secretKey);
        });

        return DigestUtils.md5DigestAsHex(sb.toString().getBytes()).toUpperCase();
    }

}
