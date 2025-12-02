package com.admanager.repository;

import com.admanager.entity.ConvertRecord;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 转化记录数据访问层
 */
@Repository
public class ConvertRecordRepository {
    
    @Autowired
    private JdbcTemplate jdbcTemplate;
    
    /**
     * 根据clickId查询转化记录
     */
    public ConvertRecord findByClickId(String clickId) {
        try {
            String sql = "SELECT * FROM ads.convert_record WHERE click_id = ?";
            Map<String, Object> row = jdbcTemplate.queryForMap(sql, clickId);
            return mapToConvertRecord(row);
        } catch (Exception e) {
            return null;
        }
    }
    
    /**
     * 保存转化记录
     */
    public ConvertRecord save(ConvertRecord convertRecord) {
        try {
            // 先检查是否存在
            ConvertRecord existing = findByClickId(convertRecord.getClickId());
            
            if (existing != null) {
                // 更新现有记录
                String updateSql = "UPDATE ads.convert_record SET " +
                        "click_time = ?, channel_id = ?, ad_id = ?, " +
                        "channel_creator = ?, ad_creator = ?, callback = ?, " +
                        "convert_status = ?, retry_times = ?, edit_time = ?, " +
                        "editor = ?, status = ?, json_data = ?, convert_type = ? " +
                        "WHERE click_id = ?";
                
                jdbcTemplate.update(updateSql,
                        convertRecord.getClickTime(),
                        convertRecord.getChannelId(),
                        convertRecord.getAdId(),
                        convertRecord.getChannelCreator(),
                        convertRecord.getAdCreator(),
                        convertRecord.getCallback(),
                        convertRecord.getConvertStatus(),
                        convertRecord.getRetryTimes(),
                        convertRecord.getEditTime(),
                        convertRecord.getEditor(),
                        convertRecord.getStatus(),
                        convertRecord.getJsonData(),
                        convertRecord.getConvertType(),
                        convertRecord.getClickId());
                
                return convertRecord;
            } else {
                // 插入新记录
                String insertSql = "INSERT INTO ads.convert_record " +
                        "(click_id, click_time, create_time, channel_id, ad_id, " +
                        "channel_creator, ad_creator, callback, convert_status, " +
                        "retry_times, edit_time, editor, status, json_data, convert_type) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                
                jdbcTemplate.update(insertSql,
                        convertRecord.getClickId(),
                        convertRecord.getClickTime(),
                        convertRecord.getCreateTime(),
                        convertRecord.getChannelId(),
                        convertRecord.getAdId(),
                        convertRecord.getChannelCreator(),
                        convertRecord.getAdCreator(),
                        convertRecord.getCallback(),
                        convertRecord.getConvertStatus(),
                        convertRecord.getRetryTimes(),
                        convertRecord.getEditTime(),
                        convertRecord.getEditor(),
                        convertRecord.getStatus(),
                        convertRecord.getJsonData(),
                        convertRecord.getConvertType());
                
                return convertRecord;
            }
        } catch (Exception e) {
            throw new RuntimeException("保存转化记录失败: " + e.getMessage(), e);
        }
    }
    
    /**
     * 更新转化状态
     */
    public int updateConvertStatus(String clickId, Integer convertStatus) {
        try {
            String sql = "UPDATE ads.convert_record SET convert_status = ?, edit_time = ? WHERE click_id = ?";
            return jdbcTemplate.update(sql, convertStatus, LocalDateTime.now(), clickId);
        } catch (Exception e) {
            throw new RuntimeException("更新转化状态失败: " + e.getMessage(), e);
        }
    }
    
    /**
     * 增加重试次数
     */
    public int incrementRetryTimes(String clickId) {
        try {
            String sql = "UPDATE ads.convert_record SET retry_times = retry_times + 1, edit_time = ? WHERE click_id = ?";
            return jdbcTemplate.update(sql, LocalDateTime.now(), clickId);
        } catch (Exception e) {
            throw new RuntimeException("增加重试次数失败: " + e.getMessage(), e);
        }
    }
    
    /**
     * 查询转化记录列表
     */
    public List<ConvertRecord> findConvertRecords(Map<String, Object> params) {
        StringBuilder sql = new StringBuilder("SELECT c.*, a.ad_name, ch.channel_name, comp.company_name " +
                "FROM ads.convert_record c " +
                "LEFT JOIN ads.advertisement a ON c.ad_id = a.id " +
                "LEFT JOIN ads.channel ch ON c.channel_id = ch.id " +
                "LEFT JOIN ads.company comp ON a.company_id = comp.id " +
                "WHERE 1=1");
        
        List<Object> queryParams = new ArrayList<>();
        
        if (params.get("clickId") != null && !params.get("clickId").toString().trim().isEmpty()) {
            sql.append(" AND c.click_id = ?");
            queryParams.add(params.get("clickId"));
        }
        
        if (params.get("adId") != null) {
            sql.append(" AND c.ad_id = ?");
            queryParams.add(params.get("adId"));
        }
        
        if (params.get("channelId") != null) {
            sql.append(" AND c.channel_id = ?");
            queryParams.add(params.get("channelId"));
        }
        
        if (params.get("convertStatus") != null) {
            sql.append(" AND c.convert_status = ?");
            queryParams.add(params.get("convertStatus"));
        }
        
        if (params.get("convertType") != null) {
            sql.append(" AND c.convert_type = ?");
            queryParams.add(params.get("convertType"));
        }
        
        if (params.get("beginTime") != null && !params.get("beginTime").toString().trim().isEmpty()) {
            sql.append(" AND c.create_time >= ?");
            queryParams.add(params.get("beginTime"));
        }
        
        if (params.get("endTime") != null && !params.get("endTime").toString().trim().isEmpty()) {
            sql.append(" AND c.create_time <= ?");
            queryParams.add(params.get("endTime"));
        }
        
        // 添加排序
        sql.append(" ORDER BY c.create_time DESC");
        
        // 添加分页
        int pageIndex = (Integer) params.getOrDefault("pageIndex", 1);
        int pageSize = (Integer) params.getOrDefault("pageSize", 10);
        int offset = (pageIndex - 1) * pageSize;
        sql.append(" LIMIT ? OFFSET ?");
        queryParams.add(pageSize);
        queryParams.add(offset);
        
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql.toString(), queryParams.toArray());
            List<ConvertRecord> records = new ArrayList<>();
            
