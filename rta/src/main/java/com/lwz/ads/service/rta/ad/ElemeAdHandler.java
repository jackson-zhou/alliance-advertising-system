package com.lwz.ads.service.rta.ad;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.lwz.ads.constant.RtaAd;
import com.lwz.ads.service.rta.RtaIdAd;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 饿了么人群判定处理器
 * 根据饿了么站外投放人群判定接口文档实现
 * @author jackson.zhou 2025/8/28
 */
@Slf4j
@Component
public class ElemeAdHandler extends AbsRtaAdHandler {

    public static final List<RtaAd> SUPPORT_ADS = Arrays.asList(
            RtaAd.eleme, RtaAd.shan_gou, RtaAd.eleme_yx, RtaAd.eleme_1082, RtaAd.shan_gou_1083
    );

    private static final Map<RtaAd, String> AD_TO_STRATEGY_ID;
    static {
        EnumMap<RtaAd, String> mapping = new EnumMap<>(RtaAd.class);
        // 饿了么拉活G人群
        mapping.put(RtaAd.eleme, "cpa_media_1073");
        // 闪购拉活
        mapping.put(RtaAd.shan_gou, "cpa_media_1074");
        // 饿了么夜宵人群
        mapping.put(RtaAd.eleme_yx, "cpa_media_1087");
        // 饿了么拉活高笔单
        mapping.put(RtaAd.eleme_1082, "cpa_media_1082");
        // 闪购拉活高笔单
        mapping.put(RtaAd.shan_gou_1083, "cpa_media_1083");
        AD_TO_STRATEGY_ID = Collections.unmodifiableMap(mapping);
    }

    @Override
    protected List<RtaAd> supports() {
        return SUPPORT_ADS;
    }

    @Override
    public Map<RtaAd, Boolean> doRequestRta(RestTemplate restTemplate, String reqId, String oaid, String oaidMd5, String imeiMd5, List<RtaIdAd> adList) throws Exception {
        
        com.lwz.ads.util.Clock clock = new com.lwz.ads.util.Clock();
        // 构建饿了么人群判定请求参数
        Map<String, Object> requestBody = new HashMap<>();
        
        // 必需参数
        requestBody.put("req_source", 6); // DSP渠道
        requestBody.put("req_id", reqId != null ? reqId : UUID.randomUUID().toString());
        
        // 设备系统类型，默认为Android
        requestBody.put("os_type", 1); // 1:Android 2:iOS
        
        // 设备标识，优先级：oaid > oaidMd5 > imeiMd5
        if (StringUtils.hasLength(oaid)) {
            requestBody.put("oaid", oaid);
        } else if (StringUtils.hasLength(oaidMd5)) {
            requestBody.put("oaid_md5", oaidMd5);
        } else if (StringUtils.hasLength(imeiMd5)) {
            requestBody.put("imei_md5", imeiMd5);
        } else {
            // 如果没有设备标识，返回false
            log.warn("ElemeAdHandler no device id available for req:{}", reqId);
            return Collections.emptyMap();
        }
        
        // 策略ID列表，使用默认策略
        Set<String> strategyIds = new HashSet<>();
        if (adList != null) {
            for (RtaIdAd rtaIdAd : adList) {
                if (rtaIdAd == null || rtaIdAd.getAd() == null) {
                    continue;
                }
                String strategyId = AD_TO_STRATEGY_ID.get(rtaIdAd.getAd());
                if (strategyId != null) {
                    strategyIds.add(strategyId);
                }
            }
        }
       

        requestBody.put("strategy_ids", strategyIds);
        
        // 可选的业务扩展属性
        Map<String, Object> bizExt = new HashMap<>();
        bizExt.put("osn", "ads-system");
        bizExt.put("osv", "1.0.0");
        bizExt.put("appVersion", "1.0.0");
        bizExt.put("keyword", "eleme");
        requestBody.put("biz_ext", bizExt);

        // 创建HTTP请求实体
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, jsonHeaders);
        clock.tag(); // build

        // 饿了么人群判定接口URL
        String rtaUrl = "http://alsc-cube.alibaba.com/strategy/v2/query";

        // 发送POST请求

        ResponseEntity<String> resp = restTemplate.postForEntity(rtaUrl, entity, String.class);
        clock.tag(); // http
        // 解析JSON响应（增加健壮性与错误消息裁剪）
        JSONObject response;
        try {
            response = JSON.parseObject(resp.getBody());
        } catch (Exception e) {
            String briefBody = abbreviateAndSanitize(resp != null ? resp.getBody() : null, 200);
            log.warn("ElemeAdHandler parse json error for req:{}, err:{}, body:{} {}", reqId,
                    abbreviateAndSanitize(e.getMessage(), 120), briefBody, clock.tag());
            return Collections.emptyMap();
        }
        clock.tag(); // parse

        if (response == null || response.getIntValue("code") != 0) {
            String briefBody = abbreviateAndSanitize(resp != null ? resp.getBody() : null, 200);
            log.warn("ElemeAdHandler invalid response for req:{}, oaid:{} body:{} {}", reqId, oaid, briefBody, clock);
            return Collections.emptyMap();
        }
        String briefBody = abbreviateAndSanitize(resp != null ? resp.getBody() : null, 300);
        log.info("ElemeAdHandler response for request:{}, resp:{} {}", requestBody, briefBody, clock);
        JSONArray data = response.getJSONArray("data");

        if (adList == null) {
            return Collections.emptyMap();
        }
        return adList.stream()
                .filter(Objects::nonNull)
                .filter(item -> item.getAd() != null)
                .collect(Collectors.toMap(
                        RtaIdAd::getAd,
                        item -> {
                            String expected = AD_TO_STRATEGY_ID.get(item.getAd());
                            return expected != null && data != null && data.contains(expected);
                        },
                        (oldVal, newVal) -> oldVal || newVal,
                        () -> new EnumMap<>(RtaAd.class)
                ));
    }

    private static String abbreviateAndSanitize(String text, int maxLen) {
        if (text == null) {
            return "";
        }
        // 去除HTML标签
        String noHtml = text.replaceAll("<[^>]+>", " ");
        // 去除换行和多余空白
        String singleLine = noHtml.replaceAll("\r|\n", " ").replaceAll("\\s+", " ").trim();
        if (singleLine.length() <= maxLen) {
            return singleLine;
        }
        return singleLine.substring(0, maxLen) + "...";
    }
}
