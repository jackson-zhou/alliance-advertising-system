package com.admanager.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * 支持原来系统的页面路由
 */
@Controller
@RequestMapping("/original")
public class OriginalController {

    // 旧系统静态转发路由已不再使用

    /**
     * 原来的统计主页
     */
    

    /**
     * 原来的微博页面
     */
    

    /**
     * 原来的财务报告页面
     */
    

    /**
     * 原来的RTA统计页面
     */
    

    /**
     * 原来的点击记录页面
     */
    

    /**
     * 原来的点击统计页面
     */
    

    /**
     * 原来的转化统计页面
     */
    

    /**
     * 原来的广告报告页面
     */
    

    /**
     * 原来的广告报告开放页面
     */
    

    /**
     * 原来的广告拒绝分析页面
     */
    @GetMapping("/admin/adDeclineAnalysis")
    public String adDeclineAnalysis() {
        return "forward:/admin/adDeclineAnalysis.html";
    }
}
