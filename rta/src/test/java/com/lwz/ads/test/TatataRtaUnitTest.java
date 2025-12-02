package com.lwz.ads.test;

import com.alibaba.fastjson.JSON;
import com.lwz.ads.bean.rta.JDJREncryptedRtaReq;
import com.lwz.ads.constant.RtaAd;
import com.lwz.ads.service.rta.RtaIdAd;
import com.lwz.ads.service.rta.ad.TatataAdHandler;
import com.lwz.ads.util.AesUtils;
import com.lwz.ads.util.SignUtils;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;

import java.lang.reflect.Method;
import java.util.*;

/**
 * Tatata RTA单元测试
 * @author liweizhou 2025/2/23
 */
public class TatataRtaUnitTest {

    public static void main(String[] args) {
        TatataAdHandler tatataAdHandler = new TatataAdHandler();
        RestTemplate restTemplate = new RestTemplate();
        String reqId = UUID.randomUUID().toString();
        String oaid = "3effdf9d-fdbf-30f9-f74b-275f03f61d13";
        List<RtaIdAd> adList = Arrays.asList(new RtaIdAd("maochengtatata", RtaAd.tatata));
        try {
            Map<RtaAd, Boolean> result = tatataAdHandler.doRequestRta(
                restTemplate, reqId, oaid, null, null, adList);
            System.out.println("Tatata RTA测试结果: " + result);
        } catch (Exception e) {
            System.err.println("Tatata RTA测试异常: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static final String MEDIA_CODE = "maochengtatata";
    private static final String AES_KEY = "DgubvyViFqY54OZs0i4NTg==";
    private static final String SIGN_SECRET = "581b8e22f09849c881bbe2797a3775de";
    private static final String RTA_URL = "https://mk.jr.jd.com/rta/genericaes/" + MEDIA_CODE;
    
    // 策略ID
    private static final String RTA_ID_PARTICIPATE = "0341ceb6-90eb-460b-8cd2-6770b21c4481"; // 参竞
    private static final String RTA_ID_NOT_PARTICIPATE = "3effdf9d-fdbf-30f9-f74b-275f03f61d13"; // 不参竞

    @org.junit.jupiter.api.Test
    public void testAesEncryptDecrypt() {
        System.out.println("=== 测试AES加密解密 ===");
        
        String originalText = "hello world";
        System.out.println("原文: " + originalText);
        
        String encrypted = AesUtils.encrypt(originalText, AES_KEY);
        System.out.println("加密后: " + encrypted);
        
        String decrypted = AesUtils.decrypt(encrypted, AES_KEY);
        System.out.println("解密后: " + decrypted);
        
        assert originalText.equals(decrypted) : "加密解密测试失败";
        System.out.println("AES加密解密测试通过！");
    }

    @Test
    public void testSignature() {
        System.out.println("=== 测试签名算法 ===");
        
        Map<String, Object> params = new HashMap<>();
        params.put("requestId", "test-request-id");
        params.put("mediaCode", MEDIA_CODE);
        params.put("timestamp", "1748495533652");
        params.put("requestData", "{\"idType\":\"oaid_orgnl\",\"idMd5Value\":\"test-oaid-md5\"}");
        
        String sign = SignUtils.sha256Sign(params, SIGN_SECRET);
        System.out.println("生成的签名: " + sign);
        
        assert sign != null && !sign.isEmpty() : "签名生成失败";
        System.out.println("签名算法测试通过！");
    }

    @Test
    public void testRequestDataEncryption() {
        System.out.println("=== 测试请求数据加密 ===");
        
        // 构建requestData
        JDJREncryptedRtaReq.RequestData requestData = new JDJREncryptedRtaReq.RequestData();
        requestData.setIdType("oaid_orgnl");
        requestData.setIdMd5Value("test-oaid-md5-value");
        requestData.setRtaIds(Arrays.asList(RTA_ID_PARTICIPATE, RTA_ID_NOT_PARTICIPATE));
        requestData.setExt("{}");
        
        String requestDataJson = JSON.toJSONString(requestData);
        System.out.println("requestData JSON: " + requestDataJson);
        
        String encrypted = AesUtils.encrypt(requestDataJson, AES_KEY);
        System.out.println("加密后的requestData: " + encrypted);
        
        String decrypted = AesUtils.decrypt(encrypted, AES_KEY);
        System.out.println("解密后的requestData: " + decrypted);
        
        assert requestDataJson.equals(decrypted) : "requestData加密解密测试失败";
        System.out.println("请求数据加密测试通过！");
    }

    @Test
    public void testCompleteRequest() {
        System.out.println("=== 测试完整请求构建 ===");
        
        String reqId = UUID.randomUUID().toString();
        String timestamp = String.valueOf(System.currentTimeMillis());
        
        // 构建requestData
        JDJREncryptedRtaReq.RequestData requestData = new JDJREncryptedRtaReq.RequestData();
        requestData.setIdType("oaid_orgnl");
        requestData.setIdMd5Value("test-oaid-md5-value");
        requestData.setRtaIds(Arrays.asList(RTA_ID_PARTICIPATE, RTA_ID_NOT_PARTICIPATE));
        requestData.setExt("{}");
        
        String requestDataJson = JSON.toJSONString(requestData);
        
        // 构建签名参数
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
        
        String finalRequestJson = JSON.toJSONString(rtaReq);
        System.out.println("最终请求JSON: " + finalRequestJson);
        
        assert rtaReq.getRequestId() != null : "requestId不能为空";
        assert rtaReq.getSign() != null : "sign不能为空";
        assert rtaReq.getRequestData() != null : "requestData不能为空";
        
        System.out.println("完整请求构建测试通过！");
    }

    @Test
    public void testTatataRtaHandler() {
        System.out.println("=== 测试TatataAdHandler ===");
        
        TatataAdHandler handler = new TatataAdHandler();
        RestTemplate restTemplate = new RestTemplate();
        
        String reqId = UUID.randomUUID().toString();
        String oaid = "0341ceb6-90eb-460b-8cd2-6770b21c4481";
        List<RtaIdAd> adList = Arrays.asList(new RtaIdAd("maochengtatata", RtaAd.tatata));
        
        try {
            // 使用反射调用protected方法
            Map<RtaAd, Boolean> result = handler.doRequestRta(
                restTemplate, reqId, oaid, null, null, adList);
            System.out.println("Tatata RTA测试结果: " + result);
        } catch (Exception e) {
            System.err.println("Tatata RTA测试异常: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @Test
    public void testDirectHttpRequest() {
        System.out.println("=== 测试直接HTTP请求 ===");
        
        try {
            RestTemplate restTemplate = new RestTemplate();
            
            String reqId = UUID.randomUUID().toString();
            String timestamp = String.valueOf(System.currentTimeMillis());
            
            // 构建requestData
            JDJREncryptedRtaReq.RequestData requestData = new JDJREncryptedRtaReq.RequestData();
            requestData.setIdType("oaid_orgnl");
            requestData.setIdMd5Value("test-oaid-md5-value");
            requestData.setRtaIds(Arrays.asList(RTA_ID_PARTICIPATE, RTA_ID_NOT_PARTICIPATE));
            requestData.setExt("{}");
            
            String requestDataJson = JSON.toJSONString(requestData);
            
            // 构建签名参数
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
            
            // 设置请求头
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            
            HttpEntity<JDJREncryptedRtaReq> entity = new HttpEntity<>(rtaReq, headers);
            
            System.out.println("发送请求到: " + RTA_URL);
            System.out.println("请求体: " + JSON.toJSONString(rtaReq));
            
            ResponseEntity<String> response = restTemplate.postForEntity(RTA_URL, entity, String.class);
            
            System.out.println("响应状态码: " + response.getStatusCode());
            System.out.println("响应体: " + response.getBody());
            
        } catch (Exception e) {
            System.err.println("直接HTTP请求测试异常: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
