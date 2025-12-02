package com.admanager.controller;

import com.admanager.entity.User;
import com.admanager.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.util.HashMap;
import java.util.Map;

@Controller
public class LoginController {

    @Autowired
    private UserService userService;

    /**
     * 普通模式登录页面 - 已迁移到前端 SPA，重定向到 /login
     */
    @GetMapping("/loginController.do")
    public String normalMode(@RequestParam(value = "normalMode", required = false) String normalMode,
                           HttpServletRequest request,
                           HttpServletResponse response,
                           Model model) {
        
        // 检查用户是否已登录
        HttpSession session = request.getSession();
        User currentUser = (User) session.getAttribute("USER_SESSION");
        
        if (currentUser != null) {
            // 用户已登录，重定向到主页
            return "redirect:/";
        }
        
        // 用户未登录，重定向到前端 SPA 的登录页面
        return "redirect:/login";
    }

    /**
     * 处理登录请求
     */
    @PostMapping("/loginController.do")
    @ResponseBody
    public Map<String, Object> login(@RequestParam String username,
                                   @RequestParam String password,
                                   HttpServletRequest request) {
        
        Map<String, Object> result = new HashMap<>();
        
        try {
            // 验证用户名和密码
            User user = userService.authenticate(username, password);
            
            if (user != null) {
                // 登录成功
                HttpSession session = request.getSession();
                session.setAttribute("USER_SESSION", user);
                
                result.put("success", true);
                result.put("message", "登录成功");
                result.put("redirectUrl", "/");
            } else {
                // 登录失败
                result.put("success", false);
                result.put("message", "用户名或密码错误");
            }
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "登录失败：" + e.getMessage());
        }
        
        return result;
    }

    /**
     * 退出登录
     */
    @GetMapping("/logout")
    public String logout(HttpServletRequest request) {
        HttpSession session = request.getSession();
        session.invalidate();
        return "redirect:/login";
    }

    /**
     * 主页 - 已迁移到前端SPA，重定向到根路径
     */
    @GetMapping("/home")
    public String home() {
        return "redirect:/";
    }
}
