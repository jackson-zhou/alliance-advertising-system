package com.lwz.ads.service.rta.ad;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lwz.ads.constant.RtaAd;
import com.lwz.ads.service.rta.RtaIdAd;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;

import java.util.*;

/**
 * 高德RTA处理器
 * @author jackson.zhou 2025/8/12
 */
@Component
public class GaodeAdHandler extends AbsRtaAdHandler {

    public static final List<RtaAd> SUPPORT_ADS = Arrays.asList(RtaAd.gaode);

    private static final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    protected List<RtaAd> supports() {
        return SUPPORT_ADS;
    }

    @Override
    public Map<RtaAd, Boolean> doRequestRta(RestTemplate restTemplate, String reqId, String oaid, String oaidMd5, String imeiMd5, List<RtaIdAd> adList) throws Exception {
        
        // 构建高德RTA请求参数
        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("reqId", reqId != null ? reqId : UUID.randomUUID().toString().substring(0, 8));
        requestBody.put("rtaIdList", Arrays.asList("wmtt001")); // 策略ID列表
        
        // 设置设备标识，优先级：oaid > oaidMd5 > imeiMd5
        if (StringUtils.hasLength(oaid)) {
            requestBody.put("dids", Arrays.asList(oaid));
            requestBody.put("didType", "OAID");
            requestBody.put("didSecure", "NOMAL");
        } else if (StringUtils.hasLength(oaidMd5)) {
            requestBody.put("dids", Arrays.asList(oaidMd5));
            requestBody.put("didType", "OAID");
            requestBody.put("didSecure", "MD5");
        } else if (StringUtils.hasLength(imeiMd5)) {
            requestBody.put("dids", Arrays.asList(imeiMd5));
            requestBody.put("didType", "IMEI");
            requestBody.put("didSecure", "MD5");
        } else {
            // 如果没有设备标识，返回false
            return Collections.singletonMap(RtaAd.gaode, false);
        }

        // 设置请求头
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        
        // 创建HTTP请求实体
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

        // 高德RTA接口URL（channel需要联系高德商务进行分配）
        String rtaUrl = "https://amap-rta-online.amap.com/third/potential_guest/maocheng";

        // 发送POST请求
        ResponseEntity<String> resp = restTemplate.postForEntity(rtaUrl, entity, String.class);

        if (resp.getBody() == null) {
            return Collections.singletonMap(RtaAd.gaode, false);
        }

        try {
            // 解析JSON响应
            Map<String, Object> responseMap = objectMapper.readValue(resp.getBody(), Map.class);
            
            // 检查响应状态码
            Integer resCode = (Integer) responseMap.get("resCode");
            if (resCode == null || resCode != 0) {
                return Collections.singletonMap(RtaAd.gaode, false);
            }
            
            // 检查是否有投放结果
            List<Map<String, Object>> result = (List<Map<String, Object>>) responseMap.get("result");
            if (result == null || result.isEmpty()) {
                return Collections.singletonMap(RtaAd.gaode, false);
            }
            
            // 如果有投放结果，返回true
            return Collections.singletonMap(RtaAd.gaode, true);
            
        } catch (Exception e) {
            // JSON解析失败，返回false
            return Collections.singletonMap(RtaAd.gaode, false);
        }
    }
} 