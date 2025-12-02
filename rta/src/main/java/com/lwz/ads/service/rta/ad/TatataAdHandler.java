package com.lwz.ads.service.rta.ad;

import com.alibaba.fastjson.JSON;
import com.lwz.ads.bean.rta.JDJREncryptedRtaReq;
import com.lwz.ads.bean.rta.JDJREncryptedRtaResp;
import com.lwz.ads.constant.RtaAd;
import com.lwz.ads.service.rta.RtaIdAd;
import com.lwz.ads.util.AesUtils;
import com.lwz.ads.util.SignUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;

import java.util.*;

/**
 * Tatata RTA处理器
 * 根据京东科技通用RTA接口-加密版本实现
 * @author liweizhou 2025/2/23
 */
@Slf4j
@Component
public class TatataAdHandler extends AbsRtaAdHandler {

    public static final List<RtaAd> SUPPORT_ADS = Arrays.asList(RtaAd.tatata);

    // 配置参数
    private static final String MEDIA_CODE = "maochenghuaxun";
    private static final String AES_KEY = "DgubvyViFqY54OZs0i4NTg==";
    private static final String SIGN_SECRET = "581b8e22f09849c881bbe2797a3775de";
    private static final String RTA_URL_TEMPLATE = "https://mk.jr.jd.com/rta/genericaes/%s";
    
    @Override
    protected List<RtaAd> supports() {
        return SUPPORT_ADS;
    }

    @Override
    public Map<RtaAd, Boolean> doRequestRta(RestTemplate restTemplate, String reqId, String oaid, String oaidMd5, String imeiMd5, List<RtaIdAd> adList) throws Exception {
        
        // 构建requestData内部参数
        JDJREncryptedRtaReq.RequestData requestData = new JDJREncryptedRtaReq.RequestData();
        
        // 设置设备ID类型和值
        String idType = StringUtils.hasLength(oaid) || StringUtils.hasLength(oaidMd5) ? "oaid_orgnl" : "imei";
        requestData.setIdType(idType);
        
        if (StringUtils.hasLength(oaid)) {
            requestData.setIdValue(oaid);
        } else if (StringUtils.hasLength(oaidMd5)) {
            requestData.setIdMd5Value(oaidMd5);
        } else {
            requestData.setIdMd5Value(imeiMd5);
        }
        
        // 设置策略ID列表
        List<String> rtaIds = Arrays.asList("maochengtatata");
        requestData.setRtaIds(rtaIds);

        // 将requestData转换为JSON字符串
        String requestDataJson = JSON.toJSONString(requestData);

        // 构建外层请求参数（用于签名）
        String timestamp = String.valueOf(System.currentTimeMillis());
        Map<String, Object> signParams = new HashMap<>();
        signParams.put("requestId", reqId);
        signParams.put("mediaCode", MEDIA_CODE);
        signParams.put("timestamp", timestamp);
        signParams.put("requestData", requestDataJson);
        
        // 生成签名
        String sign = SignUtils.sha256Sign(signParams, SIGN_SECRET);

        // 加密requestData
        String encryptedRequestData = AesUtils.encrypt(requestDataJson, AES_KEY);

        // 构建最终请求
        JDJREncryptedRtaReq rtaReq = new JDJREncryptedRtaReq();
        rtaReq.setRequestId(reqId);
        rtaReq.setMediaCode(MEDIA_CODE);
        rtaReq.setTimestamp(timestamp);
        rtaReq.setRequestData(encryptedRequestData);
        rtaReq.setSign(sign);
        
        // 发送请求
        String rtaUrl = String.format(RTA_URL_TEMPLATE, MEDIA_CODE);
        log.info("Request body: {}", JSON.toJSONString(rtaReq));
        
        HttpEntity<JDJREncryptedRtaReq> entity = new HttpEntity<>(rtaReq, jsonHeaders);
        ResponseEntity<String> resp = restTemplate.postForEntity(rtaUrl, entity, String.class);
        
        log.info("Response: {}", resp.getBody());
        
        JDJREncryptedRtaResp rtaResp = JSON.parseObject(resp.getBody(), JDJREncryptedRtaResp.class);
        
        // 处理响应结果
        Map<RtaAd, Boolean> map = new HashMap<>();
        boolean isParticipate = rtaResp != null && "0".equals(rtaResp.getCode()) && rtaResp.getStatus() != null && rtaResp.getStatus() == 1;
        map.put(RtaAd.tatata, isParticipate);
        
        return map;
    }
}
