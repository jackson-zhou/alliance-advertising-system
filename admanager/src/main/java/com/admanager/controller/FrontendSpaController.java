package com.admanager.controller;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.io.IOException;
import java.io.InputStream;

@Controller
public class FrontendSpaController {

    // 将主要入口路由都转发到构建产物 /app/index.html
    @GetMapping({
            "/", "/home",
            "/login",
            "/company", "/channel", "/ad-promotion", "/click-record", "/convert-record",
            "/media", "/company_detail", "/channel_detail", "/ad-promotion-detail",
            "/admin/clickStat", "/admin/convertStat", "/admin/adReport", "/admin/adReportOpen", "/admin/adDeclineAnalysis",
            "/about", "/dashboard", "/health", "/rtaStat", "/original-test"
    })
    @ResponseBody
    public byte[] index() throws IOException {
        ClassPathResource resource = new ClassPathResource("static/app/index.html");
        if (!resource.exists()) {
            throw new RuntimeException("前端SPA未构建，请先运行 'cd frontend && npm run build'");
        }
        // 使用 InputStream 读取，支持 JAR 内的资源
        try (InputStream inputStream = resource.getInputStream()) {
            return inputStream.readAllBytes();
        }
    }
}


