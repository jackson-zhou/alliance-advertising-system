package com.admanager.controller;

import com.admanager.entity.ClickRecord;
import com.admanager.repository.ClickRecordRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 点击记录控制器
 * 提供RESTful API接口
 */
@Controller
@RequestMapping("/click-record")
public class ClickRecordController {
    
    @Autowired
    private ClickRecordRepository clickRecordRepository;
    
    @Autowired
    @Qualifier("adsJdbcTemplate")
    private JdbcTemplate adsJdbcTemplate;
    
    
    /**
     * 获取点击记录列表API
     */
    @GetMapping("/api/list")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getClickRecordList(
            @RequestParam(required = false) Long adId,
            @RequestParam(required = false) String adName,
            @RequestParam(required = false) Long channelId,
            @RequestParam(required = false) String mac,
            @RequestParam(required = false) String date,
            @RequestParam(required = false) String ip,
            @RequestParam(required = false) String id,
            @RequestParam(defaultValue = "1") int pageIndex,
            @RequestParam(defaultValue = "10") int pageSize) {
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            // 构建查询参数
            Map<String, Object> params = new HashMap<>();
            params.put("adId", adId);
            params.put("adName", adName);
            params.put("channelId", channelId);
            params.put("mac", mac);
            params.put("date", date);
            params.put("ip", ip);
            params.put("id", id);
            params.put("pageIndex", pageIndex);
            params.put("pageSize", pageSize);
            
            // 查询数据
            List<ClickRecord> records = clickRecordRepository.findClickRecords(params);
            long total = clickRecordRepository.countClickRecords(params);
            
            // 构建响应
            response.put("success", true);
            response.put("data", records);
            response.put("total", total);
            response.put("pageIndex", pageIndex);
            response.put("pageSize", pageSize);
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "查询失败: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }
    
    /**
     * 查询点击记录总数
     */
    @GetMapping("/api/count")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> countClickRecords(
            @RequestParam(required = false) Long adId,
            @RequestParam(required = false) String adName,
            @RequestParam(required = false) Long channelId,
            @RequestParam(required = false) String mac,
            @RequestParam(required = false) String date,
            @RequestParam(required = false) String ip,
            @RequestParam(required = false) String id) {
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            // 构建查询参数
            Map<String, Object> params = new HashMap<>();
            params.put("adId", adId);
            params.put("adName", adName);
            params.put("channelId", channelId);
            params.put("mac", mac);
            params.put("date", date);
            params.put("ip", ip);
            params.put("id", id);
            
            // 只查询总数
            long total = clickRecordRepository.countClickRecords(params);
            
            response.put("success", true);
            response.put("total", total);
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "查询失败: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }
    
    /**
     * 根据ID获取单条记录
     */
    @GetMapping("/api/detail/{id}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getClickRecordDetail(
            @PathVariable String id,
            @RequestParam(required = false) String date) {
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            ClickRecord record = clickRecordRepository.findById(id, date);
            
            if (record != null) {
                response.put("success", true);
                response.put("data", record);
            } else {
                response.put("success", false);
                response.put("message", "记录不存在");
            }
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "查询失败: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }
    
    
    /**
     * 导出点击记录
     */
    @GetMapping("/api/export")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> exportClickRecords(
            @RequestParam(required = false) Long adId,
            @RequestParam(required = false) String adName,
            @RequestParam(required = false) Long channelId,
            @RequestParam(required = false) String mac,
            @RequestParam(required = false) String date,
            @RequestParam(required = false) String ip,
            @RequestParam(required = false) String id) {
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            // 构建查询参数（不分页）
            Map<String, Object> params = new HashMap<>();
            params.put("adId", adId);
            params.put("adName", adName);
            params.put("channelId", channelId);
            params.put("mac", mac);
            params.put("date", date);
            params.put("ip", ip);
            params.put("id", id);
            params.put("pageIndex", 1);
            params.put("pageSize", 10000); // 导出时设置较大的页面大小
            
            List<ClickRecord> records = clickRecordRepository.findClickRecords(params);
            
            response.put("success", true);
            response.put("data", records);
            response.put("total", records.size());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "导出失败: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }
    
    /**
     * 根据广告ID获取公司的转化字段配置
     */
    @GetMapping("/api/company-convert-config")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getCompanyConvertConfig(@RequestParam Long adId) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            // 1. 根据adId获取companyId
            String sql = "SELECT company_id FROM ads.advertisement WHERE id = ?";
            List<Map<String, Object>> adResults = adsJdbcTemplate.queryForList(sql, adId);
            
            if (adResults.isEmpty() || adResults.get(0).get("company_id") == null) {
                response.put("success", false);
                response.put("message", "未找到广告对应的公司");
                return ResponseEntity.ok(response);
            }
            
            Long companyId = ((Number) adResults.get(0).get("company_id")).longValue();
            
            // 2. 根据companyId获取公司的转化字段配置
            String companySql = "SELECT convert_key, activate_value, register_value, day1_value, " +
                    "pay_value, wake_value, day7_value, order_value, diy_value " +
                    "FROM ads.company WHERE id = ?";
            List<Map<String, Object>> companyResults = adsJdbcTemplate.queryForList(companySql, companyId);
            
            if (companyResults.isEmpty()) {
                response.put("success", false);
                response.put("message", "未找到公司配置");
                return ResponseEntity.ok(response);
            }
            
            Map<String, Object> companyData = companyResults.get(0);
            
            response.put("success", true);
            response.put("data", companyData);
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "查询失败: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }
}
