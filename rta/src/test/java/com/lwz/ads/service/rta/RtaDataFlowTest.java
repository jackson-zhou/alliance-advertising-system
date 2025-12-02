package com.lwz.ads.service.rta;

import com.lwz.ads.bean.rta.HwRtaReq;
import com.lwz.ads.bean.rta.HwRtaResp;
import com.lwz.ads.constant.RtaAd;
import com.lwz.ads.constant.RtaChannel;
import com.lwz.ads.gen.YoukuRta;
import com.lwz.ads.service.rta.ad.YoukuAdHandler;
import com.lwz.ads.service.rta.channel.HuaweiChannelHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * RTA数据流转测试
 * 测试从 ChannelHandler 的 RtaIdAd 到 AdHandler 的 doRequestRta 的完整流程
 * @author jackson.zhou 2025/10/22
 */
class RtaDataFlowTest {

    @Mock
    private RestTemplate restTemplate;
    
    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    private HuaweiChannelHandler huaweiChannelHandler;
    private YoukuAdHandler youkuAdHandler;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        huaweiChannelHandler = new HuaweiChannelHandler();
        youkuAdHandler = new YoukuAdHandler();
        
        // 注入RedisTemplate到YoukuAdHandler
        ReflectionTestUtils.setField(youkuAdHandler, "redisTemplate", redisTemplate);
        
