package com.lwz.ads.test;

import com.lwz.ads.constant.RtaAd;
import com.lwz.ads.service.rta.ad.BaiduAdHandler;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestTemplate;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * 百度RTA单元测试类（不依赖Spring Boot上下文）
 * @author jackson.zhou 2025/1/27
 */
public class BaiduRtaUnitTest {

    @Test
    public void testBaiduRtaRequest() {
        BaiduAdHandler handler = new BaiduAdHandler();
        RestTemplate restTemplate = new RestTemplate();
        
        // 测试参数
        String reqId = "test_req_001";
        String oaid = "test_oaid_123456";
        String oaidMd5 = "5d41402abc4b2a76b9719d911017c592"; // "hello"的MD5
        String imeiMd5 = "098f6bcd4621d373cade4e832627b4f6"; // "test"的MD5
        List<RtaAd> adList = Arrays.asList(RtaAd.baidu);
        
        try {
            // 使用反射调用protected方法
            Method method = BaiduAdHandler.class.getDeclaredMethod("doRequestRta", 
                RestTemplate.class, String.class, String.class, String.class, String.class, List.class);
            method.setAccessible(true);
            Map<RtaAd, Boolean> result = (Map<RtaAd, Boolean>) method.invoke(handler, 
                restTemplate, reqId, oaid, oaidMd5, imeiMd5, adList);
            System.out.println("百度RTA测试结果: " + result);
        } catch (Exception e) {
            System.err.println("百度RTA测试异常: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    @Test
    public void testBaiduRtaWithOaidMd5() {
        BaiduAdHandler handler = new BaiduAdHandler();
        RestTemplate restTemplate = new RestTemplate();
        
        // 测试参数 - 只使用oaidMd5
        String reqId = "test_req_002";
        String oaidMd5 = "5d41402abc4b2a76b9719d911017c592"; // "hello"的MD5
        List<RtaAd> adList = Arrays.asList(RtaAd.baidu);
        
        try {
            // 使用反射调用protected方法
            Method method = BaiduAdHandler.class.getDeclaredMethod("doRequestRta", 
                RestTemplate.class, String.class, String.class, String.class, String.class, List.class);
            method.setAccessible(true);
            Map<RtaAd, Boolean> result = (Map<RtaAd, Boolean>) method.invoke(handler, 
                restTemplate, reqId, null, oaidMd5, null, adList);
            System.out.println("百度RTA测试结果(oaidMd5): " + result);
        } catch (Exception e) {
            System.err.println("百度RTA测试异常(oaidMd5): " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    @Test
    public void testBaiduRtaWithImeiMd5() {
        BaiduAdHandler handler = new BaiduAdHandler();
        RestTemplate restTemplate = new RestTemplate();
        
        // 测试参数 - 只使用imeiMd5
        String reqId = "test_req_003";
        String imeiMd5 = "098f6bcd4621d373cade4e832627b4f6"; // "test"的MD5
        List<RtaAd> adList = Arrays.asList(RtaAd.baidu);
        
        try {
            // 使用反射调用protected方法
            Method method = BaiduAdHandler.class.getDeclaredMethod("doRequestRta", 
                RestTemplate.class, String.class, String.class, String.class, String.class, List.class);
            method.setAccessible(true);
            Map<RtaAd, Boolean> result = (Map<RtaAd, Boolean>) method.invoke(handler, 
                restTemplate, reqId, null, null, imeiMd5, adList);
            System.out.println("百度RTA测试结果(imeiMd5): " + result);
        } catch (Exception e) {
            System.err.println("百度RTA测试异常(imeiMd5): " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    @Test
    public void testBaiduRtaSignature() {
        BaiduAdHandler handler = new BaiduAdHandler();
        
        try {
            // 测试签名生成方法
            Method method = BaiduAdHandler.class.getDeclaredMethod("generateSign", 
                java.util.Map.class, String.class);
            method.setAccessible(true);
            
            // 构建测试参数
            java.util.Map<String, String> params = new java.util.HashMap<>();
            params.put("req_id", "test_req_001");
            params.put("version", "2");
            params.put("channel", "maochenghuaxun");
            params.put("type", "shoubai_silent");
            params.put("time", "1640995200");
            params.put("oaid", "test_oaid_123456");
            
            String token = "ab28861a6a704a18309804211095b1cf";
            String sign = (String) method.invoke(handler, params, token);
            
            System.out.println("生成的签名: " + sign);
            System.out.println("参数: " + params);
            System.out.println("Token: " + token);
            
            // 验证签名长度（MD5应该是32位）
            assert sign != null && sign.length() == 32 : "签名长度不正确";
            System.out.println("签名验证通过！");
            
        } catch (Exception e) {
            System.err.println("签名测试异常: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
