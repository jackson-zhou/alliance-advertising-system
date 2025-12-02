package com.admanager.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Autowired
    private LoginInterceptor loginInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(loginInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns("/", "/login", "/loginController.do", "/myUser.do", "/logout", "/about", "/health", "/version",
                                   "/api/**", "/company/api/**", "/channel/api/**", "/admin/api/**", "/api/documents/**",
                                   "/click-record/api/**", "/convert-record/api/**", "/auth-user/api/**",
                                   "/actuator/**",
                                   "/static/**", "/assets/**", "/css/**", "/js/**", "/images/**");
    }
}