        // Mock Redis返回空（没有缓存）- 每个RtaAd需要2个位（false bit, true bit）
        // 返回false, false表示没有缓存
        when(redisTemplate.executePipelined(any(RedisCallback.class)))
                .thenReturn(Arrays.asList(false, false, false, false, false, false, false, false));
    }

    /**
     * 测试华为渠道传入的 rtaId 能正确转换为 RtaIdAd，并传递给 YoukuAdHandler
     */
    @Test
    void testHuaweiToYoukuDataFlow() throws Exception {
        // 1. 准备华为RTA请求，包含优酷的rtaId
        HwRtaReq hwReq = new HwRtaReq();
        hwReq.setRequestId("test-req-123");
        hwReq.setRequestTime(System.currentTimeMillis());
        hwReq.setOaid("test-oaid-123456");
        hwReq.setRtaIdList(Arrays.asList("426000", "426001", "426002")); // 优酷的三个rtaId
        
        // 2. 转换为 RtaRealReq
        RtaRealReq rtaRealReq = huaweiChannelHandler.toRtaRealReq(hwReq);
        
        // 3. 验证转换结果
        assertNotNull(rtaRealReq);
        assertEquals(RtaChannel.huawei, rtaRealReq.getChannel());
        assertEquals("test-req-123", rtaRealReq.getReqId());
        assertEquals("test-oaid-123456", rtaRealReq.getOaid());
        assertEquals(3, rtaRealReq.getAdList().size());
        
        // 验证 RtaIdAd 的内容
        List<RtaIdAd> adList = rtaRealReq.getAdList();
        assertEquals("426000", adList.get(0).getRtaId());
        assertEquals(RtaAd.youku_rta, adList.get(0).getAd());
        assertEquals("426001", adList.get(1).getRtaId());
        assertEquals(RtaAd.youku_rta, adList.get(1).getAd());
        assertEquals("426002", adList.get(2).getRtaId());
        assertEquals(RtaAd.youku_rta, adList.get(2).getAd());
        
        // 4. Mock 优酷RTA响应
        YoukuRta.YoukuRtaResponse mockResponse = YoukuRta.YoukuRtaResponse.newBuilder()
                .setRequestId("test-req-123")
                .setRet(0)
                .addRtaIds("426000")
                .addRtaIds("426001")
                .build();
        
        when(restTemplate.postForEntity(anyString(), any(HttpEntity.class), eq(byte[].class)))
                .thenReturn(new ResponseEntity<>(mockResponse.toByteArray(), HttpStatus.OK));
        
        // 5. 调用 YoukuAdHandler.requestRtaResult
        RtaSrcResult result = youkuAdHandler.requestRtaResult(rtaRealReq, restTemplate);
        
        // 6. 验证结果
        assertNotNull(result);
        assertEquals(3, result.getResultList().size());
        
        // 验证 RtaIdResult 包含原始的 rtaId
        assertEquals("426000", result.getResultList().get(0).getRtaId());
        assertTrue(result.getResultList().get(0).isResult());
        
        assertEquals("426001", result.getResultList().get(1).getRtaId());
        assertTrue(result.getResultList().get(1).isResult());
        
        assertEquals("426002", result.getResultList().get(2).getRtaId());
        // 注意：当前实现中，所有映射到同一个RtaAd的rtaId会返回相同结果
        // 因为doRequestRta返回的是Map<RtaAd, Boolean>，无法区分不同的rtaId
        assertTrue(result.getResultList().get(2).isResult()); // 当前实现：也返回true
    }

    /**
     * 测试当前实现中，YoukuAdHandler 接收到的是 List<RtaAd>，不包含原始 rtaId
     */
    @Test
    void testCurrentImplementation_LosesRtaId() throws Exception {
        // 准备测试数据
        HwRtaReq hwReq = new HwRtaReq();
        hwReq.setRequestId("test-req-456");
        hwReq.setRequestTime(System.currentTimeMillis());
        hwReq.setOaid("test-oaid-456");
        hwReq.setRtaIdList(Arrays.asList("426000", "426001"));
        
        RtaRealReq rtaRealReq = huaweiChannelHandler.toRtaRealReq(hwReq);
        
        // Mock 优酷RTA响应
        YoukuRta.YoukuRtaResponse mockResponse = YoukuRta.YoukuRtaResponse.newBuilder()
                .setRequestId("test-req-456")
                .setRet(0)
                .addRtaIds("426000")
                .build();
        
        // 捕获传递给 RestTemplate 的参数
        ArgumentCaptor<String> urlCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<HttpEntity> entityCaptor = ArgumentCaptor.forClass(HttpEntity.class);
        
        when(restTemplate.postForEntity(urlCaptor.capture(), entityCaptor.capture(), eq(byte[].class)))
                .thenReturn(new ResponseEntity<>(mockResponse.toByteArray(), HttpStatus.OK));
        
        // 执行请求
        RtaSrcResult result = youkuAdHandler.requestRtaResult(rtaRealReq, restTemplate);
        
        // 验证结果仍然能正确返回
        assertNotNull(result);
        assertEquals(2, result.getResultList().size());
        
        // 虽然 YoukuAdHandler 看不到原始 rtaId，但最终结果仍能正确映射回去
        assertEquals("426000", result.getResultList().get(0).getRtaId());
        assertTrue(result.getResultList().get(0).isResult());
        
        assertEquals("426001", result.getResultList().get(1).getRtaId());
        // 当前实现：426000和426001都映射到youku_rta，所以返回相同结果
        assertTrue(result.getResultList().get(1).isResult());
    }

    /**
     * 测试混合场景：华为渠道包含多个广告主的 rtaId
     */
    @Test
    void testMixedAdTypes() {
        HwRtaReq hwReq = new HwRtaReq();
        hwReq.setRequestId("test-req-789");
        hwReq.setRequestTime(System.currentTimeMillis());
        hwReq.setOaid("test-oaid-789");
        hwReq.setRtaIdList(Arrays.asList(
                "426000",      // 优酷
                "aqylh001",    // 爱奇艺
                "426001",      // 优酷
                "gdlhhw"       // 高德
        ));
        
        RtaRealReq rtaRealReq = huaweiChannelHandler.toRtaRealReq(hwReq);
        
        assertNotNull(rtaRealReq);
        assertEquals(4, rtaRealReq.getAdList().size());
        
        // 验证不同的 rtaId 映射到不同的 RtaAd
        assertEquals("426000", rtaRealReq.getAdList().get(0).getRtaId());
        assertEquals(RtaAd.youku_rta, rtaRealReq.getAdList().get(0).getAd());
        
        assertEquals("aqylh001", rtaRealReq.getAdList().get(1).getRtaId());
        assertEquals(RtaAd.aiqiyi, rtaRealReq.getAdList().get(1).getAd());
        
        assertEquals("426001", rtaRealReq.getAdList().get(2).getRtaId());
        assertEquals(RtaAd.youku_rta, rtaRealReq.getAdList().get(2).getAd());
        
        assertEquals("gdlhhw", rtaRealReq.getAdList().get(3).getRtaId());
        assertEquals(RtaAd.gaode, rtaRealReq.getAdList().get(3).getAd());
    }

    /**
     * 测试 YoukuAdHandler 的 supports 方法能正确识别 RtaRealReq
     */
    @Test
    void testYoukuAdHandlerSupports() {
        // 包含优酷广告
        RtaRealReq req1 = new RtaRealReq();
        req1.setAdList(Arrays.asList(
                new RtaIdAd("426000", RtaAd.youku_rta)
        ));
        assertTrue(youkuAdHandler.supports(req1));
        
        // 不包含优酷广告
        RtaRealReq req2 = new RtaRealReq();
        req2.setAdList(Arrays.asList(
                new RtaIdAd("aqylh001", RtaAd.aiqiyi)
        ));
        assertFalse(youkuAdHandler.supports(req2));
        
        // 混合场景
        RtaRealReq req3 = new RtaRealReq();
        req3.setAdList(Arrays.asList(
                new RtaIdAd("aqylh001", RtaAd.aiqiyi),
                new RtaIdAd("426000", RtaAd.youku_rta),
                new RtaIdAd("gdlhhw", RtaAd.gaode)
        ));
        assertTrue(youkuAdHandler.supports(req3));
    }
}

