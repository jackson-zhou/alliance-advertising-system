package com.lwz.ads.service.rta.ad;

import com.lwz.ads.constant.RtaAd;
import com.lwz.ads.gen.YoukuRta;
import com.lwz.ads.service.rta.RtaIdAd;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 优酷RTA广告处理器
 * @author jackson.zhou 2025/8/28
 */
@Slf4j
@Component
public class YoukuAdHandler extends AbsRtaAdHandler {

    public static final List<RtaAd> SUPPORT_ADS = Arrays.asList(RtaAd.youku_rta);

    @Override
    protected List<RtaAd> supports() {
        return SUPPORT_ADS;
    }

    @Override
    public Map<RtaAd, Boolean> doRequestRta(RestTemplate restTemplate, String reqId, String oaid, String oaidMd5, String imeiMd5, List<RtaIdAd> adList) throws Exception {
        
        // 优酷RTA配置键名
        String rtaUrl = "https://youku-dsp.youku.com/openv2/bid";
        String secretKey = "e8d630f1bc2644c3b6d47390edf35462";
        int channelId = 426;
        int testMode = 0;
        
        // 构建优酷RTA请求参数
        String requestId = reqId != null ? reqId : UUID.randomUUID().toString().substring(0, 8);
        long requestTime = System.currentTimeMillis();
        // 生成验签sign - 按照文档说明：将不为空的值按顺序拼接，然后URL编码，再MD5
        StringBuilder sb = new StringBuilder();
        if (StringUtils.hasLength(oaid)) {
            sb.append(oaid);
        }
        if (StringUtils.hasLength(oaidMd5)) {
            sb.append(oaidMd5);
        }
        if (StringUtils.hasLength(imeiMd5)) {
            sb.append(imeiMd5);
        }
        sb.append(requestTime);
        sb.append(requestId);
        sb.append(secretKey);
        
        String sign;
        try {
            String encodedStr = java.net.URLEncoder.encode(sb.toString(), "UTF-8");
            sign = org.springframework.util.DigestUtils.md5DigestAsHex(encodedStr.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            log.error("优酷RTA验签生成失败", e);
            return Collections.singletonMap(RtaAd.youku_rta, false);
        }
        
        // 构建protobuf请求
        YoukuRta.YoukuRtaRequest.Builder rtaReq = YoukuRta.YoukuRtaRequest.newBuilder()
                .setRequestId(requestId)
                .setChannelId(channelId)
                .setRequestTime(requestTime)
                .setSign(sign)
                .setTest(testMode);
        
        // 设置设备类型和设备标识
        if (StringUtils.hasLength(oaid) || StringUtils.hasLength(oaidMd5) || StringUtils.hasLength(imeiMd5)) {
            rtaReq.setOsType(YoukuRta.OSType.ANDROID);
            if (StringUtils.hasLength(oaid)) {
                rtaReq.setOaid(oaid);
            }
            if (StringUtils.hasLength(oaidMd5)) {
                rtaReq.setOaidMd5(oaidMd5);
            }
            if (StringUtils.hasLength(imeiMd5)) {
                rtaReq.setImeiMd5(imeiMd5);
            }
        } else {
            // 如果没有设备标识，返回false
            log.warn("优酷RTA缺少有效的设备标识");
            return Collections.singletonMap(RtaAd.youku_rta, false);
        }

        log.debug("优酷RTA请求参数: {}", rtaReq.build());

        // 设置请求头 - 优酷RTA使用application/octet-stream
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        headers.setAccept(Arrays.asList(MediaType.APPLICATION_OCTET_STREAM));
        
        // 创建HTTP请求实体
        HttpEntity<byte[]> entity = new HttpEntity<>(rtaReq.build().toByteArray(), headers);

        // 发送POST请求
        ResponseEntity<byte[]> resp = restTemplate.postForEntity(rtaUrl, entity, byte[].class);

        if (resp.getBody() == null || resp.getBody().length == 0) {
            log.warn("优酷RTA响应为空");
            return Collections.singletonMap(RtaAd.youku_rta, false);
        }

        try {
            // 解析protobuf响应
            YoukuRta.YoukuRtaResponse rtaResp = YoukuRta.YoukuRtaResponse.parseFrom(resp.getBody());
            
            log.debug("优酷RTA响应: ret={}, msg={}, rta_ids={}", 
                    rtaResp.getRet(), rtaResp.getMsg(), rtaResp.getRtaIdsList());
            
            // 检查响应状态
            if (rtaResp.getRet() != 0) {
                log.warn("优酷RTA请求失败: ret={}, msg={}", rtaResp.getRet(), rtaResp.getMsg());
                return Collections.singletonMap(RtaAd.youku_rta, false);
            }

            
            // 检查rtaResp中的RTA ID是否包含adList中的rtaId
            boolean shouldBid = false;
            if (adList != null && !adList.isEmpty()) {
                for (RtaIdAd rtaIdAd : adList) {
                    if (rtaIdAd.getRtaId() != null && rtaResp.getRtaIdsList().contains(rtaIdAd.getRtaId())) {
                        shouldBid = true;
                        log.info("优酷RTA成功, reqId: {}, 匹配到RTA ID: {}", requestId, rtaIdAd.getRtaId());
                        break;
                    }
                }
            }
            
            if (!shouldBid) {
                log.info("优酷RTA未匹配, reqId: {}, 响应RTA IDs: {}, 请求RTA IDs: {}", 
                    requestId, rtaResp.getRtaIdsList(), 
                    adList != null ? adList.stream().map(RtaIdAd::getRtaId).collect(Collectors.toList()) : "null");
            }
            
            return Collections.singletonMap(RtaAd.youku_rta, shouldBid);
            
        } catch (Exception e) {
            log.error("解析优酷RTA响应失败, reqId: {}", requestId, e);
            return Collections.singletonMap(RtaAd.youku_rta, false);
        }
    }
}
