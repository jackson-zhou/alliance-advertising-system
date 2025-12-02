package com.lwz.ads.controller;

import com.lwz.ads.bean.DingTalkRobotMsg;
import com.lwz.ads.constant.Const;
import com.lwz.ads.service.DingTalkRobotService;
import com.lwz.ads.util.IPUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;

/**
 * @author liweizhou 2020/2/10
 */
@Slf4j
@Profile("dev")
@RestController
public class TestController {

    @Autowired
    private DingTalkRobotService dingTalkRobotService;

    @GetMapping("test")
    public String testUrlParam(@RequestParam Map<String, Object> param, HttpServletRequest request) {
        String ip = IPUtils.getRealIp(request);
        log.info("testUrlParam ip:{} param:{}", ip, param);
        return "success";
    }

    @GetMapping("test/robot")
    public String testRobot() {
        dingTalkRobotService.notify(Const.DING_ROBOT_URL, DingTalkRobotMsg.buildText().content("告警测试").build());
        return "success";
    }

}
