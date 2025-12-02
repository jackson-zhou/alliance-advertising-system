package com.lwz.ads.service.rta.channel;

import com.lwz.ads.bean.rta.WangYiYunYinYueRtaReq;
import com.lwz.ads.bean.rta.WangYiYunYinYueRtaResp;
import com.lwz.ads.constant.RtaChannel;
import com.lwz.ads.service.rta.RtaIdAd;
import com.lwz.ads.service.rta.RtaIdResult;
import com.lwz.ads.service.rta.RtaSrcResult;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 网易云音乐渠道处理器测试
 */
@SpringBootTest
public class WangYiYunYinYueChannelHandlerTest {

    private final WangYiYunYinYueChannelHandler handler = new WangYiYunYinYueChannelHandler();

    @Test
    public void testChannel() {
        assertEquals(RtaChannel.wangyiyunyinyue, handler.channel());
    }

    @Test
    public void testToRtaRealReq() {
        WangYiYunYinYueRtaReq req = new WangYiYunYinYueRtaReq();
        req.setReq_id("test_req_123");
        req.setRta_plan_ids(Arrays.asList("plan1", "plan2"));

        WangYiYunYinYueRtaReq.Device device = new WangYiYunYinYueRtaReq.Device();
        device.setImei_md5("test_imei_md5");
        device.setOaid("test_oaid");
        device.setIdfa("test_idfa");
        device.setCaid("test_caid");
        device.setCaid_version("1.0");
        device.setPre_caid("test_pre_caid");
        device.setPre_caid_version("0.9");
        req.setDevice(device);


    }
}
