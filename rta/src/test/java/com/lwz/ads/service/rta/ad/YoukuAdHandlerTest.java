package com.lwz.ads.service.rta.ad;

import com.lwz.ads.constant.RtaAd;
import com.lwz.ads.gen.YoukuRta;
import com.lwz.ads.service.rta.RtaIdAd;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;

import java.util.Arrays;
import java.util.Collections;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

/**
 * YoukuAdHandler单元测试
 * @author jackson.zhou 2025/8/28
 */
class YoukuAdHandlerTest {

    @Mock
    private RestTemplate restTemplate;

    private YoukuAdHandler youkuAdHandler;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.initMocks(this);
        youkuAdHandler = new YoukuAdHandler();
    }

    @Test
    void testSupports() {
        assertEquals(Arrays.asList(RtaAd.youku_rta), youkuAdHandler.supports());
    }

    @Test
    void testKeyPrefix() {
        assertEquals("youku:", youkuAdHandler.keyPrefix());
    }

    @Test
    void testDoRequestRta_Success() throws Exception {
        // 准备测试数据
        String reqId = "test123";
        String imeiMd5 = "555cc8293bda4e439ec2d64ecf1fe776";
        
        // 构建成功的响应
        YoukuRta.YoukuRtaResponse response = YoukuRta.YoukuRtaResponse.newBuilder()
                .setRequestId(reqId)
                .setRet(0)
                .addRtaIds("426000")
                .build();
        
        // Mock RestTemplate响应
        when(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(byte[].class)))
                .thenReturn(new ResponseEntity<>(response.toByteArray(), HttpStatus.OK));

        // 执行测试
        Map<RtaAd, Boolean> result = youkuAdHandler.doRequestRta(
                restTemplate, reqId, null, null, imeiMd5, Arrays.asList(new RtaIdAd("test", RtaAd.youku_rta)));

        // 验证结果
        assertNotNull(result);
        assertTrue(result.containsKey(RtaAd.youku));
        assertTrue(result.get(RtaAd.youku));
    }

    @Test
    void testDoRequestRta_NoDeviceId() throws Exception {
        // 准备测试数据 - 没有设备标识
        String reqId = "test123";
        
        // 执行测试
        Map<RtaAd, Boolean> result = youkuAdHandler.doRequestRta(
                restTemplate, reqId, null, null, null, Arrays.asList(new RtaIdAd("test", RtaAd.youku_rta)));

        // 验证结果
        assertNotNull(result);
        assertTrue(result.containsKey(RtaAd.youku));
        assertFalse(result.get(RtaAd.youku));
    }

    @Test
    void testDoRequestRta_EmptyResponse() throws Exception {
        // 准备测试数据
        String reqId = "test123";
        String imeiMd5 = "555cc8293bda4e439ec2d64ecf1fe776";
        
        // Mock空响应
        when(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(byte[].class)))
                .thenReturn(new ResponseEntity<>(new byte[0], HttpStatus.OK));

        // 执行测试
        Map<RtaAd, Boolean> result = youkuAdHandler.doRequestRta(
                restTemplate, reqId, null, null, imeiMd5, Arrays.asList(new RtaIdAd("test", RtaAd.youku_rta)));

        // 验证结果
        assertNotNull(result);
        assertTrue(result.containsKey(RtaAd.youku));
        assertFalse(result.get(RtaAd.youku));
    }

    @Test
    void testDoRequestRta_ErrorResponse() throws Exception {
        // 准备测试数据
        String reqId = "test123";
        String imeiMd5 = "555cc8293bda4e439ec2d64ecf1fe776";
        
        // 构建错误响应
        YoukuRta.YoukuRtaResponse response = YoukuRta.YoukuRtaResponse.newBuilder()
                .setRequestId(reqId)
                .setRet(1)
                .setMsg("参数错误")
                .build();
        
        // Mock RestTemplate响应
        when(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(byte[].class)))
                .thenReturn(new ResponseEntity<>(response.toByteArray(), HttpStatus.OK));

        // 执行测试
        Map<RtaAd, Boolean> result = youkuAdHandler.doRequestRta(
                restTemplate, reqId, null, null, imeiMd5, Arrays.asList(new RtaIdAd("test", RtaAd.youku_rta)));

        // 验证结果
        assertNotNull(result);
        assertTrue(result.containsKey(RtaAd.youku));
        assertFalse(result.get(RtaAd.youku));
    }

    @Test
    void testDoRequestRta_NoRtaIds() throws Exception {
        // 准备测试数据
        String reqId = "test123";
        String imeiMd5 = "555cc8293bda4e439ec2d64ecf1fe776";
        
        // 构建成功但没有RTA ID的响应
        YoukuRta.YoukuRtaResponse response = YoukuRta.YoukuRtaResponse.newBuilder()
                .setRequestId(reqId)
                .setRet(0)
                // 没有rta_ids
                .build();
        
        // Mock RestTemplate响应
        when(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(byte[].class)))
                .thenReturn(new ResponseEntity<>(response.toByteArray(), HttpStatus.OK));

        // 执行测试
        Map<RtaAd, Boolean> result = youkuAdHandler.doRequestRta(
                restTemplate, reqId, null, null, imeiMd5, Arrays.asList(new RtaIdAd("test", RtaAd.youku_rta)));

        // 验证结果
        assertNotNull(result);
        assertTrue(result.containsKey(RtaAd.youku));
        assertFalse(result.get(RtaAd.youku));
    }

    @Test
    void testDoRequestRta_WithOaid() throws Exception {
        // 准备测试数据
        String reqId = "test123";
        String oaid = "666cc8293bda4e439ec2d64ecf1fe776";
        
        // 构建成功的响应
        YoukuRta.YoukuRtaResponse response = YoukuRta.YoukuRtaResponse.newBuilder()
                .setRequestId(reqId)
                .setRet(0)
                .addRtaIds("426000")
                .addRtaIds("301002")
                .build();
        
        // Mock RestTemplate响应
        when(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(byte[].class)))
                .thenReturn(new ResponseEntity<>(response.toByteArray(), HttpStatus.OK));

        // 执行测试
        Map<RtaAd, Boolean> result = youkuAdHandler.doRequestRta(
                restTemplate, reqId, oaid, null, null, Arrays.asList(new RtaIdAd("test", RtaAd.youku_rta)));

        // 验证结果
        assertNotNull(result);
        assertTrue(result.containsKey(RtaAd.youku));
        assertTrue(result.get(RtaAd.youku));
    }

    @Test
    void testDoRequestRta_WithOaidMd5() throws Exception {
        // 准备测试数据
        String reqId = "test123";
        String oaidMd5 = "777cc8293bda4e439ec2d64ecf1fe776";
        
        // 构建成功的响应
        YoukuRta.YoukuRtaResponse response = YoukuRta.YoukuRtaResponse.newBuilder()
                .setRequestId(reqId)
                .setRet(0)
                .addRtaIds("426000")
                .build();
        
        // Mock RestTemplate响应
        when(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(byte[].class)))
                .thenReturn(new ResponseEntity<>(response.toByteArray(), HttpStatus.OK));

        // 执行测试
        Map<RtaAd, Boolean> result = youkuAdHandler.doRequestRta(
                restTemplate, reqId, null, oaidMd5, null, Arrays.asList(new RtaIdAd("test", RtaAd.youku_rta)));

        // 验证结果
        assertNotNull(result);
        assertTrue(result.containsKey(RtaAd.youku));
        assertTrue(result.get(RtaAd.youku));
    }

    @Test
    void testDoRequestRta_NullReqId() throws Exception {
        // 准备测试数据
        String imeiMd5 = "555cc8293bda4e439ec2d64ecf1fe776";
        
        // 构建成功的响应
        YoukuRta.YoukuRtaResponse response = YoukuRta.YoukuRtaResponse.newBuilder()
                .setRet(0)
                .addRtaIds("426000")
                .build();
        
        // Mock RestTemplate响应
        when(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(byte[].class)))
                .thenReturn(new ResponseEntity<>(response.toByteArray(), HttpStatus.OK));

        // 执行测试
        Map<RtaAd, Boolean> result = youkuAdHandler.doRequestRta(
                restTemplate, null, null, null, imeiMd5, Arrays.asList(new RtaIdAd("test", RtaAd.youku_rta)));

        // 验证结果
        assertNotNull(result);
        assertTrue(result.containsKey(RtaAd.youku));
        assertTrue(result.get(RtaAd.youku));
    }
}
