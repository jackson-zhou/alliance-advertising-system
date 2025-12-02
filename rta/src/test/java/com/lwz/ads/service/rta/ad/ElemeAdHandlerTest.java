package com.lwz.ads.service.rta.ad;

import com.lwz.ads.constant.RtaAd;
import com.lwz.ads.service.rta.RtaIdAd;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;

import java.util.Arrays;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

/**
 * ElemeAdHandler 测试类
 * @author jackson.zhou 2025/8/28
 */
@ExtendWith(MockitoExtension.class)
public class ElemeAdHandlerTest {

    @Mock
    private RestTemplate restTemplate;

    @InjectMocks
    private ElemeAdHandler elemeAdHandler;

    @Test
    public void testSupports() {
        assertEquals(Arrays.asList(RtaAd.eleme), elemeAdHandler.supports());
    }

    @Test
    public void testKeyPrefix() {
        assertEquals("eleme:", elemeAdHandler.keyPrefix());
    }

    @Test
    public void testDoRequestRta_SuccessWithMatch() throws Exception {
        // 准备测试数据
        String reqId = UUID.randomUUID().toString();
        String oaid = "test_oaid_123";
        String responseBody = "{\"code\":0,\"message\":\"\",\"data\":[\"123456\",\"654321\"]}";
        
        // Mock RestTemplate响应
        ResponseEntity<String> mockResponse = new ResponseEntity<>(responseBody, HttpStatus.OK);
        when(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(String.class)))
                .thenReturn(mockResponse);

        // 执行测试
        Map<RtaAd, Boolean> result = elemeAdHandler.doRequestRta(
                restTemplate, reqId, oaid, null, null, ElemeAdHandler.SUPPORT_ADS.stream().map(ad -> new com.lwz.ads.service.rta.RtaIdAd("test", ad)).collect(java.util.stream.Collectors.toList()));

