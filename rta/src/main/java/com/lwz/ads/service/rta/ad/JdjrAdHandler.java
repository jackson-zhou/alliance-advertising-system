package com.lwz.ads.service.rta.ad;

import com.alibaba.fastjson.JSON;
import com.lwz.ads.bean.rta.JDJRRtaReq;
import com.lwz.ads.bean.rta.JDJRRtaResp;
import com.lwz.ads.constant.RtaAd;
import com.lwz.ads.service.rta.RtaIdAd;
import org.springframework.http.HttpEntity;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author liweizhou 2025/2/23
 */
@Component
public class JdjrAdHandler extends AbsRtaAdHandler {

    public static final List<RtaAd> SUPPORT_ADS = Arrays.asList(RtaAd.jdjr);

    @Override
    protected List<RtaAd> supports() {
        return SUPPORT_ADS;
    }

    @Override
    public Map<RtaAd, Boolean> doRequestRta(RestTemplate restTemplate, String reqId, String oaid, String oaidMd5, String imeiMd5, List<RtaIdAd> adList) throws Exception {

        String mediaCode = "maochenghuaxun";

        JDJRRtaReq rtaReq = new JDJRRtaReq();
        rtaReq.setRequestId(reqId);
        rtaReq.setMediaCode(mediaCode);
        String idType = StringUtils.hasLength(oaid) || StringUtils.hasLength(oaidMd5) ? "oaid_orgnl" : "imei";
        rtaReq.setIdType(idType);
        if (StringUtils.hasLength(oaid)) {
            rtaReq.setIdValue(oaid);
        } else if (StringUtils.hasLength(oaidMd5)) {
            rtaReq.setIdMd5Value(oaidMd5);
        } else {
            rtaReq.setIdMd5Value(imeiMd5);
        }
        String rtaUrl = String.format("https://mk.jr.jd.com/rta/generic/%s", mediaCode);


        HttpEntity<JDJRRtaReq> entity = new HttpEntity<>(rtaReq, jsonHeaders);
        ResponseEntity<String> resp = restTemplate.postForEntity(rtaUrl, entity, String.class);
        JDJRRtaResp rtaResp = JSON.parseObject(resp.getBody(), JDJRRtaResp.class);

        Map<RtaAd, Boolean> map = new HashMap<>();
        map.put(RtaAd.jdjr, rtaResp != null && rtaResp.getCode() == 0 && rtaResp.getStatus() == 1);
        return map;

    }
}
