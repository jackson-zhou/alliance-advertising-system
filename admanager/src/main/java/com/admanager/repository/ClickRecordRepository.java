package com.admanager.repository;

import com.admanager.entity.ClickRecord;
import com.admanager.util.SearchUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 点击记录数据访问层
 * 处理按日分表的查询逻辑
 */
@Repository
public class ClickRecordRepository {
    
    @Autowired
    private JdbcTemplate jdbcTemplate;
    
    @Value("${clickrecord.countLimit:50000}")
    private int countLimit;
    
    /**
     * 查询点击记录列表
     */
    public List<ClickRecord> findClickRecords(Map<String, Object> params) {
        String queryDate = getQueryDate(params);
        String tableName = "ads.click_record_" + queryDate;
        
        // 构建查询条件
        StringBuilder sql = new StringBuilder("SELECT * FROM " + tableName + " WHERE 1=1");
        List<Object> queryParams = new ArrayList<>();
        
        if (params.get("adId") != null) {
            sql.append(" AND ad_id = ?");
            queryParams.add(params.get("adId"));
        }
        
        Object adNameObj = params.get("adName");
        if (adNameObj != null) {
            String adName = adNameObj.toString().trim();
            if (!adName.isEmpty()) {
                SearchUtils.appendMultiKeywordSubqueryCondition(adName, sql, queryParams, 
                    "ads.ad_promotion", "ad_name", "id");
            }
        }
        
        if (params.get("channelId") != null) {
            sql.append(" AND channel_id = ?");
            queryParams.add(params.get("channelId"));
        }
        
        if (params.get("mac") != null && !params.get("mac").toString().trim().isEmpty()) {
            sql.append(" AND mac = ?");
            queryParams.add(params.get("mac"));
        }
        
        if (params.get("ip") != null && !params.get("ip").toString().trim().isEmpty()) {
            sql.append(" AND ip = ?");
            queryParams.add(params.get("ip"));
        }
        
        if (params.get("id") != null && !params.get("id").toString().trim().isEmpty()) {
            sql.append(" AND id = ?");
            queryParams.add(params.get("id"));
        }
        
        // 添加排序
        sql.append(" ORDER BY CID DESC");
        
        // 添加分页
        int pageIndex = (Integer) params.getOrDefault("pageIndex", 1);
        int pageSize = (Integer) params.getOrDefault("pageSize", 10);
        int offset = (pageIndex - 1) * pageSize;
        sql.append(" LIMIT ? OFFSET ?");
        queryParams.add(pageSize);
        queryParams.add(offset);
        
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql.toString(), queryParams.toArray());
            List<ClickRecord> records = new ArrayList<>();
            
            for (Map<String, Object> row : rows) {
                ClickRecord record = mapToClickRecord(row);
                // 获取广告和渠道名称
                record.setAdName(getAdName(record.getAdId()));
                record.setChannelName(getChannelName(record.getChannelId()));
                records.add(record);
            }
            
