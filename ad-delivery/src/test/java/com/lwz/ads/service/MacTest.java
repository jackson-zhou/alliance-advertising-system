package com.lwz.ads.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.lwz.ads.constant.Const;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.util.UriComponents;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.*;

/**
 * @author liweizhou 2024/7/31
 */
public class MacTest {
    
    public static void main(String[] args) {
        List<String> macList = Arrays.asList(Const.IDFA_MD5, Const.IMEI_MD5, Const.OAID_MD5, Const.IDFA, Const.IMEI, Const.OAID);
        List<String> macs = Arrays.asList(null, null, null, null, null, null);
        JSONObject request = JSON.parseObject("{\"adId\":\"4\",\"mediaId\":\"2\",\"ip\":\"113.12.36.20\",\"imei_md5\":\"__IMEI_MD5__\",\"oaid\":\"356823218cfc86fefcaa4e99313baea1a785a3061adeb4b2c06977c25852cffe\",\"oaid_md5\":\"__OAID_MD5__\",\"ua\":\"Mozilla/5.0 (Linux; Android 13; V2318A Build/TP1A.220624.014; wv) AppleWebKit/537.36 (KHTML, like Gecko) Version/4.0 Chrome/103.0.5060.129 Mobile Safari/537.36\",\"callback\":\"__CALLBACK__\",\"os\":\"0\",\"idfa\":\"\",\"imei\":\"\",\"stime\":\"1722394865\",\"mac\":\"0F607264FC6318A92B9E13C65DB7CD3C\",\"cid\":\"4086683\",\"sid\":\"dd40f2b9be036e8b\"}");
        String url = "https://ads.inteyun.cn/click?adId=507&channelId=82&type=async&ip={ip}&imei_md5={imei_md5}&oaid={oaid}&oaid_md5={oaid_md5}&ua={ua}&callback={callback}";
        UriComponents adUri = UriComponentsBuilder.fromHttpUrl(url).build();
        adUri.getQueryParams().forEach((key, list) -> {
            if (!CollectionUtils.isEmpty(list)) {
                String value = list.get(0);
                if (StringUtils.hasLength(value) && Const.PARAM_PATTERN.matcher(value).matches()) {
                    String placeHolder = value.toLowerCase();
                    for (int i = 0; i < macList.size(); i++) {
                        String macKey = macList.get(i);
                        if (placeHolder.contains(macKey)) {
                            Object mac = Optional.ofNullable(request.get(key)).orElseGet(() -> request.get(macKey));
                            if (!StringUtils.isEmpty(mac)) {
                                macs.set(i, mac.toString());
                            }
                            return;
                        }
                    }
                }
            }
        });
        System.out.println(macs);
        Collections.reverse(macs);
        macs.stream().filter(StringUtils::hasLength).findFirst().ifPresent(System.out::println);
    }
    
}
