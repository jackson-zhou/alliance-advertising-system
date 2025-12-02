package com.lwz.ads.service.rta.ad;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.lwz.ads.constant.RtaAd;
import com.lwz.ads.service.rta.RtaIdAd;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author liweizhou 2024/12/30
 */
@Component
public class YoudaoAdHandler extends AbsRtaAdHandler {

    public static final List<RtaAd> SUPPORT_ADS = new ArrayList<>();

    public static final Map<RtaAd, Integer> YOUDAO_MAP = new HashMap<>();

    static {
        YOUDAO_MAP.put(RtaAd.tmall, 52762);
        YOUDAO_MAP.put(RtaAd.xima, 52878);
        YOUDAO_MAP.put(RtaAd.youku, 58958);
        YOUDAO_MAP.put(RtaAd.wyyyy, 58684);

        SUPPORT_ADS.addAll(YOUDAO_MAP.keySet());
    }

    @Override
    protected List<RtaAd> supports() {
        return SUPPORT_ADS;
    }

    @Override
    public Map<RtaAd, Boolean> doRequestRta(RestTemplate restTemplate, String reqId, String oaid, String oaidMd5, String imeiMd5, List<RtaIdAd> adList) throws Exception {

        String rtaUrl = "https://third-reporter.youdao.com/rta-promotion?os=1";
        UriComponentsBuilder rtaUriBuilder = UriComponentsBuilder.fromHttpUrl(rtaUrl);

        for (RtaIdAd rtaIdAd : adList) {
            RtaAd rtaAd = rtaIdAd.getAd();
            if (YOUDAO_MAP.containsKey(rtaAd)) {
                rtaUriBuilder.queryParam("aids", YOUDAO_MAP.get(rtaAd));
            }
        }

        if (StringUtils.hasLength(oaid)) {
            rtaUriBuilder.replaceQueryParam("oaid", oaid);
        }
        if (StringUtils.hasLength(oaidMd5)) {
            rtaUriBuilder.replaceQueryParam("oaid_md5", oaidMd5);
        }
        if (StringUtils.hasLength(imeiMd5)) {
            rtaUriBuilder.replaceQueryParam("imei_md5", imeiMd5);
        }

        URI uri = rtaUriBuilder.build().toUri();
        ResponseEntity<String> resp = restTemplate.getForEntity(uri, String.class);
        String body = resp.getBody();

        JSONObject bodyJson = JSON.parseObject(body);

        JSONArray aids = bodyJson != null
                && bodyJson.getIntValue("code") == 0
                && bodyJson.getJSONObject("data").getIntValue("bidStatus") == 1
                ? bodyJson.getJSONObject("data").getJSONArray("aids") : null;

        return adList.stream().collect(Collectors.toMap(
                rtaIdAd -> rtaIdAd.getAd(), 
                rtaIdAd -> {
                    Integer aid = YOUDAO_MAP.get(rtaIdAd.getAd());
                    return aid != null && aids != null && aids.contains(aid);
                }));
    }
}
