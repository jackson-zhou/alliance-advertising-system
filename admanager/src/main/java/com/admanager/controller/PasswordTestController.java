package com.admanager.controller;

import com.admanager.util.PasswordUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 密码测试控制器，用于测试密码加密和验证功能
 */
@RestController
@RequestMapping("/password-test")
public class PasswordTestController {
    @Autowired
    private JdbcTemplate jdbcTemplate; // 默认数据源：almonds
    
    /**
     * 测试密码加密
     */
    @GetMapping("/encrypt")
    public Map<String, Object> testEncrypt(@RequestParam String password) {
        Map<String, Object> result = new HashMap<>();
        
        try {
            String md5Hash = PasswordUtil.md5(password);
            
            Map<String, String> hashes = new HashMap<>();
            hashes.put("original", password);
            hashes.put("md5", md5Hash);
            hashes.put("md5_first_16", md5Hash.substring(0, 16));
            hashes.put("md5_last_16", md5Hash.substring(16, 32));
            
            result.put("success", true);
            result.put("message", "密码加密成功");
            result.put("data", hashes);
            
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "密码加密失败: " + e.getMessage());
            result.put("data", null);
        }
        
        return result;
    }
    
    /**
     * 测试密码验证
     */
    @GetMapping("/verify")
    public Map<String, Object> testVerify(@RequestParam String inputPassword, 
                                        @RequestParam String storedPassword) {
        Map<String, Object> result = new HashMap<>();
        
        try {
            boolean isValid = PasswordUtil.verifyPassword(inputPassword, storedPassword);
            
            Map<String, Object> data = new HashMap<>();
            data.put("input_password", inputPassword);
            data.put("stored_password", storedPassword);
            data.put("is_valid", isValid);
            
            result.put("success", true);
            result.put("message", isValid ? "密码验证成功" : "密码验证失败");
            result.put("data", data);
            
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "密码验证失败: " + e.getMessage());
            result.put("data", null);
        }
        
        return result;
    }

    /**
     * 测试Jeecg PBE校验：返回 encrypt(username,inputPassword) 以及与数据库比对结果
     */
    @GetMapping("/pbe-verify")
    public Map<String, Object> pbeVerify(@RequestParam String username,
                                         @RequestParam String inputPassword) {
        Map<String, Object> result = new HashMap<>();
        try {
            String stored = jdbcTemplate.queryForObject(
                    "SELECT password FROM t_s_base_user WHERE username = ?",
                    String.class, username);
            String enc = PasswordUtil.encrypt(username, inputPassword, PasswordUtil.getStaticSalt());
            boolean ok = stored != null && stored.equalsIgnoreCase(enc);

            Map<String, Object> data = new HashMap<>();
            data.put("username", username);
            data.put("inputPassword", inputPassword);
            data.put("storedPassword", stored);
            data.put("encrypted", enc);
            data.put("match", ok);

            result.put("success", true);
            result.put("message", ok ? "匹配" : "不匹配");
            result.put("data", data);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", e.getMessage());
        }
        return result;
    }
    
    /**
     * 生成常见密码的哈希值
     */
    @GetMapping("/common-passwords")
    public Map<String, Object> generateCommonPasswords() {
        Map<String, Object> result = new HashMap<>();
        
        try {
            String[] commonPasswords = {"123456", "admin", "password", "12345678", "qwerty"};
            Map<String, Map<String, String>> passwordHashes = new HashMap<>();
            
            for (String password : commonPasswords) {
                Map<String, String> hashes = new HashMap<>();
                hashes.put("md5", PasswordUtil.md5(password));
                hashes.put("md5_first_16", PasswordUtil.md5(password).substring(0, 16));
                hashes.put("md5_last_16", PasswordUtil.md5(password).substring(16, 32));
                
                passwordHashes.put(password, hashes);
            }
            
            result.put("success", true);
            result.put("message", "常见密码哈希值生成成功");
            result.put("data", passwordHashes);
            
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "生成失败: " + e.getMessage());
            result.put("data", null);
        }
        
        return result;
    }
}
