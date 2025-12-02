package com.lwz.ads.controller;

import com.lwz.ads.bean.DingTalkRobotMsg;
import com.lwz.ads.constant.Const;
import com.lwz.ads.service.DingTalkRobotService;
import com.lwz.ads.service.rta.ad.*;
import com.lwz.ads.util.IPUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import java.util.UUID;

/**
 * @author liweizhou 2020/2/10
 */
@Slf4j
@Profile("dev")
@RestController
public class TestController {

    private final RestTemplate restTemplate = new RestTemplate();

    @Autowired
    private KuaishouLaHuoAdHandler kuaishouLaHuoAdHandler;

    @Autowired
    private KuaishouLaXinAdHandler kuaishouLaXinAdHandler;

    @Autowired
    private AiqiyiAdHandler aiqiyiAdHandler;

    @Autowired
    private KuaishouLaXinV2AdHandler kuaishouLaXinV2AdHandler;

    @Autowired
    private DingTalkRobotService dingTalkRobotService;

    @Autowired
    private JdjrAdHandler jdjrAdHandler;

    @Autowired
    private GaodeAdHandler gaodeAdHandler;

    @Autowired
    private ElemeAdHandler elemeAdHandler;

    @GetMapping("test")
    public String testUrlParam(@RequestParam Map<String, Object> param, HttpServletRequest request) {
        String ip = IPUtils.getRealIp(request);
        log.info("testUrlParam ip:{} param:{}", ip, param);
        return "success";
    }

    @GetMapping("test/rta/lh")
    public Object testRtaLh(String oaid) throws Exception{
        String reqId = UUID.randomUUID().toString();
        return kuaishouLaHuoAdHandler.doRequestRta(restTemplate, reqId, oaid, null, null, KuaishouLaHuoAdHandler.SUPPORT_ADS.stream().map(ad -> new com.lwz.ads.service.rta.RtaIdAd("test", ad)).collect(java.util.stream.Collectors.toList()));

    }

    @GetMapping("test/rta/lx")
    public Object testRtaLx(String oaid) throws Exception{
        String reqId = UUID.randomUUID().toString();
        return kuaishouLaXinV2AdHandler.doRequestRta(restTemplate, reqId, oaid, null, null, KuaishouLaXinV2AdHandler.SUPPORT_ADS.stream().map(ad -> new com.lwz.ads.service.rta.RtaIdAd("test", ad)).collect(java.util.stream.Collectors.toList()));
    }

    @GetMapping("test/rta/aiqiyi")
    public Object testRtaAiqiyi(String oaid) throws Exception {
        String reqId = UUID.randomUUID().toString();
        return aiqiyiAdHandler.doRequestRta(restTemplate, reqId, oaid, null, null, AiqiyiAdHandler.SUPPORT_ADS.stream().map(ad -> new com.lwz.ads.service.rta.RtaIdAd("test", ad)).collect(java.util.stream.Collectors.toList()));
    }

    @GetMapping("test/rta/jdjr")
    public Object testRtaJdjr(String oaid) throws Exception {
        String reqId = UUID.randomUUID().toString();
        return jdjrAdHandler.doRequestRta(restTemplate, reqId, oaid, null, null, JdjrAdHandler.SUPPORT_ADS.stream().map(ad -> new com.lwz.ads.service.rta.RtaIdAd("test", ad)).collect(java.util.stream.Collectors.toList()));
    }

    @GetMapping("test/rta/gaode")
    public Object testRtaGaode(String oaid) throws Exception {
        String reqId = UUID.randomUUID().toString();
        return gaodeAdHandler.doRequestRta(restTemplate, reqId, oaid, null, null, GaodeAdHandler.SUPPORT_ADS.stream().map(ad -> new com.lwz.ads.service.rta.RtaIdAd("test", ad)).collect(java.util.stream.Collectors.toList()));
    }

    @GetMapping("test/rta/eleme")
    public Object testRtaEleme(String oaid, String oaidMd5, String imeiMd5) throws Exception {
        String reqId = UUID.randomUUID().toString();
        return elemeAdHandler.doRequestRta(restTemplate, reqId, oaid, oaidMd5, imeiMd5, ElemeAdHandler.SUPPORT_ADS.stream().map(ad -> new com.lwz.ads.service.rta.RtaIdAd("test", ad)).collect(java.util.stream.Collectors.toList()));
    }

    @GetMapping("test/robot")
    public String testRobot() {
        dingTalkRobotService.notify(Const.DING_ROBOT_URL, DingTalkRobotMsg.buildText().content("告警测试").build());
        return "success";
    }

}
