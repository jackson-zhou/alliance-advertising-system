package com.admanager.controller;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 授权用户管理控制器
 */
@RestController
@RequestMapping("/auth-user/api")
public class AuthUserController {

    private final JdbcTemplate adsJdbcTemplate;

    public AuthUserController(@Qualifier("adsJdbcTemplate") JdbcTemplate adsJdbcTemplate) {
        this.adsJdbcTemplate = adsJdbcTemplate;
    }

    /**
     * 获取授权用户列表
     */
    @GetMapping("/list")
    public Map<String, Object> list(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "rows", defaultValue = "20") int rows,
            @RequestParam(value = "userCode", required = false) String userCode,
            @RequestParam(value = "adId", required = false) String adId
    ) {
        int offset = (page - 1) * rows;
        Map<String, Object> result = new HashMap<>();
        
        try {
            StringBuilder where = new StringBuilder();
            List<Object> args = new ArrayList<>();
            
            if (userCode != null && !userCode.trim().isEmpty()) {
                where.append(" WHERE u.user_code = ?");
                args.add(userCode);
            }
            if (adId != null && !adId.trim().isEmpty()) {
                if (where.length() == 0) {
                    where.append(" WHERE");
                } else {
                    where.append(" AND");
                }
                where.append(" u.ad_id = ?");
                args.add(Integer.parseInt(adId));
            }
            
            String baseSql = "SELECT u.id, u.user_code, u.ad_id, a.ad_name, u.create_time " +
                    "FROM auth_user_ad u " +
                    "LEFT JOIN advertisement a ON u.ad_id = a.id";
            
            String countSql = "SELECT COUNT(*) FROM auth_user_ad u" + where;
            Long total = adsJdbcTemplate.queryForObject(countSql, Long.class, args.toArray());
            
            String selectSql = baseSql + where + " ORDER BY u.create_time DESC LIMIT ? OFFSET ?";
            List<Object> dataArgs = new ArrayList<>(args);
            dataArgs.add(rows);
            dataArgs.add(offset);
            
            List<Map<String, Object>> rowsData = adsJdbcTemplate.queryForList(selectSql, dataArgs.toArray());
            
            result.put("code", 0);
            result.put("message", "success");
            result.put("data", rowsData);
            result.put("total", total);
            
        } catch (Exception e) {
            result.put("code", -1);
            result.put("message", "查询失败: " + e.getMessage());
            result.put("data", new ArrayList<>());
            result.put("total", 0);
            e.printStackTrace();
        }
        
        return result;
    }

    /**
     * 获取用户下拉选项
     */
    @GetMapping("/userOptions")
    public Map<String, Object> getUserOptions() {
        Map<String, Object> result = new HashMap<>();
        try {
            // 从数据库中获取所有唯一的 user_code
            String sql = "SELECT DISTINCT user_code FROM auth_user_ad ORDER BY user_code";
            List<String> userCodes = adsJdbcTemplate.queryForList(sql, String.class);
            
            // 用户代码到名称的映射
            Map<String, String> userCodeMap = new HashMap<>();
            userCodeMap.put("xinmeijinfeng", "新美金丰");
            userCodeMap.put("dingyouyuansu", "丁酉元素");
            userCodeMap.put("hengweichangxiang", "恒伟畅想");
            userCodeMap.put("zhongyi", "众熠");
            userCodeMap.put("maocheng", "懋诚");
            userCodeMap.put("youhuikeji", "优惠科技");
            userCodeMap.put("shenzhenlanyu", "深圳蓝宇");
            userCodeMap.put("yixinghudong", "意星互动");
            userCodeMap.put("youqiankeji", "优仟科技");
            
            List<Map<String, Object>> options = new ArrayList<>();
            for (String code : userCodes) {
                Map<String, Object> option = new HashMap<>();
                option.put("value", code);
                option.put("label", userCodeMap.getOrDefault(code, code));
                options.add(option);
            }
            
            result.put("code", 0);
            result.put("data", options);
        } catch (Exception e) {
            result.put("code", -1);
            result.put("message", "获取失败: " + e.getMessage());
            result.put("data", new ArrayList<>());
        }
        return result;
    }

    /**
     * 获取广告下拉选项
     */
    @GetMapping("/adOptions")
    public Map<String, Object> getAdOptions() {
        Map<String, Object> result = new HashMap<>();
        try {
            String sql = "SELECT id, ad_name FROM advertisement ORDER BY id";
            List<Map<String, Object>> ads = adsJdbcTemplate.queryForList(sql);
            
            List<Map<String, Object>> options = new ArrayList<>();
            for (Map<String, Object> ad : ads) {
                Map<String, Object> option = new HashMap<>();
                option.put("value", ad.get("id"));
                option.put("label", ad.get("id") + "-" + ad.get("ad_name"));
                options.add(option);
            }
            
            result.put("code", 0);
            result.put("data", options);
        } catch (Exception e) {
            result.put("code", -1);
            result.put("message", "获取失败: " + e.getMessage());
            result.put("data", new ArrayList<>());
        }
        return result;
    }

    /**
     * 新增授权用户
     */
    @PostMapping("/add")
    @Transactional
    public Map<String, Object> add(
            @RequestParam String userCode,
            @RequestParam String adId
    ) {
        Map<String, Object> result = new HashMap<>();
        try {
            // 检查是否已存在
            String checkSql = "SELECT COUNT(*) FROM auth_user_ad WHERE user_code = ? AND ad_id = ?";
            Integer count = adsJdbcTemplate.queryForObject(checkSql, Integer.class, userCode, Integer.parseInt(adId));
            if (count != null && count > 0) {
                result.put("code", -1);
                result.put("message", "该授权关系已存在");
                return result;
            }
            
            String sql = "INSERT INTO auth_user_ad (user_code, ad_id, create_time) VALUES (?, ?, NOW())";
            adsJdbcTemplate.update(sql, userCode, Integer.parseInt(adId));
            
            result.put("code", 0);
            result.put("message", "新增成功");
        } catch (Exception e) {
            result.put("code", -1);
            result.put("message", "新增失败: " + e.getMessage());
            e.printStackTrace();
        }
        return result;
    }

    /**
     * 编辑授权用户
     */
    @PostMapping("/edit")
    @Transactional
    public Map<String, Object> edit(
            @RequestParam String id,
            @RequestParam String userCode,
            @RequestParam String adId
    ) {
        Map<String, Object> result = new HashMap<>();
        try {
            // 检查是否已存在（排除当前记录）
            String checkSql = "SELECT COUNT(*) FROM auth_user_ad WHERE user_code = ? AND ad_id = ? AND id != ?";
            Integer count = adsJdbcTemplate.queryForObject(checkSql, Integer.class, userCode, Integer.parseInt(adId), Integer.parseInt(id));
            if (count != null && count > 0) {
                result.put("code", -1);
                result.put("message", "该授权关系已存在");
                return result;
            }
            
            String sql = "UPDATE auth_user_ad SET user_code = ?, ad_id = ? WHERE id = ?";
            adsJdbcTemplate.update(sql, userCode, Integer.parseInt(adId), Integer.parseInt(id));
            
            result.put("code", 0);
            result.put("message", "编辑成功");
        } catch (Exception e) {
            result.put("code", -1);
            result.put("message", "编辑失败: " + e.getMessage());
            e.printStackTrace();
        }
        return result;
    }

    /**
     * 删除授权用户
     */
    @PostMapping("/delete")
    @Transactional
    public Map<String, Object> delete(@RequestParam String id) {
        Map<String, Object> result = new HashMap<>();
        try {
            String sql = "DELETE FROM auth_user_ad WHERE id = ?";
            adsJdbcTemplate.update(sql, Integer.parseInt(id));
            
            result.put("code", 0);
            result.put("message", "删除成功");
        } catch (Exception e) {
            result.put("code", -1);
            result.put("message", "删除失败: " + e.getMessage());
            e.printStackTrace();
        }
        return result;
    }

    /**
     * 获取单条记录详情
     */
    @GetMapping("/detail")
    public Map<String, Object> getDetail(@RequestParam String id) {
        Map<String, Object> result = new HashMap<>();
        try {
            String sql = "SELECT u.id, u.user_code, u.ad_id, a.ad_name, u.create_time " +
                    "FROM auth_user_ad u " +
                    "LEFT JOIN advertisement a ON u.ad_id = a.id " +
                    "WHERE u.id = ?";
            List<Map<String, Object>> rows = adsJdbcTemplate.queryForList(sql, Integer.parseInt(id));
            
            if (rows.isEmpty()) {
                result.put("code", -1);
                result.put("message", "记录不存在");
                result.put("data", null);
            } else {
                result.put("code", 0);
                result.put("data", rows.get(0));
            }
        } catch (Exception e) {
            result.put("code", -1);
            result.put("message", "查询失败: " + e.getMessage());
            result.put("data", null);
            e.printStackTrace();
        }
        return result;
    }
}

