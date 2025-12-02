package com.admanager.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 数据库连接测试控制器
 */
@RestController
@RequestMapping("/db-test")
public class DatabaseTestController {
    
    @Autowired
    private JdbcTemplate jdbcTemplate;
    
    /**
     * 测试数据库连接
     */
    @GetMapping("/connection")
    public Map<String, Object> testConnection() {
        Map<String, Object> result = new HashMap<>();
        
        try {
            // 测试数据库连接
            String sql = "SELECT COUNT(*) FROM t_s_base_user";
            Integer userCount = jdbcTemplate.queryForObject(sql, Integer.class);
            
            result.put("code", 200);
            result.put("message", "数据库连接成功");
            Map<String, Object> data = new HashMap<>();
            data.put("users_count", userCount);
            result.put("data", data);
            
            System.out.println("✅ 数据库连接测试成功");
            System.out.println("📊 用户表记录数: " + userCount);
            
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "数据库连接失败: " + e.getMessage());
            result.put("data", null);
            
            System.err.println("❌ 数据库连接测试失败: " + e.getMessage());
            e.printStackTrace();
        }
        
        return result;
    }
    
    /**
     * 测试查询现有数据
     */
    @GetMapping("/data")
    public Map<String, Object> testDataQuery() {
        Map<String, Object> result = new HashMap<>();
        
        try {
            // 尝试查询用户数据
            String sql = "SELECT username, realname, status FROM t_s_base_user LIMIT 5";
            List<Map<String, Object>> users = jdbcTemplate.queryForList(sql);
            
            result.put("code", 200);
            result.put("message", "数据查询成功");
            Map<String, Object> data = new HashMap<>();
            data.put("users", users);
            result.put("data", data);
            
            System.out.println("✅ 数据查询测试成功");
            System.out.println("📊 查询到 " + users.size() + " 个用户");
            
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "数据查询失败: " + e.getMessage());
            result.put("data", null);
            
            System.err.println("❌ 数据查询测试失败: " + e.getMessage());
            e.printStackTrace();
        }
        
        return result;
    }
}
