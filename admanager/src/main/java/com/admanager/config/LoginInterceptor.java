package com.admanager.config;

import com.admanager.entity.User;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@Component
public class LoginInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 不需要登录的路径
        String[] excludePaths = {
            "/",
            "/login",
            "/loginController.do",
            "/myUser.do",
            "/logout",
            "/about",
            "/health",
            "/version",
            "/db-test/**",
            "/static/**",
            "/assets/**",
            "/css/**",
            "/js/**",
            "/images/**"
        };
        
        String requestURI = request.getRequestURI();
        
        // 检查是否是排除的路径
        for (String excludePath : excludePaths) {
            if (excludePath.endsWith("/**")) {
                String basePath = excludePath.substring(0, excludePath.length() - 2);
                if (requestURI.startsWith(basePath)) {
                    return true;
                }
            } else if (requestURI.equals(excludePath)) {
                return true;
            }
        }
        
        // 检查用户是否已登录
        HttpSession session = request.getSession();
        User user = (User) session.getAttribute("USER_SESSION");
        
        if (user == null) {
            // 用户未登录，重定向到前端 SPA 登录页面
            response.sendRedirect("/login");
            return false;
        }
        
        return true;
    }
}