        // 验证结果
        assertNotNull(result);
        assertEquals(1, result.size());
        assertTrue(result.get(RtaAd.eleme));
    }

    @Test
    public void testDoRequestRta_SuccessWithoutMatch() throws Exception {
        // 准备测试数据
        String reqId = UUID.randomUUID().toString();
        String oaidMd5 = "test_oaid_md5_123";
        String responseBody = "{\"code\":0,\"message\":\"\",\"data\":[]}";
        
        // Mock RestTemplate响应
        ResponseEntity<String> mockResponse = new ResponseEntity<>(responseBody, HttpStatus.OK);
        when(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(String.class)))
                .thenReturn(mockResponse);

        // 执行测试
        Map<RtaAd, Boolean> result = elemeAdHandler.doRequestRta(
                restTemplate, reqId, null, oaidMd5, null, ElemeAdHandler.SUPPORT_ADS.stream().map(ad -> new com.lwz.ads.service.rta.RtaIdAd("test", ad)).collect(java.util.stream.Collectors.toList()));

        // 验证结果
        assertNotNull(result);
        assertEquals(1, result.size());
        assertFalse(result.get(RtaAd.eleme));
    }

    @Test
    public void testDoRequestRta_RateLimited() throws Exception {
        // 准备测试数据
        String reqId = UUID.randomUUID().toString();
        String imeiMd5 = "test_imei_md5_123";
        String responseBody = "{\"code\":40001,\"message\":\"当前qps过大，限流\",\"data\":[]}";
        
        // Mock RestTemplate响应
        ResponseEntity<String> mockResponse = new ResponseEntity<>(responseBody, HttpStatus.OK);
        when(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(String.class)))
                .thenReturn(mockResponse);

        // 执行测试
        Map<RtaAd, Boolean> result = elemeAdHandler.doRequestRta(
                restTemplate, reqId, null, null, imeiMd5, ElemeAdHandler.SUPPORT_ADS.stream().map(ad -> new com.lwz.ads.service.rta.RtaIdAd("test", ad)).collect(java.util.stream.Collectors.toList()));

        // 验证结果
        assertNotNull(result);
        assertEquals(1, result.size());
        assertFalse(result.get(RtaAd.eleme));
    }

    @Test
    public void testDoRequestRta_RequestError() throws Exception {
        // 准备测试数据
        String reqId = UUID.randomUUID().toString();
        String oaid = "test_oaid_123";
        String responseBody = "{\"code\":-1,\"message\":\"请求错误\",\"data\":[]}";
        
        // Mock RestTemplate响应
        ResponseEntity<String> mockResponse = new ResponseEntity<>(responseBody, HttpStatus.OK);
        when(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(String.class)))
                .thenReturn(mockResponse);

        // 执行测试
        Map<RtaAd, Boolean> result = elemeAdHandler.doRequestRta(
                restTemplate, reqId, oaid, null, null, ElemeAdHandler.SUPPORT_ADS.stream().map(ad -> new com.lwz.ads.service.rta.RtaIdAd("test", ad)).collect(java.util.stream.Collectors.toList()));

        // 验证结果
        assertNotNull(result);
        assertEquals(1, result.size());
        assertFalse(result.get(RtaAd.eleme));
    }

    @Test
    public void testDoRequestRta_NoDeviceId() throws Exception {
        // 准备测试数据
        String reqId = UUID.randomUUID().toString();
        
        // 执行测试 - 所有设备ID都为null
        Map<RtaAd, Boolean> result = elemeAdHandler.doRequestRta(
                restTemplate, reqId, null, null, null, ElemeAdHandler.SUPPORT_ADS.stream().map(ad -> new com.lwz.ads.service.rta.RtaIdAd("test", ad)).collect(java.util.stream.Collectors.toList()));

        // 验证结果
        assertNotNull(result);
        assertEquals(1, result.size());
        assertFalse(result.get(RtaAd.eleme));
    }

    @Test
    public void testDoRequestRta_NullResponseBody() throws Exception {
        // 准备测试数据
        String reqId = UUID.randomUUID().toString();
        String oaid = "test_oaid_123";
        
        // Mock RestTemplate响应 - 返回null body
        ResponseEntity<String> mockResponse = new ResponseEntity<>(null, HttpStatus.OK);
        when(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(String.class)))
                .thenReturn(mockResponse);

        // 执行测试
        Map<RtaAd, Boolean> result = elemeAdHandler.doRequestRta(
                restTemplate, reqId, oaid, null, null, ElemeAdHandler.SUPPORT_ADS.stream().map(ad -> new com.lwz.ads.service.rta.RtaIdAd("test", ad)).collect(java.util.stream.Collectors.toList()));

        // 验证结果
        assertNotNull(result);
        assertEquals(1, result.size());
        assertFalse(result.get(RtaAd.eleme));
    }

    @Test
    public void testDoRequestRta_InvalidJsonResponse() throws Exception {
        // 准备测试数据
        String reqId = UUID.randomUUID().toString();
        String oaid = "test_oaid_123";
        String responseBody = "invalid json";
        
        // Mock RestTemplate响应
        ResponseEntity<String> mockResponse = new ResponseEntity<>(responseBody, HttpStatus.OK);
        when(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(String.class)))
                .thenReturn(mockResponse);

        // 执行测试
        Map<RtaAd, Boolean> result = elemeAdHandler.doRequestRta(
                restTemplate, reqId, oaid, null, null, ElemeAdHandler.SUPPORT_ADS.stream().map(ad -> new com.lwz.ads.service.rta.RtaIdAd("test", ad)).collect(java.util.stream.Collectors.toList()));

        // 验证结果
        assertNotNull(result);
        assertEquals(1, result.size());
        assertFalse(result.get(RtaAd.eleme));
    }

    @Test
    public void testDoRequestRta_MissingCodeInResponse() throws Exception {
        // 准备测试数据
        String reqId = UUID.randomUUID().toString();
        String oaid = "test_oaid_123";
        String responseBody = "{\"message\":\"\",\"data\":[]}"; // 缺少code字段
        
        // Mock RestTemplate响应
        ResponseEntity<String> mockResponse = new ResponseEntity<>(responseBody, HttpStatus.OK);
        when(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(String.class)))
                .thenReturn(mockResponse);

        // 执行测试
        Map<RtaAd, Boolean> result = elemeAdHandler.doRequestRta(
                restTemplate, reqId, oaid, null, null, ElemeAdHandler.SUPPORT_ADS.stream().map(ad -> new com.lwz.ads.service.rta.RtaIdAd("test", ad)).collect(java.util.stream.Collectors.toList()));

        // 验证结果
        assertNotNull(result);
        assertEquals(1, result.size());
        assertFalse(result.get(RtaAd.eleme));
    }
}
