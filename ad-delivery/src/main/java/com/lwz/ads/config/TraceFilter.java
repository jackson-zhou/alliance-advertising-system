package com.lwz.ads.config;

import com.lwz.ads.util.MDCUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.cors.CorsUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Component
public class TraceFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        
        //跨域
        if (CorsUtils.isCorsRequest(request)) {
            String origin = request.getHeader(HttpHeaders.ORIGIN);
            // 允许的域名列表，可通过环境变量配置
            String allowedDomains = System.getProperty("cors.allowed.domains", "localhost,127.0.0.1");
            boolean allow = origin != null && (
                origin.contains("localhost") ||
                origin.contains("127.0.0.1") ||
                allowedDomains.contains(origin.replace("https://", "").replace("http://", "").split(":")[0])
            );
            if (allow) {
                //通过
                response.addHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, origin);
                response.addHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS, Boolean.TRUE.toString());
                if (CorsUtils.isPreFlightRequest(request)) {
                    //OPTIONS
                    response.addHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS, request.getHeader(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD));
                    response.addHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS, request.getHeader(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS));
                    return;
                }
            } else {
                //拒绝
                response.setStatus(HttpStatus.FORBIDDEN.value());
                response.getOutputStream().write("Invalid CORS request".getBytes(StandardCharsets.UTF_8));
                response.flushBuffer();
            }
        }
        
        MDCUtils.putContext("url=" + request.getServletPath());
        try {
            filterChain.doFilter(request, response);
        } finally {
            MDCUtils.clearContext();
        }
    }
}
