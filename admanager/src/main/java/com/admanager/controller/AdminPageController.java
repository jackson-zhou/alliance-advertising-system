package com.admanager.controller;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.io.IOException;
import java.io.InputStream;

@Controller
public class AdminPageController {

    /**
     * 所有管理页面已迁移到前端 SPA，返回前端 index.html
     */
    private byte[] getFrontendSpa() throws IOException {
        ClassPathResource resource = new ClassPathResource("static/app/index.html");
        if (!resource.exists()) {
            throw new RuntimeException("前端SPA未构建");
        }
        try (InputStream inputStream = resource.getInputStream()) {
            return inputStream.readAllBytes();
        }
    }

    @GetMapping({"/admin/clickStat", "/original/admin/clickStat"})
    @ResponseBody
    public byte[] clickStat() throws IOException {
        return getFrontendSpa();
    }

    @GetMapping({"/admin/convertStat", "/original/admin/convertStat"})
    @ResponseBody
    public byte[] convertStat() throws IOException {
        return getFrontendSpa();
    }

    @GetMapping({"/admin/adReport", "/original/admin/adReport"})
    @ResponseBody
    public byte[] adReport() throws IOException {
        return getFrontendSpa();
    }

    @GetMapping({"/admin/adReportOpen", "/original/admin/adReportOpen"})
    @ResponseBody
    public byte[] adReportOpen() throws IOException {
        return getFrontendSpa();
    }

    @GetMapping({"/admin/adDeclineAnalysis", "/original/admin/adDeclineAnalysis"})
    @ResponseBody
    public byte[] adDeclineAnalysis() throws IOException {
        return getFrontendSpa();
    }
}


