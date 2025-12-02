package com.admanager.controller;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.io.IOException;
import java.io.InputStream;

/**
 * Home controller for main application pages
 * 已迁移到前端 SPA，这些路由由 FrontendSpaController 统一处理
 * 保留这些方法以保持兼容性，但实际返回前端 SPA
 */
@Controller
public class HomeController {
    
    /**
     * About page - 返回前端 SPA
     */
    @GetMapping("/about")
    @ResponseBody
    public byte[] about() throws IOException {
        ClassPathResource resource = new ClassPathResource("static/app/index.html");
        if (!resource.exists()) {
            throw new RuntimeException("前端SPA未构建");
        }
        try (InputStream inputStream = resource.getInputStream()) {
            return inputStream.readAllBytes();
        }
    }
    
    /**
     * Health check page - 返回前端 SPA
     */
    @GetMapping("/health")
    @ResponseBody
    public byte[] health() throws IOException {
        ClassPathResource resource = new ClassPathResource("static/app/index.html");
        if (!resource.exists()) {
            throw new RuntimeException("前端SPA未构建");
        }
        try (InputStream inputStream = resource.getInputStream()) {
            return inputStream.readAllBytes();
        }
    }
    
    /**
     * 原系统测试页面 - 返回前端 SPA
     */
    @GetMapping("/original-test")
    @ResponseBody
    public byte[] originalTest() throws IOException {
        ClassPathResource resource = new ClassPathResource("static/app/index.html");
        if (!resource.exists()) {
            throw new RuntimeException("前端SPA未构建");
        }
        try (InputStream inputStream = resource.getInputStream()) {
            return inputStream.readAllBytes();
        }
    }
    
    /**
     * 现代化管理后台 - 返回前端 SPA
     */
    @GetMapping("/admin")
    @ResponseBody
    public byte[] adminDashboard() throws IOException {
        ClassPathResource resource = new ClassPathResource("static/app/index.html");
        if (!resource.exists()) {
            throw new RuntimeException("前端SPA未构建");
        }
        try (InputStream inputStream = resource.getInputStream()) {
            return inputStream.readAllBytes();
        }
    }
    
    /**
     * 管理后台静态页面
     */
    @GetMapping("/admin-dashboard")
    public String adminDashboardStatic() {
        return "redirect:/admin-dashboard.html";
    }
}
