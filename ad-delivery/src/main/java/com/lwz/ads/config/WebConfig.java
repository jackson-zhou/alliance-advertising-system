package com.lwz.ads.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.protobuf.ProtobufHttpMessageConverter;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

/**
 * @author liweizhou 2024/8/21
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {
    @Override
    public void extendMessageConverters(List<HttpMessageConverter<?>> converters) {
        converters.add(1, new ProtobufHttpMessageConverter());
    }
    /**
     * 配置CORS跨域支持
     * 允许的来源可通过环境变量 CORS_ALLOWED_ORIGINS 配置，多个用逗号分隔
     */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        String allowedOrigins = System.getProperty("cors.allowed.origins", 
            "http://localhost:8080,http://127.0.0.1:8080");
        String[] origins = allowedOrigins.split(",");
        registry.addMapping("/**")
                // 允许的来源：可通过环境变量配置
                .allowedOrigins(origins)
                // 允许所有HTTP方法
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS", "HEAD")
                // 允许所有请求头
                .allowedHeaders("*")
                // 允许携带凭证（cookies等）
                .allowCredentials(true)
                // 预检请求缓存时间
                .maxAge(3600);
    }
}
