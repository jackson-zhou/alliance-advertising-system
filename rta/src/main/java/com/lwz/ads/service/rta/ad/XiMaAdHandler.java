package com.lwz.ads.service.rta.ad;

import com.lwz.ads.constant.RtaAd;
import com.lwz.ads.service.rta.RtaIdAd;
import com.lwz.ads.gen.XiMaRtaApi;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.DigestUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * 喜马拉雅广告处理器（继承 AbsRtaAdHandler）
 * 与高德实现保持一致的抽象方法签名，内部使用 Protobuf 请求
 */
@Slf4j
@Component
public class XiMaAdHandler extends AbsRtaAdHandler {

    private static final String XIMALAYA_RTA_URL = "https://growth.ximalaya.com/growth-ad-feeds-rta-web/rta/std";
    private static final String SECRET_KEY = "ry3X6xvMY8I6CyDYJjdG";
    private static final String CHANNEL = "maochenghuaxun";
    private static final String RTA_ID = "101";

    public static final List<RtaAd> SUPPORT_ADS = Arrays.asList(RtaAd.ximalaya);

    @Override
    protected List<RtaAd> supports() {
        return SUPPORT_ADS;
    }

    @Override
    public Map<RtaAd, Boolean> doRequestRta(RestTemplate restTemplate, String reqId, String oaid, String oaidMd5, String imeiMd5, List<RtaIdAd> adList) throws Exception {
        try {
            // 组装 Protobuf 请求
            XiMaRtaApi.Req.Builder builder = XiMaRtaApi.Req.newBuilder();
            String finalReqId = StringUtils.hasLength(reqId) ? reqId : UUID.randomUUID().toString().substring(0, 8);
            builder.setId(finalReqId);
            builder.setRequestTime(System.currentTimeMillis());
            builder.addRtaIds(RTA_ID);
            builder.setOsType(XiMaRtaApi.OsType.ANDROID);
            builder.setChannel(CHANNEL);

            if (StringUtils.hasLength(oaid)) {
                builder.setOaid(oaid);
            } else if (StringUtils.hasLength(oaidMd5)) {
                builder.setOaidMd5(oaidMd5);
            } else if (StringUtils.hasLength(imeiMd5)) {
                builder.setImeiMd5(imeiMd5);
            } else {
                log.warn("XiMa RTA: No valid device ID provided");
                return Collections.singletonMap(RtaAd.ximalaya, false);
            }

            String sign = generateProtobufSign(builder.getId(), builder.getRequestTime(), builder.getChannel());
            builder.setSign(sign);
            XiMaRtaApi.Req request = builder.build();

            // 使用字节流避免 RestTemplate 需要 Protobuf 转换器
            byte[] requestBytes = request.toByteArray();

            // 使用基类提供的 protobufHeaders
            HttpEntity<byte[]> entity = new HttpEntity<>(requestBytes, protobufHeaders);
            String url = XIMALAYA_RTA_URL + "/" + CHANNEL;

            log.info("Calling XiMa RTA: {}", url);
            ResponseEntity<byte[]> response = restTemplate.postForEntity(url, entity, byte[].class);
            if (response.getBody() == null) {
                log.warn("XiMa RTA: Empty response body");
                return Collections.singletonMap(RtaAd.ximalaya, false);
            }

            XiMaRtaApi.Resp resp = XiMaRtaApi.Resp.parseFrom(response.getBody());
            boolean allow = parseAllowFromResponse(resp);
            return Collections.singletonMap(RtaAd.ximalaya, allow);
            
        } catch (Exception e) {
            log.error("XiMa RTA call failed: {}", e.getMessage(), e);
            return Collections.singletonMap(RtaAd.ximalaya, false);
        }
    }

    private String generateProtobufSign(String id, long requestTime, String channel) {
        String signString = id + requestTime + channel + SECRET_KEY;
        return DigestUtils.md5DigestAsHex(signString.getBytes(StandardCharsets.UTF_8));
    }

    private boolean parseAllowFromResponse(XiMaRtaApi.Resp response) {
        if (response == null) {
            return false;
        }
        if (response.getCode() != 0) {
            return false;
        }
        XiMaRtaApi.Resp.ResultType resultType = response.getResultType();
        if (resultType == null) {
            return false;
        }
        if (resultType == XiMaRtaApi.Resp.ResultType.ALL) {
            return true;
        }
        if (resultType == XiMaRtaApi.Resp.ResultType.NONE) {
            return false;
        }
        if (resultType == XiMaRtaApi.Resp.ResultType.PART) {
            return response.getResultCount() > 0;
        }
        return false;
    }
}
