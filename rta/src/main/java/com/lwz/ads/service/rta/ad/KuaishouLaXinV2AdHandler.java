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
public class KuaishouLaXinV2AdHandler extends AbsRtaAdHandler {

    public static final List<RtaAd> SUPPORT_ADS = Arrays.asList(RtaAd.ks_new_v2, RtaAd.ks_lite_new_v2);

    @Override
    protected List<RtaAd> supports() {
        return SUPPORT_ADS;
    }

    public Map<RtaAd, Boolean> doRequestRta(RestTemplate restTemplate, String reqId, String oaid, String oaidMd5, String imeiMd5, List<RtaIdAd> adList) throws Exception {

        String secretKey = "9d2f5h1j3l";

        long requestTime = System.currentTimeMillis();
        String sign = DigestUtils.md5DigestAsHex((reqId + requestTime + secretKey).getBytes());

        KfyRta.RtaRequest.Device.Builder device = KfyRta.RtaRequest.Device.newBuilder();
        if (StringUtils.hasLength(oaid)) {
            device.setOaid(oaid);
        }
        else if (StringUtils.hasLength(oaidMd5)) {
            device.setOaidMd5(oaidMd5);
        }
        else if (StringUtils.hasLength(imeiMd5)) {
            device.setImeiMd5(imeiMd5);
        }

        KfyRta.RtaRequest.Builder rtaRequest = KfyRta.RtaRequest.newBuilder()
                .setRequestId(reqId)
                .setChannel("BJYASJ")
                .setRequestTime(requestTime)
                .setSign(sign)
                .setDevice(device);
        if (adList.stream().anyMatch(item -> item.getAd() == RtaAd.ks_new_v2)) {
            rtaRequest.addPromotionType("kwai_laxin_v2");
        }
        if (adList.stream().anyMatch(item -> item.getAd() == RtaAd.ks_lite_new_v2)) {
            rtaRequest.addPromotionType("kwai_lite_laxin_v2");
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
                if (result.getPromotionType().equals("kwai_laxin_v2")) {
                    map.put(RtaAd.ks_new_v2, result.getAccept());
                } else if (result.getPromotionType().equals("kwai_lite_laxin_v2")) {
                    map.put(RtaAd.ks_lite_new_v2, result.getAccept());
                }
            }
        }
        return map;
    }

}
