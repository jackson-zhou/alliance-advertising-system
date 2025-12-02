package com.admanager.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.lang.NonNull;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class StaticResourceConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(@NonNull ResourceHandlerRegistry registry) {
        // 配置前端 SPA 的资源文件（JS/CSS）
        registry.addResourceHandler("/assets/**")
                .addResourceLocations("classpath:/static/app/assets/")
                .setCachePeriod(0);
        
        // 配置图片资源（验证码图片等）
        registry.addResourceHandler("/images/**")
                .addResourceLocations("classpath:/static/app/images/")
                .setCachePeriod(0);
        
        // 配置项目内的HTML文件作为静态资源
        registry.addResourceHandler("/original/**")
                .addResourceLocations("classpath:/static/external/")
                .setCachePeriod(0);
        
        // 配置原来的admin路径
        registry.addResourceHandler("/admin/**")
                .addResourceLocations("classpath:/static/external/admin/")
                .setCachePeriod(0);
        
        // 配置原来的根路径
        registry.addResourceHandler("/original-index/**")
                .addResourceLocations("classpath:/static/external/")
                .setCachePeriod(0);
        
        // 添加调试信息
        System.out.println("✅ 静态资源配置已加载");
        System.out.println("📁 前端资源路径: /assets/** -> classpath:/static/app/assets/");
        System.out.println("📁 图片资源路径: /images/** -> classpath:/static/app/images/");
        System.out.println("📁 项目内HTML路径: classpath:/static/external/");
    }
}
