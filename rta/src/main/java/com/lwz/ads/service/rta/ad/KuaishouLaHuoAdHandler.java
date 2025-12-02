package com.lwz.ads.service.rta.ad;

import com.lwz.ads.bean.RtaException;
import com.lwz.ads.constant.RtaAd;
import com.lwz.ads.service.rta.RtaIdAd;
import com.lwz.ads.gen.KfyRta;
import org.springframework.http.HttpEntity;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.DigestUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author liweizhou 2024/12/22
 */
@Component
public class KuaishouLaHuoAdHandler extends AbsRtaAdHandler {

    public static final List<RtaAd> SUPPORT_ADS = Arrays.asList(RtaAd.ks, RtaAd.ks_lite, RtaAd.ks_new, RtaAd.ks_lite_new);

    @Override
    protected List<RtaAd> supports() {
        return SUPPORT_ADS;
    }

    public Map<RtaAd, Boolean> doRequestRta(RestTemplate restTemplate, String reqId, String oaid, String oaidMd5, String imeiMd5, List<RtaIdAd> adList) throws Exception {

        String secretKey = "f61ksgo715";

        long requestTime = System.currentTimeMillis();
        String sign = DigestUtils.md5DigestAsHex((reqId + requestTime + secretKey).getBytes()).toLowerCase();

        // 按照文档建议：安卓建议imei和oaid同时传，同时传递所有可用的设备指纹
        KfyRta.RtaRequest.Device.Builder device = KfyRta.RtaRequest.Device.newBuilder();
        if (StringUtils.hasLength(oaid)) {
            device.setOaid(oaid);
        }
        if (StringUtils.hasLength(oaidMd5)) {
            device.setOaidMd5(oaidMd5);
        }
        if (StringUtils.hasLength(imeiMd5)) {
            device.setImeiMd5(imeiMd5);
        }

        KfyRta.RtaRequest.Builder rtaRequest = KfyRta.RtaRequest.newBuilder()
                .setRequestId(reqId)
                .setChannel("MCHX")
                .setRequestTime(requestTime)
                .setSign(sign)
                .setDevice(device);
        if (adList.stream().anyMatch(item -> item.getAd() == RtaAd.ks)) {
            rtaRequest.addPromotionType("kwai_lahui");
        }
        if (adList.stream().anyMatch(item -> item.getAd() == RtaAd.ks_lite)) {
            rtaRequest.addPromotionType("kwai_lite_lahui");
        }
        if (adList.stream().anyMatch(item -> item.getAd() == RtaAd.ks_new)) {
            rtaRequest.addPromotionType("kwai_laxin");
        }
        if (adList.stream().anyMatch(item -> item.getAd() == RtaAd.ks_lite_new)) {
            rtaRequest.addPromotionType("kwai_lite_laxin");
        }

        String rtaUrl = "https://promotion-partner.kuaishou.com/rest/n/rta/common/kfy";

        HttpEntity<byte[]> entity = new HttpEntity<>(rtaRequest.build().toByteArray(), protobufHeaders);

        ResponseEntity<byte[]> resp = restTemplate.postForEntity(rtaUrl, entity, byte[].class);

        MediaType contentType = resp.getHeaders().getContentType();
        if (MediaType.APPLICATION_JSON.equals(contentType)) {
            throw new RtaException(resp.getBody()==null?"RTA请求失败":new String(resp.getBody()));
        }

        KfyRta.RtaResponse rtaResponse = KfyRta.RtaResponse.parseFrom(resp.getBody());

        Map<RtaAd, Boolean> map = new HashMap<>();
        if (rtaResponse.getStatusCode() == 0) {
            for (KfyRta.RtaResponse.PromotionResult result : rtaResponse.getPromotionResultList()) {
                if (result.getPromotionType().equals("kwai_lahui")) {
                    map.put(RtaAd.ks, result.getAccept());
                } else if (result.getPromotionType().equals("kwai_lite_lahui")) {
                    map.put(RtaAd.ks_lite, result.getAccept());
                } else if (result.getPromotionType().equals("kwai_laxin")) {
                    map.put(RtaAd.ks_new, result.getAccept());
                } else if (result.getPromotionType().equals("kwai_lite_laxin")) {
                    map.put(RtaAd.ks_lite_new, result.getAccept());
                }
            }
        }
        return map;
    }

}
