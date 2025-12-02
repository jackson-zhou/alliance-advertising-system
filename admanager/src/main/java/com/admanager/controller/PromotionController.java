package com.admanager.controller;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 广告投放管理Controller
 */
@RestController
@RequestMapping("/api/promotion")
public class PromotionController {

    private final JdbcTemplate adsJdbcTemplate;

    public PromotionController(@Qualifier("adsJdbcTemplate") JdbcTemplate adsJdbcTemplate) {
        this.adsJdbcTemplate = adsJdbcTemplate;
    }

    /**
     * 新增广告投放（同时插入advertisement和promote_record两张表）
     */
    @PostMapping("/add")
    @Transactional
    public Map<String, Object> add(
            @RequestParam String companyId,
            @RequestParam String adName,
            @RequestParam(required = false) String previewUrl,
            @RequestParam(required = false) String traceUrl,
            @RequestParam(required = false) String exposeUrl,
            @RequestParam(required = false) String rtaUrl,
            @RequestParam(required = false) String mockConvert,
            @RequestParam(required = false) String mockType,
            @RequestParam(required = false) String pkgName,
            @RequestParam(required = false) String settleType,
            @RequestParam String channelId,
            @RequestParam(required = false) String outPrice,
            @RequestParam(required = false) String deductRate,
            @RequestParam(required = false) String secretKey,
            @RequestParam(required = false) String clickMinuteLimit,
            @RequestParam(required = false) String clickHourLimit,
            @RequestParam(required = false) String clickDayLimit,
            @RequestParam(required = false) String income,
            @RequestParam(required = false) String convertLimit) {
        
        Map<String, Object> result = new HashMap<>();
        
        try {
            // 清理trace_url和expose_url中的空格、换行符
            String cleanedTraceUrl = traceUrl != null ? 
                traceUrl.replace(" ", "").replace("\n", "").replace("\r", "") : "";
            String cleanedExposeUrl = exposeUrl != null ? 
                exposeUrl.replace(" ", "").replace("\n", "").replace("\r", "") : "";
            
            // 1. 插入advertisement表
            String adSql = "INSERT INTO ads.advertisement(" +
                    "company_id, ad_name, trace_status, trace_type, preview_url, trace_url, expose_url, " +
                    "rta_url, mock_convert, mock_type, pkg_name, settle_type, creator, create_time" +
                    ") VALUES (?, ?, 1, 'async', TRIM(?), ?, ?, TRIM(?), TRIM(?), ?, TRIM(?), ?, 'admin', NOW())";
            
            adsJdbcTemplate.update(adSql,
                    companyId,
                    adName,
                    previewUrl != null ? previewUrl : "",
                    cleanedTraceUrl,
                    cleanedExposeUrl,
                    rtaUrl != null ? rtaUrl : "",
                    mockConvert != null ? mockConvert : "",
                    mockType != null ? mockType : "",
                    pkgName != null ? pkgName : "",
                    settleType != null ? settleType : ""
            );
            
            // 2. 获取刚插入的ad_id
            Long adId = adsJdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
            
            // 3. 处理deduct_rate（扣量率）的范围限制
            int finalDeductRate = 0;
            if (deductRate != null && !deductRate.trim().isEmpty()) {
                try {
                    int rate = Integer.parseInt(deductRate.trim());
                    if (rate < 0) finalDeductRate = 0;
                    else if (rate > 100) finalDeductRate = 100;
                    else finalDeductRate = rate;
                } catch (NumberFormatException e) {
                    finalDeductRate = 0;
                }
            }
            
            // 4. 插入promote_record表
            String promoteSql = "INSERT INTO ads.promote_record(" +
                    "ad_id, channel_id, ad_creator, channel_creator, in_price, out_price, deduct_rate, " +
                    "trace_type, secret_key, click_minute_limit, click_hour_limit, click_day_limit, " +
                    "creator, create_time, income, convert_limit" +
                    ") VALUES (?, ?, " +
                    "(SELECT creator FROM ads.company WHERE id = ?), " +
                    "(SELECT creator FROM ads.channel WHERE id = ?), " +
                    "1, ?, ?, 'async', TRIM(?), ?, ?, ?, 'admin', NOW(), ?, ?)";
            
            adsJdbcTemplate.update(promoteSql,
                    adId,
                    channelId,
                    companyId,
                    channelId,
                    outPrice != null ? outPrice : "0",
                    finalDeductRate,
                    secretKey != null ? secretKey : "",
                    clickMinuteLimit != null ? clickMinuteLimit : "0",
                    clickHourLimit != null ? clickHourLimit : "0",
                    clickDayLimit != null ? clickDayLimit : "0",
                    income != null ? income : "0",
                    convertLimit != null ? convertLimit : "0"
            );
            
            result.put("code", 0);
            result.put("message", "新增成功");
            result.put("adId", adId);
            
        } catch (Exception e) {
            e.printStackTrace();
            result.put("code", 1);
            result.put("message", "新增失败: " + e.getMessage());
        }
        
        return result;
    }

