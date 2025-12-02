package com.lwz.ads.controller;

import com.lwz.ads.bean.Response;
import com.lwz.ads.mapper.SysConfigMapper;
import com.lwz.ads.service.MonitorService;
import com.lwz.ads.service.impl.ClickRecordServiceImpl;
import com.lwz.ads.util.IPUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletRequest;

/**
 * @author liweizhou 2021/3/13
 */
@Slf4j
@RestController
public class MonitorController {

    @Autowired
    private MonitorService monitorService;

    @Autowired
    private ClickRecordServiceImpl clickRecordService;

    @Autowired
    private SysConfigMapper sysConfigMapper;

    @RequestMapping("/monitor")
    public Response monitor(HttpServletRequest request) {
        String requestIp = IPUtils.getRealIp(request);
        log.info("monitor:{}", requestIp);
        return Response.success(monitorService.monitorStat());
    }

    @RequestMapping("/refreshExecutor")
    public Response refreshExecutor(@RequestParam Long id) {
        return Response.success(clickRecordService.removeExecutor(id));
    }

    @RequestMapping("sysConfig")
    public Response sysConfig(@RequestParam String key, @RequestParam String value) {
        log.info("sysConfig start key:{} value:{}", key, value);
        sysConfigMapper.insertOrUpdate(key, value);
        log.info("sysConfig end key:{} value:{}", key, value);
        return Response.success();
    }

}