            return records;
        } catch (Exception e) {
            // 如果表不存在，返回空列表
            return new ArrayList<>();
        }
    }
    
    /**
     * 查询点击记录总数
     */
    public long countClickRecords(Map<String, Object> params) {
        String queryDate = getQueryDate(params);
        String tableName = "ads.click_record_" + queryDate;
        
        // 为避免在大表上进行全表 COUNT，改为对最多 countLimit 行的子查询进行计数
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM (SELECT 1 FROM " + tableName + " WHERE 1=1");
        List<Object> queryParams = new ArrayList<>();
        
        if (params.get("adId") != null) {
            sql.append(" AND ad_id = ?");
            queryParams.add(params.get("adId"));
        }
        
        Object adNameObj = params.get("adName");
        if (adNameObj != null) {
            String adName = adNameObj.toString().trim();
            if (!adName.isEmpty()) {
                SearchUtils.appendMultiKeywordSubqueryCondition(adName, sql, queryParams, 
                    "ads.ad_promotion", "ad_name", "id");
            }
        }
        
        if (params.get("channelId") != null) {
            sql.append(" AND channel_id = ?");
            queryParams.add(params.get("channelId"));
        }
        
        if (params.get("mac") != null && !params.get("mac").toString().trim().isEmpty()) {
            sql.append(" AND mac = ?");
            queryParams.add(params.get("mac"));
        }
        
        if (params.get("ip") != null && !params.get("ip").toString().trim().isEmpty()) {
            sql.append(" AND ip = ?");
            queryParams.add(params.get("ip"));
        }
        
        if (params.get("id") != null && !params.get("id").toString().trim().isEmpty()) {
            sql.append(" AND id = ?");
            queryParams.add(params.get("id"));
        }
        // 限制扫描的最大行数
        sql.append(" LIMIT ").append(countLimit).append(") t");
        
        try {
            Long result = jdbcTemplate.queryForObject(sql.toString(), Long.class, queryParams.toArray());
            return result != null ? result : 0L;
        } catch (Exception e) {
            return 0L;
        }
    }
    
    /**
     * 根据ID查询单条记录
     */
    public ClickRecord findById(String id, String date) {
        String queryDate = date != null ? date.replaceAll("[^0-9]", "") : getCurrentDate();
        String tableName = "ads.click_record_" + queryDate;
        
        String sql = "SELECT * FROM " + tableName + " WHERE id = ?";
        
        try {
            Map<String, Object> row = jdbcTemplate.queryForMap(sql, id);
            ClickRecord record = mapToClickRecord(row);
            record.setAdName(getAdName(record.getAdId()));
            record.setChannelName(getChannelName(record.getChannelId()));
            return record;
        } catch (Exception e) {
            return null;
        }
    }
    
    
    /**
     * 将数据库行映射为ClickRecord对象
     */
    private ClickRecord mapToClickRecord(Map<String, Object> row) {
        ClickRecord record = new ClickRecord();
        
        record.setId(getStringValue(row.get("id")));
        record.setAdId(getLongValue(row.get("ad_id")));
        record.setChannelId(getLongValue(row.get("channel_id")));
        record.setMac(getStringValue(row.get("mac")));
        record.setIp(getStringValue(row.get("ip")));
        record.setStatus(getStringValue(row.get("click_status"))); // 使用正确的字段名
        record.setParam(getStringValue(row.get("param_json"))); // 使用正确的字段名
        record.setClickUrl(getStringValue(row.get("click_url")));
        
        // 添加缺失的字段
        record.setJsonData(getStringValue(row.get("json_data")));
        record.setClickResp(getStringValue(row.get("click_resp")));
        
        // 处理时间字段
        Object createTime = row.get("create_time");
        if (createTime != null) {
            if (createTime instanceof LocalDateTime) {
                record.setCreateTime((LocalDateTime) createTime);
            } else {
                record.setCreateTime(LocalDateTime.parse(createTime.toString()));
            }
        }
        
        Object updateTime = row.get("update_time");
        if (updateTime != null) {
            if (updateTime instanceof LocalDateTime) {
                record.setUpdateTime((LocalDateTime) updateTime);
            } else {
                record.setUpdateTime(LocalDateTime.parse(updateTime.toString()));
            }
        }
        
        return record;
    }
    
    /**
     * 获取广告名称
     */
    private String getAdName(Long adId) {
        if (adId == null) return "";
        
        try {
            String sql = "SELECT ad_name FROM ads.advertisement WHERE id = ?";
            return jdbcTemplate.queryForObject(sql, String.class, adId);
        } catch (Exception e) {
            return "";
        }
    }
    
    /**
     * 获取渠道名称
     */
    private String getChannelName(Long channelId) {
        if (channelId == null) return "";
        
        try {
            String sql = "SELECT channel_name FROM ads.channel WHERE id = ?";
            return jdbcTemplate.queryForObject(sql, String.class, channelId);
        } catch (Exception e) {
            return "";
        }
    }
    
    /**
     * 获取查询日期
     */
    private String getQueryDate(Map<String, Object> params) {
        Object date = params.get("date");
        if (date != null && !date.toString().trim().isEmpty()) {
            return date.toString().replaceAll("[^0-9]", "");
        }
        return getCurrentDate();
    }
    
    /**
     * 获取当前日期字符串
     */
    private String getCurrentDate() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
    }
    
    /**
     * 安全获取字符串值
     */
    private String getStringValue(Object value) {
        return value != null ? value.toString() : "";
    }
    
    /**
     * 安全获取Long值
     */
    private Long getLongValue(Object value) {
        if (value == null) return null;
        if (value instanceof Long) return (Long) value;
        if (value instanceof Number) return ((Number) value).longValue();
        try {
            return Long.parseLong(value.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }
    
    /**
     * 更新点击记录状态
     */
    public void updateClickStatus(String clickId, int clickStatus) {
        try {
            // 需要根据clickId找到对应的日期表
            String sql = "UPDATE ads.click_record SET click_status = ?, update_time = ? WHERE id = ?";
            jdbcTemplate.update(sql, clickStatus, LocalDateTime.now(), clickId);
        } catch (Exception e) {
            System.err.println("更新点击状态失败: " + clickId + ", 错误: " + e.getMessage());
        }
    }
}