    /**
     * 编辑广告投放（同时更新advertisement和promote_record两张表）
     */
    @PostMapping("/edit")
    @Transactional
    public Map<String, Object> edit(
            @RequestParam String adId,
            @RequestParam String id, // promote_record的id
            @RequestParam String companyId,
            @RequestParam String adName,
            @RequestParam(required = false) String previewUrl,
            @RequestParam(required = false) String traceUrl,
            @RequestParam(required = false) String exposeUrl,
            @RequestParam(required = false) String rtaUrl,
            @RequestParam(required = false) String mockConvert,
            @RequestParam(required = false) String mockType,
            @RequestParam(required = false) String pkgName,
            @RequestParam(required = false) String settleType,
            @RequestParam String channelId,
            @RequestParam(required = false) String outPrice,
            @RequestParam(required = false) String deductRate,
            @RequestParam(required = false) String secretKey,
            @RequestParam(required = false) String clickMinuteLimit,
            @RequestParam(required = false) String clickHourLimit,
            @RequestParam(required = false) String clickDayLimit,
            @RequestParam(required = false) String income,
            @RequestParam(required = false) String convertLimit) {
        
        Map<String, Object> result = new HashMap<>();
        
        try {
            // 1. 更新advertisement表
            String adSql = "UPDATE ads.advertisement SET " +
                    "company_id = ?, ad_name = ?, preview_url = TRIM(?), trace_url = TRIM(?), " +
                    "expose_url = TRIM(?), rta_url = TRIM(?), mock_convert = TRIM(?), mock_type = ?, " +
                    "pkg_name = TRIM(?), settle_type = ?, editor = 'admin', edit_time = NOW() " +
                    "WHERE id = ?";
            
            adsJdbcTemplate.update(adSql,
                    companyId,
                    adName,
                    previewUrl != null ? previewUrl : "",
                    traceUrl != null ? traceUrl : "",
                    exposeUrl != null ? exposeUrl : "",
                    rtaUrl != null ? rtaUrl : "",
                    mockConvert != null ? mockConvert : "",
                    mockType != null ? mockType : "",
                    pkgName != null ? pkgName : "",
                    settleType != null ? settleType : "",
                    adId
            );
            
            // 2. 处理deduct_rate（扣量率）的范围限制
            int finalDeductRate = 0;
            if (deductRate != null && !deductRate.trim().isEmpty()) {
                try {
                    int rate = Integer.parseInt(deductRate.trim());
                    if (rate < 0) finalDeductRate = 0;
                    else if (rate > 100) finalDeductRate = 100;
                    else finalDeductRate = rate;
                } catch (NumberFormatException e) {
                    finalDeductRate = 0;
                }
            }
            
            // 3. 更新promote_record表
            String promoteSql = "UPDATE ads.promote_record SET " +
                    "channel_id = ?, " +
                    "ad_creator = (SELECT creator FROM ads.company WHERE id = ?), " +
                    "channel_creator = (SELECT creator FROM ads.channel WHERE id = ?), " +
                    "promote_status = 1, deduct_rate = ?, trace_url = NULL, expose_url = NULL, " +
                    "secret_key = TRIM(?), click_minute_limit = ?, click_hour_limit = ?, click_day_limit = ?, " +
                    "editor = 'admin', edit_time = NOW(), out_price = ?, income = ?, convert_limit = ? " +
                    "WHERE id = ?";
            
            adsJdbcTemplate.update(promoteSql,
                    channelId,
                    companyId,
                    channelId,
                    finalDeductRate,
                    secretKey != null ? secretKey : "",
                    clickMinuteLimit != null ? clickMinuteLimit : "0",
                    clickHourLimit != null ? clickHourLimit : "0",
                    clickDayLimit != null ? clickDayLimit : "0",
                    outPrice != null ? outPrice : "0",
                    income != null ? income : "0",
                    convertLimit != null ? convertLimit : "0",
                    id
            );
            
                result.put("code", 0);
                result.put("message", "编辑成功");
            
        } catch (Exception e) {
            e.printStackTrace();
            result.put("code", 1);
            result.put("message", "编辑失败: " + e.getMessage());
        }
        
        return result;
    }

    /**
     * 删除广告投放（软删除，同时更新advertisement和promote_record两张表）
     */
    @PostMapping("/delete")
    @Transactional
    public Map<String, Object> delete(
            @RequestParam String adId,
            @RequestParam String id) { // promote_record的id
        
        Map<String, Object> result = new HashMap<>();
        
        try {
            // 1. 更新advertisement表（软删除）
            String adSql = "UPDATE ads.advertisement SET " +
                    "trace_status = 0, editor = 'admin', edit_time = NOW(), status = 0 " +
                    "WHERE id = ?";
            
            adsJdbcTemplate.update(adSql, adId);
            
            // 2. 更新promote_record表（软删除）
            String promoteSql = "UPDATE ads.promote_record SET " +
                    "promote_status = 2, editor = 'admin', edit_time = NOW(), status = 0 " +
                    "WHERE id = ?";
            
            adsJdbcTemplate.update(promoteSql, id);
            
            result.put("code", 0);
            result.put("message", "删除成功");
            
        } catch (Exception e) {
            e.printStackTrace();
            result.put("code", 1);
            result.put("message", "删除失败: " + e.getMessage());
        }
        
        return result;
    }
}
