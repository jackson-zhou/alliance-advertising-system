package com.admanager.controller;

import com.admanager.util.SearchUtils;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 转化记录管理控制器
 * 参考广告投放的实现方式
 */
@Controller
@RequestMapping("/convert-record")
public class ConvertRecordController {

    private final JdbcTemplate adsJdbcTemplate;

    public ConvertRecordController(@Qualifier("adsJdbcTemplate") JdbcTemplate adsJdbcTemplate) {
        this.adsJdbcTemplate = adsJdbcTemplate;
    }

    // 旧的模板页面路由已迁移至前端 SPA，此处不再提供页面映射。

    /**
     * 获取转化记录列表数据 - API接口
     */
    @GetMapping("/api/list")
    @ResponseBody
    public Map<String, Object> listConvertRecords(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "rows", defaultValue = "20") int rows,
            @RequestParam(value = "sort", required = false) String sort,
            @RequestParam(value = "order", defaultValue = "desc") String order,
            @RequestParam(value = "clickId", required = false) String clickId,
            @RequestParam(value = "adId", required = false) Long adId,
            @RequestParam(value = "adName", required = false) String adName,
            @RequestParam(value = "channelId", required = false) Long channelId,
            @RequestParam(value = "companyId", required = false) Long companyId,
            @RequestParam(value = "mac", required = false) String mac,
            @RequestParam(value = "ip", required = false) String ip,
            @RequestParam(value = "convertStatus", required = false) Integer convertStatus,
            @RequestParam(value = "convertType", required = false) Integer convertType,
            @RequestParam(value = "beginTime", required = false) String beginTime,
            @RequestParam(value = "endTime", required = false) String endTime
    ) {

        int offset = (page - 1) * rows;
        String orderBy = (sort != null && !sort.trim().isEmpty()) ? sort : "c.create_time";
        if (!order.equalsIgnoreCase("asc")) order = "desc";

        try {
            // 构建基础查询
            StringBuilder where = new StringBuilder(" WHERE 1=1 ");
            List<Object> args = new ArrayList<>();

            // 添加筛选条件
            if (clickId != null && !clickId.isEmpty()) {
                where.append(" AND c.click_id LIKE ?");
                args.add("%" + clickId + "%");
            }
            if (adId != null) {
                where.append(" AND c.ad_id = ?");
                args.add(adId);
            }
            SearchUtils.appendMultiKeywordCondition(adName, where, args, "a.ad_name");
            if (channelId != null) {
                where.append(" AND c.channel_id = ?");
                args.add(channelId);
            }
            if (companyId != null) {
                where.append(" AND a.company_id = ?");
                args.add(companyId);
            }
            if (mac != null && !mac.isEmpty()) {
                where.append(" AND c.json_data ->> '$.mac' LIKE ?");
                args.add("%" + mac + "%");
            }
            if (ip != null && !ip.isEmpty()) {
                where.append(" AND c.json_data ->> '$.ip' LIKE ?");
                args.add("%" + ip + "%");
            }
            if (convertStatus != null) {
                where.append(" AND c.convert_status = ?");
                args.add(convertStatus);
            }
            if (convertType != null) {
                where.append(" AND (c.convert_type & ?) > 0");
                args.add(convertType);
            }
            if (beginTime != null && !beginTime.isEmpty()) {
                where.append(" AND c.create_time >= ?");
                args.add(beginTime);
            }
            if (endTime != null && !endTime.isEmpty()) {
                where.append(" AND c.create_time <= ?");
                args.add(endTime);
            }

            // 构建完整查询语句
            String baseFrom = " FROM convert_record c LEFT JOIN advertisement a ON c.ad_id = a.id";
            
            String baseSelect = "SELECT " +
                    "c.click_id id, c.ad_id, c.ad_id query_ad_id, c.channel_id, c.channel_id query_channel_id, " +
                    "a.company_id, a.ad_name, " +
                    "CONVERT(c.json_data ->> '$.mac', CHAR) mac, " +
                    "CONVERT(c.json_data ->> '$.ip', CHAR) ip, " +
                    "IFNULL(c.json_data -> '$.request', '') request, " +
                    "c.click_time, c.create_time create_datetime, c.callback, c.convert_status, " +
                    "IF(c.convert_type & 1, 1, 0) activate, " +
                    "IF(c.convert_type & 2, 1, 0) register, " +
                    "IF(c.convert_type & 4, 1, 0) day1, " +
                    "IF(c.convert_type & 8, 1, 0) pay, " +
                    "IF(c.convert_type & 16, 1, 0) wake, " +
                    "IF(c.convert_type & 32, 1, 0) day7, " +
                    "IF(c.convert_type & 64, 1, 0) `order`, " +
                    "IF(c.convert_type & 256, 1, 0) diy ";

            String countSql = "SELECT COUNT(*)" + baseFrom + where;
            Long total = adsJdbcTemplate.queryForObject(countSql, Long.class, args.toArray());

            // 确保排序字段带表别名，避免歧义
            String finalOrderBy = orderBy;
            if (!orderBy.contains(".")) {
                finalOrderBy = "c." + orderBy;
            }
            
            String selectSql = baseSelect + baseFrom + where + " ORDER BY " + finalOrderBy + " " + order + " LIMIT ? OFFSET ?";

            List<Object> dataArgs = new ArrayList<>(args);
            dataArgs.add(rows);
            dataArgs.add(offset);
            List<Map<String, Object>> rowsData = adsJdbcTemplate.queryForList(selectSql, dataArgs.toArray());

            Map<String, Object> result = new HashMap<>();
            result.put("code", 0);
            result.put("message", "success");
            result.put("data", rowsData);
            result.put("total", total == null ? 0 : total);
            result.put("page", page);
            result.put("rows", rows);
            return result;
        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("code", -1);
            result.put("message", "查询失败: " + e.getMessage());
            result.put("data", new ArrayList<>());
            result.put("total", 0);
            e.printStackTrace();
            return result;
        }
    }

    /**
     * 导出转化记录
     */
    @GetMapping("/api/export")
    public void exportConvertRecords(
            @RequestParam(value = "clickId", required = false) String clickId,
            @RequestParam(value = "adId", required = false) Long adId,
            @RequestParam(value = "adName", required = false) String adName,
            @RequestParam(value = "channelId", required = false) Long channelId,
            @RequestParam(value = "companyId", required = false) Long companyId,
            @RequestParam(value = "mac", required = false) String mac,
            @RequestParam(value = "ip", required = false) String ip,
            @RequestParam(value = "convertStatus", required = false) Integer convertStatus,
            @RequestParam(value = "convertType", required = false) Integer convertType,
            @RequestParam(value = "beginTime", required = false) String beginTime,
            @RequestParam(value = "endTime", required = false) String endTime,
            HttpServletResponse response) throws IOException {
        
        try {
            // 构建查询条件
            StringBuilder where = new StringBuilder(" WHERE 1=1 ");
            List<Object> args = new ArrayList<>();

            if (clickId != null && !clickId.isEmpty()) {
                where.append(" AND c.click_id LIKE ?");
                args.add("%" + clickId + "%");
            }
            if (adId != null) {
                where.append(" AND c.ad_id = ?");
                args.add(adId);
            }
            SearchUtils.appendMultiKeywordCondition(adName, where, args, "a.ad_name");
            if (channelId != null) {
                where.append(" AND c.channel_id = ?");
                args.add(channelId);
            }
            if (companyId != null) {
                where.append(" AND a.company_id = ?");
                args.add(companyId);
            }
            if (mac != null && !mac.isEmpty()) {
                where.append(" AND c.json_data ->> '$.mac' LIKE ?");
                args.add("%" + mac + "%");
            }
            if (ip != null && !ip.isEmpty()) {
                where.append(" AND c.json_data ->> '$.ip' LIKE ?");
                args.add("%" + ip + "%");
            }
            if (convertStatus != null) {
                where.append(" AND c.convert_status = ?");
                args.add(convertStatus);
            }
            if (convertType != null) {
                where.append(" AND (c.convert_type & ?) > 0");
                args.add(convertType);
            }
            if (beginTime != null && !beginTime.isEmpty()) {
                where.append(" AND c.create_time >= ?");
                args.add(beginTime);
            }
            if (endTime != null && !endTime.isEmpty()) {
                where.append(" AND c.create_time <= ?");
                args.add(endTime);
            }

            // 查询数据
            String sql = "SELECT " +
                    "c.click_id, c.ad_id, a.ad_name, c.channel_id, a.company_id, " +
                    "CONVERT(c.json_data ->> '$.mac', CHAR) mac, " +
                    "CONVERT(c.json_data ->> '$.ip', CHAR) ip, " +
                    "c.click_time, c.create_time, c.callback, c.convert_status, " +
                    "IF(c.convert_type & 1, '是', '否') activate, " +
                    "IF(c.convert_type & 2, '是', '否') register, " +
                    "IF(c.convert_type & 4, '是', '否') day1, " +
                    "IF(c.convert_type & 8, '是', '否') pay, " +
                    "IF(c.convert_type & 16, '是', '否') wake, " +
                    "IF(c.convert_type & 32, '是', '否') day7, " +
                    "IF(c.convert_type & 64, '是', '否') `order`, " +
                    "IF(c.convert_type & 256, '是', '否') diy " +
                    "FROM convert_record c LEFT JOIN advertisement a ON c.ad_id = a.id" + where +
                    " ORDER BY c.create_time DESC LIMIT 10000";

            List<Map<String, Object>> data = adsJdbcTemplate.queryForList(sql, args.toArray());

            // 设置响应头
            response.setContentType("application/vnd.ms-excel; charset=UTF-8");
            response.setCharacterEncoding("UTF-8");
            String fileName = "转化记录-" + System.currentTimeMillis() + ".csv";
            response.setHeader("Content-Disposition", "attachment; filename=" + java.net.URLEncoder.encode(fileName, "UTF-8"));

            // 写入CSV内容
            StringBuilder csv = new StringBuilder();
            csv.append("\uFEFF"); // UTF-8 BOM for Excel
            csv.append("点击ID,广告ID,广告名称,渠道ID,广告主ID,MAC,IP,点击时间,转化时间,回调,转化状态,激活,注册,次留,付费,唤醒,周留,下单,自定义\n");

            for (Map<String, Object> row : data) {
                csv.append(escapeCSV(row.get("click_id"))).append(",");
                csv.append(escapeCSV(row.get("ad_id"))).append(",");
                csv.append(escapeCSV(row.get("ad_name"))).append(",");
                csv.append(escapeCSV(row.get("channel_id"))).append(",");
                csv.append(escapeCSV(row.get("company_id"))).append(",");
                csv.append(escapeCSV(row.get("mac"))).append(",");
                csv.append(escapeCSV(row.get("ip"))).append(",");
                csv.append(escapeCSV(row.get("click_time"))).append(",");
                csv.append(escapeCSV(row.get("create_time"))).append(",");
                csv.append(escapeCSV(row.get("callback"))).append(",");
                csv.append(escapeCSV(row.get("convert_status"))).append(",");
                csv.append(escapeCSV(row.get("activate"))).append(",");
                csv.append(escapeCSV(row.get("register"))).append(",");
                csv.append(escapeCSV(row.get("day1"))).append(",");
                csv.append(escapeCSV(row.get("pay"))).append(",");
                csv.append(escapeCSV(row.get("wake"))).append(",");
                csv.append(escapeCSV(row.get("day7"))).append(",");
                csv.append(escapeCSV(row.get("order"))).append(",");
                csv.append(escapeCSV(row.get("diy"))).append("\n");
            }

            response.getWriter().write(csv.toString());
            response.getWriter().flush();

        } catch (Exception e) {
            e.printStackTrace();
            response.setContentType("text/plain; charset=UTF-8");
            response.getWriter().write("导出失败: " + e.getMessage());
        }
    }

    /**
     * CSV字段转义
     */
    private String escapeCSV(Object value) {
        if (value == null) return "";
        String str = value.toString();
        if (str.contains(",") || str.contains("\"") || str.contains("\n")) {
            str = "\"" + str.replace("\"", "\"\"") + "\"";
        }
        return str;
    }
}