            for (Map<String, Object> row : rows) {
                ConvertRecord record = mapToConvertRecord(row);
                record.setAdName(getStringValue(row.get("ad_name")));
                record.setChannelName(getStringValue(row.get("channel_name")));
                record.setCompanyName(getStringValue(row.get("company_name")));
                records.add(record);
            }
            
            return records;
        } catch (Exception e) {
            throw new RuntimeException("查询转化记录失败: " + e.getMessage(), e);
        }
    }
    
    /**
     * 查询转化记录总数
     */
    public long countConvertRecords(Map<String, Object> params) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM ads.convert_record c " +
                "LEFT JOIN ads.advertisement a ON c.ad_id = a.id " +
                "LEFT JOIN ads.channel ch ON c.channel_id = ch.id " +
                "LEFT JOIN ads.company comp ON a.company_id = comp.id " +
                "WHERE 1=1");
        
        List<Object> queryParams = new ArrayList<>();
        
        if (params.get("clickId") != null && !params.get("clickId").toString().trim().isEmpty()) {
            sql.append(" AND c.click_id = ?");
            queryParams.add(params.get("clickId"));
        }
        
        if (params.get("adId") != null) {
            sql.append(" AND c.ad_id = ?");
            queryParams.add(params.get("adId"));
        }
        
        if (params.get("channelId") != null) {
            sql.append(" AND c.channel_id = ?");
            queryParams.add(params.get("channelId"));
        }
        
        if (params.get("convertStatus") != null) {
            sql.append(" AND c.convert_status = ?");
            queryParams.add(params.get("convertStatus"));
        }
        
        if (params.get("convertType") != null) {
            sql.append(" AND c.convert_type = ?");
            queryParams.add(params.get("convertType"));
        }
        
        if (params.get("beginTime") != null && !params.get("beginTime").toString().trim().isEmpty()) {
            sql.append(" AND c.create_time >= ?");
            queryParams.add(params.get("beginTime"));
        }
        
        if (params.get("endTime") != null && !params.get("endTime").toString().trim().isEmpty()) {
            sql.append(" AND c.create_time <= ?");
            queryParams.add(params.get("endTime"));
        }
        
        try {
            Long result = jdbcTemplate.queryForObject(sql.toString(), Long.class, queryParams.toArray());
            return result != null ? result : 0L;
        } catch (Exception e) {
            return 0L;
        }
    }
    
    /**
     * 将数据库行映射为ConvertRecord对象
     */
    private ConvertRecord mapToConvertRecord(Map<String, Object> row) {
        ConvertRecord record = new ConvertRecord();
        
        record.setClickId(getStringValue(row.get("click_id")));
        record.setClickTime(getLocalDateTimeValue(row.get("click_time")));
        record.setCreateTime(getLocalDateTimeValue(row.get("create_time")));
        record.setChannelId(getLongValue(row.get("channel_id")));
        record.setAdId(getLongValue(row.get("ad_id")));
        record.setChannelCreator(getStringValue(row.get("channel_creator")));
        record.setAdCreator(getStringValue(row.get("ad_creator")));
        record.setCallback(getStringValue(row.get("callback")));
        record.setConvertStatus(getIntegerValue(row.get("convert_status")));
        record.setRetryTimes(getIntegerValue(row.get("retry_times")));
        record.setEditTime(getLocalDateTimeValue(row.get("edit_time")));
        record.setEditor(getStringValue(row.get("editor")));
        record.setStatus(getBooleanValue(row.get("status")));
        record.setJsonData(getStringValue(row.get("json_data")));
        record.setConvertType(getIntegerValue(row.get("convert_type")));
        
        return record;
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
     * 安全获取Integer值
     */
    private Integer getIntegerValue(Object value) {
        if (value == null) return null;
        if (value instanceof Integer) return (Integer) value;
        if (value instanceof Number) return ((Number) value).intValue();
        try {
            return Integer.parseInt(value.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }
    
    /**
     * 安全获取Boolean值
     */
    private Boolean getBooleanValue(Object value) {
        if (value == null) return null;
        if (value instanceof Boolean) return (Boolean) value;
        if (value instanceof Number) return ((Number) value).intValue() != 0;
        return Boolean.parseBoolean(value.toString());
    }
    
    /**
     * 安全获取LocalDateTime值
     */
    private LocalDateTime getLocalDateTimeValue(Object value) {
        if (value == null) return null;
        if (value instanceof LocalDateTime) return (LocalDateTime) value;
        try {
            return LocalDateTime.parse(value.toString());
        } catch (Exception e) {
            return null;
        }
    }
    
    /**
     * 更新转化状态
     */
    public void updateConvertStatus(String clickId, int convertStatus) {
        try {
            String sql = "UPDATE ads.convert_record SET convert_status = ?, edit_time = ?, editor = ? WHERE click_id = ?";
            jdbcTemplate.update(sql, convertStatus, LocalDateTime.now(), "system", clickId);
        } catch (Exception e) {
            System.err.println("更新转化状态失败: " + clickId + ", 错误: " + e.getMessage());
        }
    }
}
