package com.admanager.controller;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.io.IOException;
import java.io.InputStream;

/**
 * Dashboard controller for authenticated users
 * 已迁移到前端 SPA
 */
@Controller
public class DashboardController {
    
    /**
     * Dashboard page - 返回前端 SPA
     */
    @GetMapping("/dashboard")
    @ResponseBody
    public byte[] dashboard() throws IOException {
        ClassPathResource resource = new ClassPathResource("static/app/index.html");
        if (!resource.exists()) {
            throw new RuntimeException("前端SPA未构建");
        }
        try (InputStream inputStream = resource.getInputStream()) {
            return inputStream.readAllBytes();
        }
    }
    
}
