package com.lwz.ads.service.rta.ad;

import com.lwz.ads.constant.RtaAd;
import com.lwz.ads.service.rta.RtaIdAd;
import com.lwz.ads.gen.AiqiyiRta;
import org.springframework.http.HttpEntity;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * @author liweizhou 2025/2/23
 */
@Component
public class AiqiyiAdHandler extends AbsRtaAdHandler {

    public static final List<RtaAd> SUPPORT_ADS = Arrays.asList(RtaAd.aiqiyi);

    @Override
    protected List<RtaAd> supports() {
        return SUPPORT_ADS;
    }

    @Override
    public Map<RtaAd, Boolean> doRequestRta(RestTemplate restTemplate, String reqId, String oaid, String oaidMd5, String imeiMd5, List<RtaIdAd> adList) throws Exception {

        AiqiyiRta.Request.Builder rtaReq = AiqiyiRta.Request.newBuilder()
                .setOs(2);
        if (StringUtils.hasLength(oaid)) {
            rtaReq.setOaid(oaid);
        } else if (StringUtils.hasLength(oaidMd5)) {
            rtaReq.setOaid(oaidMd5);
        } else if (StringUtils.hasLength(imeiMd5)) {
            rtaReq.setImei(imeiMd5);
        }

        HttpEntity<byte[]> entity = new HttpEntity<>(rtaReq.build().toByteArray(), protobufHeaders);

        String rtaUrl = "http://growth-api.iqiyi.com/api/rta/silent/common?ct=bjmcc&token=1ccbc4d060354b6b8af30d4cd653659c";

        ResponseEntity<byte[]> resp = restTemplate.postForEntity(rtaUrl, entity, byte[].class);

        if (resp.getBody() == null) {
            return Collections.singletonMap(RtaAd.aiqiyi, false);
        }

        AiqiyiRta.Response rtaResp = AiqiyiRta.Response.parseFrom(resp.getBody());

        return Collections.singletonMap(RtaAd.aiqiyi, rtaResp.getType() == 1);
    }
}
