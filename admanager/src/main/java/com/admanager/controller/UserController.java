package com.admanager.controller;

import com.admanager.entity.User;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
public class UserController {

    private final JdbcTemplate admanagerJdbcTemplate;

    public UserController(@Qualifier("admanagerJdbcTemplate") JdbcTemplate admanagerJdbcTemplate) {
        this.admanagerJdbcTemplate = admanagerJdbcTemplate;
    }

    // 获取当前登录用户信息 - 对应原系统的myUser.do
    @GetMapping("/myUser.do")
    public ResponseEntity<Map<String, Object>> getMyUser(HttpServletRequest request) {
        HttpSession session = request.getSession();
        User user = (User) session.getAttribute("USER_SESSION");
        
        if (user == null) {
            // 未登录时返回 401，前端会据此重定向到登录页面
            return ResponseEntity.status(401).build();
        }
        
        Map<String, Object> response = new HashMap<>();
        response.put("userName", user.getUsername());
        response.put("realName", user.getRealname());
        response.put("email", null); // User实体中没有email字段
        response.put("mobile", null); // User实体中没有mobile字段
        response.put("status", user.isActive() ? 1 : 0);
        response.put("createTime", null); // User实体中没有createTime字段
        response.put("lastLoginTime", null); // User实体中没有lastLoginTime字段
        
        // 查询用户角色
        try {
            String sql = "SELECT r.rolecode " +
                    "FROM t_s_base_user u " +
                    "LEFT JOIN t_s_role_user ru ON u.ID = ru.userid " +
                    "LEFT JOIN t_s_role r ON ru.roleid = r.ID " +
                    "WHERE u.ID = ?";
            List<String> roleCodes = admanagerJdbcTemplate.queryForList(sql, String.class, user.getId())
                    .stream()
                    .filter(roleCode -> roleCode != null && !roleCode.trim().isEmpty())
                    .collect(Collectors.toList());
            response.put("roles", roleCodes);
        } catch (Exception e) {
            // 如果查询失败，返回空角色列表
            response.put("roles", List.of());
            System.err.println("查询用户角色失败: " + e.getMessage());
        }
        
        return ResponseEntity.ok(response);
    }

    // 用户登出
    @PostMapping("/logout.do")
    public ResponseEntity<Map<String, Object>> logout(HttpServletRequest request) {
        HttpSession session = request.getSession();
        session.invalidate();
        
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "登出成功");
        response.put("redirectUrl", "/login.html");
        
        return ResponseEntity.ok(response);
    }

    // 检查用户登录状态
    @GetMapping("/checkLogin.do")
    public ResponseEntity<Map<String, Object>> checkLogin(HttpServletRequest request) {
        HttpSession session = request.getSession();
        User user = (User) session.getAttribute("USER_SESSION");
        
        Map<String, Object> response = new HashMap<>();
        if (user != null) {
            response.put("success", true);
            response.put("message", "用户已登录");
            response.put("data", user);
        } else {
            response.put("success", false);
            response.put("message", "用户未登录");
            response.put("redirectUrl", "/login.html");
        }
        
        return ResponseEntity.ok(response);
    }

    // API端点：检查用户登录状态（用于前端JavaScript调用）
    @GetMapping("/api/user/checkLogin")
    public ResponseEntity<Map<String, Object>> checkLoginApi(HttpServletRequest request) {
        HttpSession session = request.getSession();
        User user = (User) session.getAttribute("USER_SESSION");
        
        Map<String, Object> response = new HashMap<>();
        if (user != null) {
            response.put("success", true);
            response.put("message", "用户已登录");
            response.put("data", user);
        } else {
            response.put("success", false);
            response.put("message", "用户未登录");
            response.put("redirectUrl", "/loginController.do?normalMode");
        }
        
        return ResponseEntity.ok(response);
    }
}
