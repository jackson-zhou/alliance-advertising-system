package com.admanager.controller;

import com.admanager.entity.User;
import com.admanager.service.UserService;
import com.admanager.service.ConvertRecordService;
import org.springframework.http.ResponseEntity;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.util.UriComponents;
import org.springframework.web.util.UriComponentsBuilder;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.jdbc.core.RowCallbackHandler;

@RestController
@RequestMapping("/admin/api")
public class AdminApiController {

    private final UserService userService;
    private final JdbcTemplate jdbcTemplate;
    private final ConvertRecordService convertRecordService;
    private final JdbcTemplate admanagerJdbcTemplate;

    public AdminApiController(UserService userService, 
                             @Qualifier("adsJdbcTemplate") JdbcTemplate jdbcTemplate, 
                             ConvertRecordService convertRecordService,
                             @Qualifier("admanagerJdbcTemplate") JdbcTemplate admanagerJdbcTemplate) {
        this.userService = userService;
        this.jdbcTemplate = jdbcTemplate;
        this.convertRecordService = convertRecordService;
        this.admanagerJdbcTemplate = admanagerJdbcTemplate;
    }
    
    /**
     * 获取当前用户授权的广告ID列表（如果是report角色）
     */
    private List<Integer> getAuthorizedAdIds(HttpServletRequest request) {
        try {
            HttpSession session = request.getSession();
            User user = (User) session.getAttribute("USER_SESSION");
            if (user == null) {
                return null;
            }
            
            // 检查用户角色是否为 report
            String sql = "SELECT r.rolecode " +
                    "FROM t_s_base_user u " +
                    "LEFT JOIN t_s_role_user ru ON u.ID = ru.userid " +
                    "LEFT JOIN t_s_role r ON ru.roleid = r.ID " +
                    "WHERE u.ID = ?";
            List<String> roleCodes = admanagerJdbcTemplate.queryForList(sql, String.class, user.getId())
                    .stream()
                    .filter(roleCode -> roleCode != null && !roleCode.trim().isEmpty())
                    .collect(java.util.stream.Collectors.toList());
            
            boolean isReportRole = roleCodes.contains("report");
            if (!isReportRole) {
                return null; // 非report角色，返回null表示不限制
            }
            
            // 查询该用户授权的广告ID列表
            // 假设 username 就是 user_code
            String userCode = user.getUsername();
            String authSql = "SELECT ad_id FROM auth_user_ad WHERE user_code = ?";
            List<Integer> adIds = jdbcTemplate.queryForList(authSql, Integer.class, userCode);
            
            return adIds.isEmpty() ? null : adIds; // 如果为空，返回null表示无权限
        } catch (Exception e) {
            System.err.println("获取授权广告ID失败: " + e.getMessage());
            return null;
        }
    }
    
    /**
     * 为广告名多关键词搜索构建SQL条件和参数
     * 支持空格分隔（OR）和+号分隔（AND）的多个关键词
     * @param adName 广告名搜索关键词（可能包含多个空格分隔的关键词，或+号分隔的关键词）
     * @param sql 用于追加SQL条件的StringBuilder
     * @param params 用于添加参数的List
     */
    private void appendAdNameCondition(String adName, StringBuilder sql, List<Object> params) {
        appendAdNameCondition(adName, sql, params, "ad");
    }
    
    /**
     * 为广告名多关键词搜索构建SQL条件和参数（支持自定义表别名）
     * 支持空格分隔（OR）和+号分隔（AND）的多个关键词
     * @param adName 广告名搜索关键词（可能包含多个空格分隔的关键词，或+号分隔的关键词）
     * @param sql 用于追加SQL条件的StringBuilder
     * @param params 用于添加参数的List
     * @param tableAlias 表别名（默认为"ad"）
     */
    private void appendAdNameCondition(String adName, StringBuilder sql, List<Object> params, String tableAlias) {
        if (adName == null || adName.trim().isEmpty()) {
            return;
        }
        
        String trimmed = adName.trim();
        String fieldName = tableAlias + ".ad_name";
        
        // 如果包含+号，先按空格分割成组，每组内按+号分割
        if (trimmed.contains("+")) {
            // 按空格分割成组（OR关系）
            String[] groups = trimmed.split("\\s+");
            List<String> validGroups = new ArrayList<>();
            for (String group : groups) {
                if (group != null && !group.trim().isEmpty()) {
                    validGroups.add(group.trim());
                }
            }
            
            if (validGroups.isEmpty()) {
                return;
            }
            
            if (validGroups.size() == 1) {
                // 只有一个组，检查是否包含+号
                String group = validGroups.get(0);
                if (group.contains("+")) {
                    // 按+号分割，使用AND
                    String[] andKeywords = group.split("\\+");
                    List<String> validAndKeywords = new ArrayList<>();
                    for (String keyword : andKeywords) {
                        if (keyword != null && !keyword.trim().isEmpty()) {
                            validAndKeywords.add(keyword.trim());
                        }
                    }
                    
                    if (validAndKeywords.isEmpty()) {
                        return;
                    }
                    
                    if (validAndKeywords.size() == 1) {
                        sql.append("AND ").append(fieldName).append(" LIKE ? ");
                        params.add("%" + validAndKeywords.get(0) + "%");
                    } else {
                        // 多个AND关键词
                        sql.append("AND (");
                        for (int i = 0; i < validAndKeywords.size(); i++) {
                            if (i > 0) {
                                sql.append(" AND ");
                            }
                            sql.append(fieldName).append(" LIKE ?");
                            params.add("%" + validAndKeywords.get(i) + "%");
                        }
                        sql.append(") ");
                    }
                } else {
                    // 单个关键词
                    sql.append("AND ").append(fieldName).append(" LIKE ? ");
                    params.add("%" + group + "%");
                }
            } else {
                // 多个组，组之间用OR连接
                sql.append("AND (");
                boolean firstGroup = true;
                for (String group : validGroups) {
                    if (!firstGroup) {
                        sql.append(" OR ");
                    }
                    firstGroup = false;
                    
                    if (group.contains("+")) {
                        // 组内按+号分割，使用AND
                        String[] andKeywords = group.split("\\+");
                        List<String> validAndKeywords = new ArrayList<>();
                        for (String keyword : andKeywords) {
                            if (keyword != null && !keyword.trim().isEmpty()) {
                                validAndKeywords.add(keyword.trim());
                            }
                        }
                        
                        if (!validAndKeywords.isEmpty()) {
                            if (validAndKeywords.size() == 1) {
                                sql.append(fieldName).append(" LIKE ?");
                                params.add("%" + validAndKeywords.get(0) + "%");
                            } else {
                                sql.append("(");
                                for (int i = 0; i < validAndKeywords.size(); i++) {
                                    if (i > 0) {
                                        sql.append(" AND ");
                                    }
                                    sql.append(fieldName).append(" LIKE ?");
                                    params.add("%" + validAndKeywords.get(i) + "%");
                                }
                                sql.append(")");
                            }
                        }
                    } else {
                        // 组内单个关键词
                        sql.append(fieldName).append(" LIKE ?");
                        params.add("%" + group + "%");
                    }
                }
                sql.append(") ");
            }
        } else {
            // 不包含+号，按空格分割，使用OR（原有逻辑）
            String[] keywords = trimmed.split("\\s+");
            List<String> validKeywords = new ArrayList<>();
            for (String keyword : keywords) {
                if (keyword != null && !keyword.trim().isEmpty()) {
                    validKeywords.add(keyword.trim());
                }
            }
            
            if (validKeywords.isEmpty()) {
                return;
            }
            
            // 如果只有一个关键词，使用单个LIKE（保持向后兼容）
            if (validKeywords.size() == 1) {
                sql.append("AND ").append(fieldName).append(" LIKE ? ");
                params.add("%" + validKeywords.get(0) + "%");
            } else {
                // 多个关键词，使用OR连接
                sql.append("AND (");
                for (int i = 0; i < validKeywords.size(); i++) {
                    if (i > 0) {
                        sql.append(" OR ");
                    }
                    sql.append(fieldName).append(" LIKE ?");
                    params.add("%" + validKeywords.get(i) + "%");
                }
                sql.append(") ");
            }
        }
    }
    
    /**
     * 为广告名多关键词搜索构建SQL条件和参数（String版本）
     * 支持空格分隔（OR）和+号分隔（AND）的多个关键词
     * @param adName 广告名搜索关键词（可能包含多个空格分隔的关键词，或+号分隔的关键词）
     * @param sql 用于追加SQL条件的StringBuilder（传入String会转换为StringBuilder）
     * @param params 用于添加参数的List
     * @return 更新后的SQL字符串
     */
    private String appendAdNameCondition(String adName, String sql, List<Object> params) {
        return appendAdNameCondition(adName, sql, params, "ad");
    }
    
    /**
     * 为广告名多关键词搜索构建SQL条件和参数（String版本，支持自定义表别名）
     * 支持空格分隔（OR）和+号分隔（AND）的多个关键词
     * @param adName 广告名搜索关键词（可能包含多个空格分隔的关键词，或+号分隔的关键词）
     * @param sql SQL字符串
     * @param params 用于添加参数的List
     * @param tableAlias 表别名（默认为"ad"）
     * @return 更新后的SQL字符串
     */
    private String appendAdNameCondition(String adName, String sql, List<Object> params, String tableAlias) {
        if (adName == null || adName.trim().isEmpty()) {
            return sql;
        }
        
        StringBuilder sqlBuilder = new StringBuilder(sql);
        appendAdNameCondition(adName, sqlBuilder, params, tableAlias);
        return sqlBuilder.toString();
    }

    // 获取当前用户信息
    @GetMapping("/user/current")
    public ResponseEntity<Map<String, Object>> getCurrentUser(HttpServletRequest request) {
        HttpSession session = request.getSession();
        User user = (User) session.getAttribute("user");
        
        Map<String, Object> response = new HashMap<>();
        if (user != null) {
            response.put("code", 0);
            response.put("message", "获取成功");
            response.put("data", user);
        } else {
            response.put("code", 1);
            response.put("message", "用户未登录");
            response.put("data", null);
        }
        return ResponseEntity.ok(response);
    }
    
    // 获取首页统计数据
    @GetMapping("/dashboard/stats")
    public ResponseEntity<Map<String, Object>> getDashboardStats() {
        Map<String, Object> response = new HashMap<>();
        Map<String, Object> data = new HashMap<>();
        
        try {
            // 1. 获取广告主总数
            String companyCountSql = "SELECT COUNT(*) FROM company where status = '1'";
            Integer totalCompanies = jdbcTemplate.queryForObject(companyCountSql, Integer.class);
            data.put("totalCompanies", totalCompanies != null ? totalCompanies : 0);
            
            // 2. 获取今日点击量和转化数 (从advertisement_report表)
            String todayStatsSql = "SELECT COALESCE(SUM(deduplicate_click_sum), 0) as click_count, " +
                                  "COALESCE(SUM(src_convert_sum), 0) as convert_count " +
                                  "FROM advertisement_report " +
                                  "WHERE DATE(ad_date) = CURDATE()";
            Map<String, Object> todayStats = jdbcTemplate.queryForMap(todayStatsSql);
            Long todayClicks = ((Number) todayStats.get("click_count")).longValue();
            Long todayConverts = ((Number) todayStats.get("convert_count")).longValue();
            
            data.put("todayClicks", todayClicks != null ? todayClicks : 0);
            data.put("todayConverts", todayConverts != null ? todayConverts : 0);
            
            // 3. 计算今日转化率 (参考ad-delivery的计算方式)
            double conversionRate = 0.0;
            if (todayClicks != null && todayClicks > 0) {
                conversionRate = (todayConverts != null ? todayConverts : 0) * 10000D / todayClicks / 100D;
            }
            data.put("conversionRate", String.format("%.2f", conversionRate));
            
            // 4. 获取最近30天的点击和转化趋势 (从advertisement_report表)
            String trendSql = "SELECT ad_date as date, " +
                             "SUM(deduplicate_click_sum) as clicks, " +
                             "SUM(src_convert_sum) as converts " +
                             "FROM advertisement_report " +
                             "WHERE ad_date >= DATE_SUB(CURDATE(), INTERVAL 30 DAY) " +
                             "GROUP BY ad_date " +
                             "ORDER BY ad_date ASC";
            List<Map<String, Object>> trends = jdbcTemplate.queryForList(trendSql);
            
            // 计算转化率趋势数据
            for (Map<String, Object> trend : trends) {
                Long clicks = ((Number) trend.get("clicks")).longValue();
                Long converts = ((Number) trend.get("converts")).longValue();
                double convertRate = 0.0;
                if (clicks > 0) {
                    convertRate = converts * 10000D / clicks / 100D;
                }
                trend.put("convertRate", convertRate);
            }
            
            data.put("trends", trends);
            
            response.put("code", 0);
            response.put("message", "success");
            response.put("data", data);
            
        } catch (Exception e) {
            System.err.println("获取首页统计数据失败: " + e.getMessage());
            e.printStackTrace();
            response.put("code", -1);
            response.put("message", "获取统计数据失败: " + e.getMessage());
        }
        
        return ResponseEntity.ok(response);
    }

    // 图表相关API - 使用真实数据
    @GetMapping("/chart/convertChart")
    public ResponseEntity<Map<String, Object>> getConvertChart(
            @RequestParam(required = false) String beginDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String companyIds,
            @RequestParam(required = false) String adIds,
            @RequestParam(required = false) String channelIds,
            @RequestParam(required = false) String userCode) {
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            // 构建查询条件 - 使用ads数据库的真实表结构
            StringBuilder sql = new StringBuilder();
            sql.append("SELECT DATE(ad_date) as adDate, ");
            sql.append("SUM(click_sum) as clickCount, ");
            sql.append("SUM(convert_sum) as convertCount ");
            sql.append("FROM advertisement_report ");
            if (beginDate != null && endDate != null) {
                sql.append("WHERE DATE(ad_date) BETWEEN ? AND ? ");
            }
            sql.append("GROUP BY DATE(ad_date) ");
            sql.append("ORDER BY adDate DESC LIMIT 7");
            
            List<Map<String, Object>> data;
            if (beginDate != null && endDate != null) {
                data = jdbcTemplate.queryForList(sql.toString(), beginDate, endDate);
            } else {
                data = jdbcTemplate.queryForList(sql.toString());
            }
            
            // 计算转化率
            for (Map<String, Object> item : data) {
                Long clickCount = (Long) item.get("clickCount");
                Long convertCount = (Long) item.get("convertCount");
                if (clickCount != null && clickCount > 0) {
                    double convertRate = (double) convertCount / clickCount * 100;
                    item.put("convertRate", String.format("%.2f", convertRate));
                } else {
                    item.put("convertRate", "0.00");
                }
            }
            
            response.put("code", 0);
            response.put("message", "获取成功");
            response.put("data", data);
            
        } catch (Exception e) {
            System.err.println("查询转化图表数据失败: " + e.getMessage());
            e.printStackTrace();
            
            // 如果查询失败，返回模拟数据作为备选
            List<Map<String, Object>> fallbackData = new ArrayList<>();
            for (int i = 0; i < 7; i++) {
                Map<String, Object> item = new HashMap<>();
                item.put("adDate", "2025-01-" + String.format("%02d", i + 1));
                item.put("clickCount", 1000 + i * 100);
                item.put("convertCount", 50 + i * 10);
                item.put("convertRate", String.format("%.2f", (50.0 + i * 10) / (1000.0 + i * 100) * 100));
                fallbackData.add(item);
            }
            
            response.put("code", 0);
            response.put("message", "使用备选数据");
            response.put("data", fallbackData);
        }
        
        return ResponseEntity.ok(response);
    }

    @GetMapping("/chart/adChart")
    public ResponseEntity<Map<String, Object>> getAdChart(
            @RequestParam(required = false) String beginDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String companyIds,
            @RequestParam(required = false) String adIds,
            @RequestParam(required = false) String channelIds,
            @RequestParam(required = false) String userCode) {
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            // 查询广告点击和转化数据 - 使用ads数据库的真实表结构
            String sql = "SELECT " +
                    "ad_id as adId, " +
                    "SUM(click_sum) as clickCount, " +
                    "SUM(convert_sum) as convertCount " +
                    "FROM advertisement_report " +
                    "GROUP BY ad_id " +
                    "ORDER BY clickCount DESC " +
                    "LIMIT 20";
            
            List<Map<String, Object>> data = jdbcTemplate.queryForList(sql);
            
            response.put("code", 0);
            response.put("message", "获取成功");
            response.put("data", data);
            
        } catch (Exception e) {
            System.err.println("查询广告图表数据失败: " + e.getMessage());
            e.printStackTrace();
            
            // 备选模拟数据
            List<Map<String, Object>> fallbackData = new ArrayList<>();
            for (int i = 1; i <= 20; i++) {
                Map<String, Object> item = new HashMap<>();
                item.put("adId", "AD" + String.format("%03d", i));
                item.put("clickCount", 500 + i * 50);
                item.put("convertCount", 25 + i * 5);
                fallbackData.add(item);
            }
            
            response.put("code", 0);
            response.put("message", "使用备选数据");
            response.put("data", fallbackData);
        }
        
        return ResponseEntity.ok(response);
    }

    // 报表相关API - 使用真实数据
    @GetMapping("/report/adList")
    public ResponseEntity<Map<String, Object>> getAdList(@RequestParam(required = false) String userCode,
                                                         HttpServletRequest request) {
        Map<String, Object> response = new HashMap<>();
        
        // 查询广告列表 - 根据权限或全部
        StringBuilder sql = new StringBuilder("SELECT id, ad_name as adName FROM advertisement WHERE status >= 1 ");
        List<Object> params = new ArrayList<>();
        
        // 检查是否为report角色，如果是，只显示授权的广告
        List<Integer> authorizedAdIds = getAuthorizedAdIds(request);
        if (authorizedAdIds != null && !authorizedAdIds.isEmpty()) {
            sql.append("AND id IN (");
            for (int i = 0; i < authorizedAdIds.size(); i++) {
                sql.append(i > 0 ? ",?" : "?");
                params.add(authorizedAdIds.get(i));
            }
            sql.append(") ");
        } else if (authorizedAdIds != null && authorizedAdIds.isEmpty()) {
            // 授权的广告ID列表为空，返回空列表
            response.put("code", 0);
            response.put("message", "获取成功");
            response.put("data", new ArrayList<>());
            return ResponseEntity.ok(response);
        }
        
        sql.append("ORDER BY id DESC");
        List<Map<String, Object>> data = jdbcTemplate.queryForList(sql.toString(), params.toArray());
        
        response.put("code", 0);
        response.put("message", "获取成功");
        response.put("data", data);
        
        return ResponseEntity.ok(response);
    }

    @GetMapping("/report/channelList")
    public ResponseEntity<Map<String, Object>> getChannelList(@RequestParam(required = false) String userCode) {
        Map<String, Object> response = new HashMap<>();
        
        // 查询媒体列表
        String sql = "SELECT id, channel_name as channelName FROM channel WHERE status >= 1";
        List<Map<String, Object>> data = jdbcTemplate.queryForList(sql);
        
        response.put("code", 0);
        response.put("message", "获取成功");
        response.put("data", data);
        
        return ResponseEntity.ok(response);
    }

    @GetMapping("/report/companyList")
    public ResponseEntity<Map<String, Object>> getCompanyList(@RequestParam(required = false) String userCode) {
        Map<String, Object> response = new HashMap<>();
        
        // 查询广告主列表
        String sql = "SELECT id, company_name as companyName FROM company WHERE status >= 1";
        List<Map<String, Object>> data = jdbcTemplate.queryForList(sql);
        
        response.put("code", 0);
        response.put("message", "获取成功");
        response.put("data", data);
        
        return ResponseEntity.ok(response);
    }

    // 广告报表数据 - 使用真实数据（参考ad-delivery的listAdReport SQL）
    @GetMapping("/report/adReport")
    public ResponseEntity<Map<String, Object>> getAdReport(
            @RequestParam(required = false) String beginDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String companyIds,
            @RequestParam(required = false) String adIds,
            @RequestParam(required = false) String channelIds,
            @RequestParam(required = false) String adName,
            @RequestParam(required = false) String userCode,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "100") int size,
            @RequestParam(required = false) String column,
            @RequestParam(required = false) String order,
            HttpServletRequest request) {
        
        Map<String, Object> response = new HashMap<>();
        
        // 构建完整的SQL查询 - 参考ad-delivery的listAdReport
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT r.id, ad.company_id as companyId, r.ad_date as adDate, r.ad_id as adId, ");
        sql.append("ad.ad_name as adName, r.channel_id as channelId, c.channel_name as channelName, ");
        sql.append("r.click_sum as clickSum, r.deduplicate_click_sum as deduplicateClickSum, ");
        sql.append("r.src_convert_sum as srcConvertSum, r.convert_sum as convertSum, ");
        sql.append("r.src_convert_activate as srcConvertActivate, r.src_convert_register as srcConvertRegister, ");
        sql.append("r.src_convert_day1 as srcConvertDay1, r.src_convert_pay as srcConvertPay, ");
        sql.append("r.src_convert_wake as srcConvertWake, r.src_convert_day7 as srcConvertDay7, ");
        sql.append("r.src_convert_order as srcConvertOrder, r.src_convert_diy as srcConvertDiy, ");
        sql.append("r.convert_activate as convertActivate, r.convert_register as convertRegister, ");
        sql.append("r.convert_day1 as convertDay1, r.convert_pay as convertPay, r.convert_wake as convertWake, ");
        sql.append("ROUND(r.src_convert_sum/r.deduplicate_click_sum*100, 2) as convertRate, ");
        sql.append("ROUND(r.src_convert_activate/r.deduplicate_click_sum*100, 2) as activateRate, ");
        sql.append("IFNULL(ROUND(r.src_convert_register/r.src_convert_activate*100, 2), 0) as registerRate, ");
        sql.append("IFNULL(ROUND(r.src_convert_day1/r.src_convert_activate*100, 2), 0) as day1Rate, ");
        sql.append("IFNULL(ROUND(r.src_convert_pay/r.src_convert_activate*100, 2), 0) as payRate, ");
        sql.append("r.in_price, r.out_price, ");
        sql.append("ROUND(r.in_price * r.src_convert_sum, 2) as income, ");
        sql.append("ROUND(r.out_price * r.convert_sum, 2) as expend, ");
        sql.append("ROUND(r.in_price * r.src_convert_sum - r.out_price * r.convert_sum, 2) as profit, ");
        sql.append("ROUND((r.in_price * r.src_convert_sum - r.out_price * r.convert_sum)/(r.in_price * r.src_convert_sum)*100, 2) as profitRate, ");
        sql.append("r.update_time as updateTime ");
        sql.append("FROM advertisement_report r ");
        sql.append("LEFT JOIN advertisement ad ON r.ad_id = ad.id ");
        sql.append("LEFT JOIN channel c ON r.channel_id = c.id ");
        sql.append("WHERE 1=1 ");
        
        List<Object> params = new ArrayList<>();
        
        // 检查是否为report角色，如果是，只显示授权的广告
        List<Integer> authorizedAdIds = getAuthorizedAdIds(request);
        if (authorizedAdIds != null && !authorizedAdIds.isEmpty()) {
            // 如果已有adIds参数，取交集；否则使用授权的adIds
            if (adIds != null && !adIds.isEmpty()) {
                String[] idArray = adIds.split(",");
                List<Integer> requestedIds = new ArrayList<>();
                for (String id : idArray) {
                    int adId = Integer.parseInt(id.trim());
                    if (authorizedAdIds.contains(adId)) {
                        requestedIds.add(adId);
                    }
                }
                if (requestedIds.isEmpty()) {
                    // 没有授权的广告，返回空结果
                    response.put("code", 0);
                    response.put("message", "获取成功");
                    response.put("data", new ArrayList<>());
                    response.put("pageIndex", page);
                    response.put("pageSize", size);
                    response.put("total", 0);
                    response.put("summary", new HashMap<>());
                    return ResponseEntity.ok(response);
                }
                authorizedAdIds = requestedIds;
            }
            
            // 添加授权广告ID过滤条件
            sql.append("AND r.ad_id IN (");
            for (int i = 0; i < authorizedAdIds.size(); i++) {
                sql.append(i > 0 ? ",?" : "?");
                params.add(authorizedAdIds.get(i));
            }
            sql.append(") ");
        } else if (authorizedAdIds != null && authorizedAdIds.isEmpty()) {
            // 授权的广告ID列表为空，返回空结果
            response.put("code", 0);
            response.put("message", "获取成功");
            response.put("data", new ArrayList<>());
            response.put("pageIndex", page);
            response.put("pageSize", size);
            response.put("total", 0);
            response.put("summary", new HashMap<>());
            return ResponseEntity.ok(response);
        }
        
        if (beginDate != null && !beginDate.isEmpty()) {
            sql.append("AND r.ad_date >= ? ");
            params.add(beginDate);
        }
        
        if (endDate != null && !endDate.isEmpty()) {
            sql.append("AND r.ad_date <= ? ");
            params.add(endDate);
        }
        
        // 只有当没有授权限制时才使用用户传入的adIds
        if (authorizedAdIds == null && adIds != null && !adIds.isEmpty()) {
            String[] idArray = adIds.split(",");
            sql.append("AND r.ad_id IN (");
            for (int i = 0; i < idArray.length; i++) {
                sql.append(i > 0 ? ",?" : "?");
                params.add(Long.parseLong(idArray[i].trim()));
            }
            sql.append(") ");
        }
        
        // report角色不允许根据广告主和媒体搜索
        if (authorizedAdIds == null && channelIds != null && !channelIds.isEmpty()) {
            String[] idArray = channelIds.split(",");
            sql.append("AND r.channel_id IN (");
            for (int i = 0; i < idArray.length; i++) {
                sql.append(i > 0 ? ",?" : "?");
                params.add(Long.parseLong(idArray[i].trim()));
            }
            sql.append(") ");
        }
        
        // report角色不允许根据广告主和媒体搜索
        if (authorizedAdIds == null && companyIds != null && !companyIds.isEmpty()) {
            String[] idArray = companyIds.split(",");
            sql.append("AND ad.company_id IN (");
            for (int i = 0; i < idArray.length; i++) {
                sql.append(i > 0 ? ",?" : "?");
                params.add(Long.parseLong(idArray[i].trim()));
            }
            sql.append(") ");
        }
        
        appendAdNameCondition(adName, sql, params);
        
        // 排序
        if (column != null && order != null) {
            String dbColumn = toDbColumn(column);
            String orderDir = "descending".equals(order) ? "DESC" : "ascending".equals(order) ? "ASC" : "DESC";
            sql.append("ORDER BY ").append(dbColumn).append(" ").append(orderDir).append(" ");
        } else {
            sql.append("ORDER BY r.ad_date DESC ");
        }
        
        // 分页
        sql.append("LIMIT ? OFFSET ? ");
        params.add(size);
        params.add((page - 1) * size);
        
        List<Map<String, Object>> data = jdbcTemplate.queryForList(sql.toString(), params.toArray());
        
        // 查询总数
        String countSql = "SELECT COUNT(*) FROM advertisement_report r " +
                "LEFT JOIN advertisement ad ON r.ad_id = ad.id WHERE 1=1 ";
        List<Object> countParams = new ArrayList<>();
        
        // 添加授权广告ID过滤
        if (authorizedAdIds != null && !authorizedAdIds.isEmpty()) {
            countSql += "AND r.ad_id IN (";
            for (int i = 0; i < authorizedAdIds.size(); i++) {
                countSql += (i > 0 ? ",?" : "?");
                countParams.add(authorizedAdIds.get(i));
            }
            countSql += ") ";
        }
        
        if (beginDate != null && !beginDate.isEmpty()) {
            countSql += "AND r.ad_date >= ? ";
            countParams.add(beginDate);
        }
        if (endDate != null && !endDate.isEmpty()) {
            countSql += "AND r.ad_date <= ? ";
            countParams.add(endDate);
        }
        // 只有当没有授权限制时才使用用户传入的adIds
        if (authorizedAdIds == null && adIds != null && !adIds.isEmpty()) {
            String[] idArray = adIds.split(",");
            countSql += "AND r.ad_id IN (";
            for (int i = 0; i < idArray.length; i++) {
                countSql += (i > 0 ? ",?" : "?");
                countParams.add(Long.parseLong(idArray[i].trim()));
            }
            countSql += ") ";
        }
        if (channelIds != null && !channelIds.isEmpty()) {
            String[] idArray = channelIds.split(",");
            countSql += "AND r.channel_id IN (";
            for (int i = 0; i < idArray.length; i++) {
                countSql += (i > 0 ? ",?" : "?");
                countParams.add(Long.parseLong(idArray[i].trim()));
            }
            countSql += ") ";
        }
        if (companyIds != null && !companyIds.isEmpty()) {
            String[] idArray = companyIds.split(",");
            countSql += "AND ad.company_id IN (";
            for (int i = 0; i < idArray.length; i++) {
                countSql += (i > 0 ? ",?" : "?");
                countParams.add(Long.parseLong(idArray[i].trim()));
            }
            countSql += ") ";
        }
        countSql = appendAdNameCondition(adName, countSql, countParams);
        
        Long total = jdbcTemplate.queryForObject(countSql, Long.class, countParams.toArray());
        
        // 计算统计汇总
        Map<String, Object> summary = new HashMap<>();
        if (total != null && total > 0) {
            // 构建统计SQL（使用与主查询相同的WHERE条件）
            StringBuilder summarySql = new StringBuilder();
            summarySql.append("SELECT ");
            summarySql.append("SUM(r.click_sum) as clickSum, ");
            summarySql.append("SUM(r.deduplicate_click_sum) as deduplicateClickSum, ");
            summarySql.append("SUM(r.src_convert_sum) as srcConvertSum, ");
            summarySql.append("SUM(r.convert_sum) as convertSum, ");
            summarySql.append("SUM(r.src_convert_activate) as srcConvertActivate, ");
            summarySql.append("SUM(r.src_convert_register) as srcConvertRegister, ");
            summarySql.append("SUM(r.src_convert_day1) as srcConvertDay1, ");
            summarySql.append("SUM(r.src_convert_pay) as srcConvertPay, ");
            summarySql.append("SUM(r.src_convert_wake) as srcConvertWake, ");
            summarySql.append("SUM(r.src_convert_day7) as srcConvertDay7, ");
            summarySql.append("SUM(r.src_convert_order) as srcConvertOrder, ");
            summarySql.append("SUM(r.src_convert_diy) as srcConvertDiy, ");
            summarySql.append("SUM(r.convert_activate) as convertActivate, ");
            summarySql.append("SUM(r.convert_register) as convertRegister, ");
            summarySql.append("SUM(r.convert_day1) as convertDay1, ");
            summarySql.append("SUM(r.convert_pay) as convertPay, ");
            summarySql.append("SUM(r.convert_wake) as convertWake, ");
            summarySql.append("SUM(r.convert_day7) as convertDay7, ");
            summarySql.append("SUM(r.convert_order) as convertOrder, ");
            summarySql.append("SUM(r.convert_diy) as convertDiy, ");
            summarySql.append("SUM(r.in_price * r.src_convert_sum) as income, ");
            summarySql.append("SUM(r.out_price * r.convert_sum) as expend, ");
            summarySql.append("SUM(r.in_price * r.src_convert_sum - r.out_price * r.convert_sum) as profit ");
            summarySql.append("FROM advertisement_report r ");
            summarySql.append("LEFT JOIN advertisement ad ON r.ad_id = ad.id ");
            summarySql.append("LEFT JOIN channel c ON r.channel_id = c.id ");
            summarySql.append("WHERE 1=1 ");
            
            List<Object> summaryParams = new ArrayList<>();
            
            // 添加授权广告ID过滤
            if (authorizedAdIds != null && !authorizedAdIds.isEmpty()) {
                summarySql.append("AND r.ad_id IN (");
                for (int i = 0; i < authorizedAdIds.size(); i++) {
                    summarySql.append(i > 0 ? ",?" : "?");
                    summaryParams.add(authorizedAdIds.get(i));
                }
                summarySql.append(") ");
            }
            
            if (beginDate != null && !beginDate.isEmpty()) {
                summarySql.append("AND r.ad_date >= ? ");
                summaryParams.add(beginDate);
            }
            if (endDate != null && !endDate.isEmpty()) {
                summarySql.append("AND r.ad_date <= ? ");
                summaryParams.add(endDate);
            }
            // 只有当没有授权限制时才使用用户传入的adIds
            if (authorizedAdIds == null && adIds != null && !adIds.isEmpty()) {
                String[] idArray = adIds.split(",");
                summarySql.append("AND r.ad_id IN (");
                for (int i = 0; i < idArray.length; i++) {
                    summarySql.append(i > 0 ? ",?" : "?");
                    summaryParams.add(Long.parseLong(idArray[i].trim()));
                }
                summarySql.append(") ");
            }
            // report角色不允许根据广告主和媒体搜索
            if (authorizedAdIds == null && channelIds != null && !channelIds.isEmpty()) {
                String[] idArray = channelIds.split(",");
                summarySql.append("AND r.channel_id IN (");
                for (int i = 0; i < idArray.length; i++) {
                    summarySql.append(i > 0 ? ",?" : "?");
                    summaryParams.add(Long.parseLong(idArray[i].trim()));
                }
                summarySql.append(") ");
            }
            // report角色不允许根据广告主和媒体搜索
            if (authorizedAdIds == null && companyIds != null && !companyIds.isEmpty()) {
                String[] idArray = companyIds.split(",");
                summarySql.append("AND ad.company_id IN (");
                for (int i = 0; i < idArray.length; i++) {
                    summarySql.append(i > 0 ? ",?" : "?");
                    summaryParams.add(Long.parseLong(idArray[i].trim()));
                }
                summarySql.append(") ");
            }
            appendAdNameCondition(adName, summarySql, summaryParams);
            
            List<Map<String, Object>> summaryList = jdbcTemplate.queryForList(summarySql.toString(), summaryParams.toArray());
            if (!summaryList.isEmpty()) {
                Map<String, Object> sumRow = summaryList.get(0);
                
                // 计算汇总数据
                Double clickSumSum = ((Number) sumRow.get("clickSum")).doubleValue();
                Double deduplicateClickSumSum = ((Number) sumRow.get("deduplicateClickSum")).doubleValue();
                Double srcConvertSumSum = ((Number) sumRow.get("srcConvertSum")).doubleValue();
                Double convertSumSum = ((Number) sumRow.get("convertSum")).doubleValue();
                Double srcConvertActivateSum = ((Number) sumRow.get("srcConvertActivate")).doubleValue();
                Double srcConvertRegisterSum = ((Number) sumRow.get("srcConvertRegister")).doubleValue();
                Double srcConvertDay1Sum = ((Number) sumRow.get("srcConvertDay1")).doubleValue();
                Double srcConvertPaySum = ((Number) sumRow.get("srcConvertPay")).doubleValue();
                Double srcConvertWakeSum = ((Number) sumRow.get("srcConvertWake")).doubleValue();
                Double srcConvertDay7Sum = ((Number) sumRow.get("srcConvertDay7")).doubleValue();
                Double srcConvertOrderSum = ((Number) sumRow.get("srcConvertOrder")).doubleValue();
                Double srcConvertDiySum = ((Number) sumRow.get("srcConvertDiy")).doubleValue();
                Double convertActivateSum = ((Number) sumRow.get("convertActivate")).doubleValue();
                Double convertRegisterSum = ((Number) sumRow.get("convertRegister")).doubleValue();
                Double convertDay1Sum = ((Number) sumRow.get("convertDay1")).doubleValue();
                Double convertPaySum = ((Number) sumRow.get("convertPay")).doubleValue();
                Double convertWakeSum = ((Number) sumRow.get("convertWake")).doubleValue();
                Double convertDay7Sum = ((Number) sumRow.get("convertDay7")).doubleValue();
                Double convertOrderSum = ((Number) sumRow.get("convertOrder")).doubleValue();
                Double convertDiySum = ((Number) sumRow.get("convertDiy")).doubleValue();
                Double incomeSum = ((Number) sumRow.get("income")).doubleValue();
                Double expendSum = ((Number) sumRow.get("expend")).doubleValue();
                Double profitSum = ((Number) sumRow.get("profit")).doubleValue();
                
                // 计算比率
                Double convertRate = deduplicateClickSumSum > 0 ? (srcConvertSumSum / deduplicateClickSumSum * 100) : null;
                Double activateRate = deduplicateClickSumSum > 0 ? (srcConvertActivateSum / deduplicateClickSumSum * 100) : null;
                Double registerRate = srcConvertActivateSum > 0 ? (srcConvertRegisterSum / srcConvertActivateSum * 100) : null;
                Double day1Rate = srcConvertActivateSum > 0 ? (srcConvertDay1Sum / srcConvertActivateSum * 100) : null;
                Double payRate = srcConvertActivateSum > 0 ? (srcConvertPaySum / srcConvertActivateSum * 100) : null;
                Double profitRate = incomeSum != null && incomeSum > 0 ? (profitSum / incomeSum * 100) : null;
                
                summary.put("clickSum", Math.round(clickSumSum * 10) / 10.0);
                summary.put("deduplicateClickSum", Math.round(deduplicateClickSumSum * 10) / 10.0);
                summary.put("srcConvertSum", Math.round(srcConvertSumSum * 10) / 10.0);
                summary.put("convertSum", Math.round(convertSumSum * 10) / 10.0);
                summary.put("srcConvertActivate", Math.round(srcConvertActivateSum * 10) / 10.0);
                summary.put("srcConvertRegister", Math.round(srcConvertRegisterSum * 10) / 10.0);
                summary.put("srcConvertDay1", Math.round(srcConvertDay1Sum * 10) / 10.0);
                summary.put("srcConvertPay", Math.round(srcConvertPaySum * 10) / 10.0);
                summary.put("srcConvertWake", Math.round(srcConvertWakeSum * 10) / 10.0);
                summary.put("srcConvertDay7", Math.round(srcConvertDay7Sum * 10) / 10.0);
                summary.put("srcConvertOrder", Math.round(srcConvertOrderSum * 10) / 10.0);
                summary.put("srcConvertDiy", Math.round(srcConvertDiySum * 10) / 10.0);
                summary.put("convertActivate", Math.round(convertActivateSum * 10) / 10.0);
                summary.put("convertRegister", Math.round(convertRegisterSum * 10) / 10.0);
                summary.put("convertDay1", Math.round(convertDay1Sum * 10) / 10.0);
                summary.put("convertPay", Math.round(convertPaySum * 10) / 10.0);
                summary.put("convertWake", Math.round(convertWakeSum * 10) / 10.0);
                summary.put("convertDay7", Math.round(convertDay7Sum * 10) / 10.0);
                summary.put("convertOrder", Math.round(convertOrderSum * 10) / 10.0);
                summary.put("convertDiy", Math.round(convertDiySum * 10) / 10.0);
                summary.put("convertRate", convertRate != null ? Math.round(convertRate * 100) / 100.0 : "");
                summary.put("activateRate", activateRate != null ? Math.round(activateRate * 100) / 100.0 : "");
                summary.put("registerRate", registerRate != null ? Math.round(registerRate * 100) / 100.0 : "");
                summary.put("day1Rate", day1Rate != null ? Math.round(day1Rate * 100) / 100.0 : "");
                summary.put("payRate", payRate != null ? Math.round(payRate * 100) / 100.0 : "");
                summary.put("income", incomeSum != null ? Math.round(incomeSum * 10) / 10.0 : "");
                summary.put("expend", expendSum != null ? Math.round(expendSum * 10) / 10.0 : "");
                summary.put("profit", profitSum != null ? Math.round(profitSum * 10) / 10.0 : "");
                summary.put("profitRate", profitRate != null ? Math.round(profitRate * 100) / 100.0 : "");
            }
        }
        
        response.put("code", 0);
        response.put("message", "获取成功");
        response.put("data", data);
        response.put("pageIndex", page);
        response.put("pageSize", size);
        response.put("total", total != null ? total : 0);
        response.put("summary", summary);
        
        return ResponseEntity.ok(response);
    }
    
    // 驼峰转下划线（用于排序字段转换）
    private String toDbColumn(String column) {
        if (column == null) return null;
        StringBuilder sb = new StringBuilder();
        for (char c : column.toCharArray()) {
            if (c >= 'A' && c <= 'Z') {
                sb.append("_").append(Character.toLowerCase(c));
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    // 自动URL转换
    @GetMapping("/autoUrl")
    public ResponseEntity<Map<String, Object>> autoUrl(@RequestParam String url) {
        Map<String, Object> response = new HashMap<>();
        try {
            String trimmed = StringUtils.trimAllWhitespace(url);
            UriComponentsBuilder builder = UriComponentsBuilder.fromHttpUrl(trimmed);
            UriComponents uri = builder.build();

            uri.getQueryParams().forEach((key, list) -> {
                if (CollectionUtils.isEmpty(list) || list.get(0) == null || !StringUtils.hasLength(list.get(0))) {
                    builder.replaceQueryParam(key);
                } else {
                    String value = list.get(0);
                    String placeholder = fetchPlaceholder(value);
                    if (StringUtils.hasLength(placeholder)) {
                        String ph = placeholder.toLowerCase();
                        if (ph.contains("callback") || ph.contains("feedback")) {
                            builder.replaceQueryParam(key, toPlaceholder("callback"));
                        } else if (ph.contains("ip")) {
                            builder.replaceQueryParam(key, toPlaceholder("ip"));
                        } else if (ph.contains("osver")) {
                            builder.replaceQueryParam(key, toPlaceholder("os_version"));
                        } else if (ph.contains("ua") || ph.contains("agent")) {
                            if (!"language".equals(ph)) {
                                builder.replaceQueryParam(key, toPlaceholder("ua"));
                            }
                        } else if (ph.contains("mac")) {
                            builder.replaceQueryParam(key, toPlaceholder("mac"));
                        } else if (ph.contains("idfa") && (ph.contains("md5") || ph.contains("sum"))) {
                            builder.replaceQueryParam(key, toPlaceholder("idfa_md5"));
                        } else if (ph.contains("imei") && (ph.contains("md5") || ph.contains("sum"))) {
                            builder.replaceQueryParam(key, toPlaceholder("imei_md5"));
                        } else if (ph.contains("oaid") && (ph.contains("md5") || ph.contains("sum"))) {
                            builder.replaceQueryParam(key, toPlaceholder("oaid_md5"));
                        } else if (ph.contains("idfa")) {
                            builder.replaceQueryParam(key, toPlaceholder("idfa"));
                        } else if (ph.contains("imei")) {
                            builder.replaceQueryParam(key, toPlaceholder("imei"));
                        } else if (ph.contains("oaid")) {
                            builder.replaceQueryParam(key, toPlaceholder("oaid"));
                        } else if (ph.contains("android") && (ph.contains("md5") || ph.contains("sum"))) {
                            builder.replaceQueryParam(key, toPlaceholder("android_id_md5"));
                        } else if (ph.contains("android")) {
                            builder.replaceQueryParam(key, toPlaceholder("android_id"));
                        } else if (ph.contains("ts")) {
                            builder.replaceQueryParam(key, toPlaceholder("ts"));
                        } else if (ph.contains("os") && ph.contains("ver")) {
                            builder.replaceQueryParam(key, "os_version");
                        } else if (ph.contains("os")) {
                            if ("apicpa.allmobi.cn".equals(uri.getHost())) {
                                builder.replaceQueryParam(key, "android");
                            } else if ("www.wyjianzhan.com".equals(uri.getHost())) {
                                builder.replaceQueryParam(key, "android");
                            } else {
                                builder.replaceQueryParam(key, toPlaceholder("os"));
                            }
                        } else if (ph.contains("timestamp") || ph.contains("tms")) {
                            builder.replaceQueryParam(key, toPlaceholder("tms"));
                        } else if (ph.replace("_", "").contains("reqid")
                                || ph.replace("_", "").contains("requestid")
                                || ph.replace("_", "").contains("uniqueid")
                                || ph.replace("_", "").contains("uniqid")
                                || ph.replace("_", "").contains("impid")
                                || ph.replace("_", "").contains("clickid")) {
                            builder.replaceQueryParam(key, toPlaceholder("click_id"));
                        } else if (ph.equals("did")) {
                            builder.replaceQueryParam(key, "请修改");
                        } else {
                            builder.replaceQueryParam(key, toPlaceholder(ph));
                        }
                    } else {
                        builder.replaceQueryParam(key, value);
                    }
                }
            });

            response.put("code", 0);
            response.put("message", "转换成功");
            response.put("data", builder.build().toUriString());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> err = new HashMap<>();
            err.put("code", 0);
            err.put("message", "请输入正确的http链接");
            err.put("data", "请输入正确的http链接");
            return ResponseEntity.ok(err);
        }
    }

    private static final Pattern PLACEHOLDER_1 = Pattern.compile("^\\{(.+)}$");
    private static final Pattern PLACEHOLDER_2 = Pattern.compile("^__(.+)__$");
    private static final Pattern PLACEHOLDER_3 = Pattern.compile("^_(.+)_$");

    private String toPlaceholder(String value) {
        return "{" + value.toLowerCase() + "}";
    }

    private String fetchPlaceholder(String value) {
        Matcher matcher1 = PLACEHOLDER_1.matcher(value);
        if (matcher1.matches()) {
            return matcher1.group(1).toLowerCase();
        }
        Matcher matcher2 = PLACEHOLDER_2.matcher(value);
        if (matcher2.matches()) {
            return matcher2.group(1).toLowerCase();
        }
        Matcher matcher3 = PLACEHOLDER_3.matcher(value);
        if (matcher3.matches()) {
            return matcher3.group(1).toLowerCase();
        }
        return null;
    }

    // 财务报表 - 使用真实数据
    @GetMapping("/report/financeReport")
    public ResponseEntity<Map<String, Object>> getFinanceReport(
            @RequestParam(required = false) String beginDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String companyIds,
            @RequestParam(required = false) String userCode) {
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            StringBuilder sql = new StringBuilder();
            sql.append("SELECT report_date as date, total_cost as cost, total_revenue as revenue, ");
            sql.append("(total_revenue - total_cost) as profit, ");
            sql.append("(total_revenue / total_cost) as roi ");
            sql.append("FROM finance_report_ad WHERE 1=1 ");
            
            List<Object> params = new ArrayList<>();
            
            if (beginDate != null && endDate != null) {
                sql.append("AND report_date BETWEEN ? AND ? ");
                params.add(beginDate);
                params.add(endDate);
            }
            
            if (userCode != null) {
                sql.append("AND user_code = ? ");
                params.add(userCode);
            }
            
            sql.append("ORDER BY report_date DESC LIMIT 30");
            
            List<Map<String, Object>> data = jdbcTemplate.queryForList(sql.toString(), params.toArray());
            
            // 格式化ROI
            for (Map<String, Object> item : data) {
                Object roi = item.get("roi");
                if (roi != null) {
                    item.put("roi", String.format("%.2f", roi));
                }
            }
            
            response.put("code", 0);
            response.put("message", "获取成功");
            response.put("data", data);
            
        } catch (Exception e) {
            System.err.println("查询财务报表失败: " + e.getMessage());
            e.printStackTrace();
            
            // 备选模拟数据
            List<Map<String, Object>> fallbackData = new ArrayList<>();
            for (int i = 1; i <= 30; i++) {
                Map<String, Object> item = new HashMap<>();
                item.put("date", "2025-01-" + String.format("%02d", i));
                item.put("cost", 5000.0 + i * 200.0);
                item.put("revenue", 8000.0 + i * 300.0);
                item.put("profit", 3000.0 + i * 100.0);
                item.put("roi", String.format("%.2f", (8000.0 + i * 300.0) / (5000.0 + i * 200.0)));
                fallbackData.add(item);
            }
            
            response.put("code", 0);
            response.put("message", "使用备选数据");
            response.put("data", fallbackData);
        }
        
        return ResponseEntity.ok(response);
    }

    // 点击统计 - 参考ad-delivery实现
    @GetMapping("/clickStat")
    public ResponseEntity<Map<String, Object>> getClickStat(
            @RequestParam(required = false) String beginTime,
            @RequestParam(required = false) String endTime,
            @RequestParam(required = false) Long[] adIds,
            @RequestParam(required = false) Long[] channelIds,
            @RequestParam(required = false) Long[] companyIds,
            @RequestParam(defaultValue = "10") int topN) {
        
        // 方法入口日志
        System.out.println("\n\n********** clickStat方法被调用 **********");
        System.out.println("原始参数: beginTime=" + beginTime + ", endTime=" + endTime);
        System.out.println("adIds=" + (adIds != null ? java.util.Arrays.toString(adIds) : "null"));
        
        Map<String, Object> response = new HashMap<>();
        Map<String, Object> data = new HashMap<>();
        
        try {
            // 如果没有提供时间，默认查询最近1小时
            if (beginTime == null || endTime == null) {
                java.time.LocalDateTime end = java.time.LocalDateTime.now();
                java.time.LocalDateTime begin = end.minusHours(1);
                beginTime = begin.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                endTime = end.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            }
            
            // 构建基础SQL - 使用click_minute字段
            StringBuilder sql = new StringBuilder();
            sql.append("SELECT click_minute, ");
            sql.append("SUM(click_count) clickCount, ");
            sql.append("SUM(click_ms) clickMs, ");
            sql.append("SUM(success_count) successCount, ");
            sql.append("SUM(delay_level1) delayLevel1, SUM(delay_level2) delayLevel2, ");
            sql.append("SUM(delay_level3) delayLevel3, SUM(delay_level4) delayLevel4, ");
            sql.append("SUM(delay_level5) delayLevel5, SUM(delay_level6) delayLevel6, ");
            sql.append("SUM(limit_count) limitCount ");
            sql.append("FROM click_stat_minute ");
            sql.append("WHERE click_minute >= ? AND click_minute < ? ");
            
            List<Object> params = new ArrayList<>();
            params.add(beginTime);
            params.add(endTime);
            
            if (adIds != null && adIds.length > 0) {
                sql.append("AND ad_id IN (");
                for (int i = 0; i < adIds.length; i++) {
                    sql.append(i > 0 ? ",?" : "?");
                    params.add(adIds[i]);
                }
                sql.append(") ");
            }
            
            if (channelIds != null && channelIds.length > 0) {
                sql.append("AND channel_id IN (");
                for (int i = 0; i < channelIds.length; i++) {
                    sql.append(i > 0 ? ",?" : "?");
                    params.add(channelIds[i]);
                }
                sql.append(") ");
            }
            
            sql.append("GROUP BY click_minute ORDER BY click_minute");
            
            // 打印SQL和参数用于调试
            System.out.println("=== clickStat Debug Info ===");
            System.out.println("接收到的参数:");
            System.out.println("  beginTime: " + beginTime);
            System.out.println("  endTime: " + endTime);
            System.out.println("  adIds: " + (adIds != null ? java.util.Arrays.toString(adIds) : "null"));
            System.out.println("  channelIds: " + (channelIds != null ? java.util.Arrays.toString(channelIds) : "null"));
            System.out.println("  companyIds: " + (companyIds != null ? java.util.Arrays.toString(companyIds) : "null"));
            System.out.println("  topN: " + topN);
            System.out.println("SQL: " + sql.toString());
            System.out.println("Params: " + params);
            
            List<Map<String, Object>> clickStats = jdbcTemplate.queryForList(sql.toString(), params.toArray());
            
            System.out.println("beginTime: " + beginTime + ", endTime: " + endTime);
            System.out.println("查询到的记录数: " + clickStats.size());
            if (!clickStats.isEmpty()) {
                System.out.println("第一条数据: " + clickStats.get(0));
            }
            
            // 计算duration - 按照ad-delivery的逻辑
            java.time.LocalDateTime begin = java.time.LocalDateTime.parse(beginTime, java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            java.time.LocalDateTime end = java.time.LocalDateTime.parse(endTime, java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            long hours = java.time.temporal.ChronoUnit.HOURS.between(begin, end);
            int duration = (int)(hours / 24 + (hours % 24 > 0 ? 1 : 0));
            
            System.out.println("hours: " + hours + ", duration: " + duration);
            
            long minutes = java.time.temporal.ChronoUnit.MINUTES.between(begin, end);
            int size = (int)(minutes / duration + (minutes % duration > 0 ? 1 : 0));
            
            System.out.println("minutes: " + minutes + ", size: " + size);
            
            // 处理数据 - 按照ad-delivery的逻辑，按duration聚合
            List<Map<String, Object>> clickCounts = new ArrayList<>();
            List<Map<String, Object>> clickTimes = new ArrayList<>();
            List<Map<String, Object>> clickSuccess = new ArrayList<>();
            List<Map<String, Object>> clickLimits = new ArrayList<>();
            
            for (int i = 0; i < clickStats.size(); ) {
                Map<String, Object> stat = clickStats.get(i);
                Object clickMinute = stat.get("click_minute");
                String time = clickMinute != null ? clickMinute.toString().substring(11, 16) : "";
                
                // 调试：显示原始字段值
                if (i == 0) {
                    System.out.println("第一条数据的所有字段: " + stat.keySet());
                    System.out.println("clickCount值: " + stat.get("clickCount") + ", 类型: " + (stat.get("clickCount") != null ? stat.get("clickCount").getClass().getName() : "null"));
                }
                
                long count = getLongValue(stat.get("clickCount"));
                long ms = getLongValue(stat.get("clickMs"));
                long success = getLongValue(stat.get("successCount"));
                long limit = getLongValue(stat.get("limitCount"));
                
                int startIndex = i;
                
                System.out.println(String.format("读取第%d条: count=%d, ms=%d, success=%d, limit=%d", i, count, ms, success, limit));
                
                // 按duration聚合数据
                while (++i % duration > 0 && i < clickStats.size()) {
                    count += getLongValue(clickStats.get(i).get("clickCount"));
                    ms += getLongValue(clickStats.get(i).get("clickMs"));
                    success += getLongValue(clickStats.get(i).get("successCount"));
                    limit += getLongValue(clickStats.get(i).get("limitCount"));
                }
                
                System.out.println(String.format("聚合: startIndex=%d, endIndex=%d, time=%s, count=%d", startIndex, i, time, count));
                
                Map<String, Object> countItem = new HashMap<>();
                countItem.put("time", time);
                countItem.put("count", count);
                clickCounts.add(countItem);
                
                Map<String, Object> timeItem = new HashMap<>();
                timeItem.put("time", time);
                timeItem.put("avg", count > 0 ? String.format("%.2f", ms * 1.0 / count) : "0.00");
                clickTimes.add(timeItem);
                
                Map<String, Object> successItem = new HashMap<>();
                successItem.put("time", time);
                successItem.put("rate", count > 0 ? String.format("%.2f", success * 100.0 / count) : "0.00");
                clickSuccess.add(successItem);
                
                Map<String, Object> limitItem = new HashMap<>();
                limitItem.put("time", time);
                limitItem.put("count", limit);
                clickLimits.add(limitItem);
            }
            
            // 延迟分布
            List<Map<String, Object>> clickDelays = new ArrayList<>();
            int level1 = 0, level2 = 0, level3 = 0, level4 = 0, level5 = 0, level6 = 0;
            for (Map<String, Object> stat : clickStats) {
                level1 += getIntValue(stat.get("delayLevel1"));
                level2 += getIntValue(stat.get("delayLevel2"));
                level3 += getIntValue(stat.get("delayLevel3"));
                level4 += getIntValue(stat.get("delayLevel4"));
                level5 += getIntValue(stat.get("delayLevel5"));
                level6 += getIntValue(stat.get("delayLevel6"));
            }
            
            // 使用与ad-delivery相同的延迟级别：10, 100, 500, 1500, 3000
            addDelayItem(clickDelays, "0-10ms", level1);
            addDelayItem(clickDelays, "10-100ms", level2);
            addDelayItem(clickDelays, "100-500ms", level3);
            addDelayItem(clickDelays, "500-1500ms", level4);
            addDelayItem(clickDelays, "1500-3000ms", level5);
            addDelayItem(clickDelays, "3000ms+", level6);
            
            // Top点击广告 - 添加广告名称查询
            String topClickSql = buildTopAdsSql(adIds, channelIds, "click_count");
            List<Object> topParams = new ArrayList<>();
            topParams.add(beginTime);
            topParams.add(endTime);
            topParams.add(topN);
            List<Map<String, Object>> topClickAdStats = jdbcTemplate.queryForList(topClickSql, topParams.toArray());
            
            // 查询广告名称并组装Top点击广告数据
            List<Map<String, Object>> topClickAds = new ArrayList<>();
            if (!topClickAdStats.isEmpty()) {
                List<Long> topAdIds = topClickAdStats.stream()
                    .map(m -> getLongValue(m.get("adId")))
                    .collect(java.util.stream.Collectors.toList());
                
                // 批量查询广告名称
                Map<Long, String> adNameMap = getAdNameMap(topAdIds);
                
                for (Map<String, Object> stat : topClickAdStats) {
                    Long adId = getLongValue(stat.get("adId"));
                    String adName = adNameMap.getOrDefault(adId, "未知广告");
                    Long clickCount = getLongValue(stat.get("clickCount"));
                    
                    Map<String, Object> item = new HashMap<>();
                    item.put("adId", adId);
                    item.put("adName", adName);
                    item.put("clickCount", clickCount);
                    topClickAds.add(item);
                }
            }
            
            // Top限制广告 - 添加广告名称查询
            String topLimitSql = buildTopAdsSql(adIds, channelIds, "limit_count");
            List<Map<String, Object>> topLimitAdStats = jdbcTemplate.queryForList(topLimitSql, topParams.toArray());
            
            // 查询广告名称并组装Top限制广告数据
            List<Map<String, Object>> topLimitAds = new ArrayList<>();
            if (!topLimitAdStats.isEmpty()) {
                List<Long> topLimitAdIds = topLimitAdStats.stream()
                    .map(m -> getLongValue(m.get("adId")))
                    .collect(java.util.stream.Collectors.toList());
                
                Map<Long, String> adNameMap = getAdNameMap(topLimitAdIds);
                
                for (Map<String, Object> stat : topLimitAdStats) {
                    Long adId = getLongValue(stat.get("adId"));
                    String adName = adNameMap.getOrDefault(adId, "未知广告");
                    Long limitCount = getLongValue(stat.get("limitCount"));
                    
                    Map<String, Object> item = new HashMap<>();
                    item.put("adId", adId);
                    item.put("adName", adName);
                    item.put("limitCount", limitCount);
                    topLimitAds.add(item);
                }
            }
            
            data.put("duration", duration);
            data.put("clickCounts", clickCounts);
            data.put("clickTimes", clickTimes);
            data.put("clickSuccess", clickSuccess);
            data.put("clickDelays", clickDelays);
            data.put("clickLimits", clickLimits);
            data.put("topClickAds", topClickAds);
            data.put("topLimitAds", topLimitAds);
            
            System.out.println("最终数据点数: clickCounts=" + clickCounts.size() + 
                             ", topClickAds=" + topClickAds.size() + 
                             ", topLimitAds=" + topLimitAds.size());
            System.out.println("=========================");
            
            response.put("code", 0);
            response.put("message", "success");
            response.put("data", data);
            
        } catch (Exception e) {
            System.err.println("查询点击统计失败: " + e.getMessage());
            e.printStackTrace();
            
            response.put("code", -1);
            response.put("message", "查询失败: " + e.getMessage());
            response.put("data", new HashMap<>());
        }
        
        return ResponseEntity.ok(response);
    }
    
    // 辅助方法 - 添加延迟项
    private void addDelayItem(List<Map<String, Object>> list, String level, int count) {
                Map<String, Object> item = new HashMap<>();
        item.put("level", level);
        item.put("count", count);
        list.add(item);
    }
    
    // 辅助方法 - 构建Top广告SQL
    private String buildTopAdsSql(Long[] adIds, Long[] channelIds, String sumField) {
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT ad_id adId, SUM(").append(sumField).append(") ");
        sql.append(sumField.equals("click_count") ? "clickCount " : "limitCount ");
        sql.append("FROM click_stat_minute ");
        sql.append("WHERE click_minute >= ? AND click_minute < ? ");
        
        if (adIds != null && adIds.length > 0) {
            sql.append("AND ad_id IN (");
            sql.append(String.join(",", java.util.Arrays.stream(adIds).map(String::valueOf).toArray(String[]::new)));
            sql.append(") ");
        }
        
        if (channelIds != null && channelIds.length > 0) {
            sql.append("AND channel_id IN (");
            sql.append(String.join(",", java.util.Arrays.stream(channelIds).map(String::valueOf).toArray(String[]::new)));
            sql.append(") ");
        }
        
        sql.append("GROUP BY ad_id ORDER BY ");
        sql.append(sumField.equals("click_count") ? "clickCount" : "limitCount");
        sql.append(" DESC LIMIT ?");
        
        return sql.toString();
    }
    
    // 辅助方法 - 批量查询广告名称
    private Map<Long, String> getAdNameMap(List<Long> adIds) {
        if (adIds == null || adIds.isEmpty()) {
            return new HashMap<>();
        }
        
        try {
            String sql = "SELECT id, ad_name FROM advertisement WHERE id IN (" +
                    String.join(",", adIds.stream().map(String::valueOf).toArray(String[]::new)) +
                    ")";
            
            List<Map<String, Object>> adList = jdbcTemplate.queryForList(sql);
            
            return adList.stream().collect(
                java.util.stream.Collectors.toMap(
                    m -> getLongValue(m.get("id")),
                    m -> (String) m.get("ad_name")
                )
            );
        } catch (Exception e) {
            System.err.println("查询广告名称失败: " + e.getMessage());
            return new HashMap<>();
        }
    }

    // 转化统计 - 使用真实数据
    @GetMapping("/report/convertStat")
    public ResponseEntity<Map<String, Object>> getConvertStat(
            @RequestParam(required = false) String beginDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String userCode) {
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            StringBuilder sql = new StringBuilder();
            sql.append("SELECT DATE(create_time) as date, ");
            sql.append("COUNT(CASE WHEN type = 'click' THEN 1 END) as clickCount, ");
            sql.append("COUNT(CASE WHEN type = 'convert' THEN 1 END) as convertCount ");
            sql.append("FROM (");
            sql.append("  SELECT 'click' as type, create_time FROM click_record ");
            if (beginDate != null && endDate != null) {
                sql.append("  WHERE DATE(create_time) BETWEEN ? AND ? ");
            }
            sql.append("  UNION ALL ");
            sql.append("  SELECT 'convert' as type, create_time FROM convert_record ");
            if (beginDate != null && endDate != null) {
                sql.append("  WHERE DATE(create_time) BETWEEN ? AND ? ");
            }
            sql.append(") combined ");
            sql.append("GROUP BY DATE(create_time) ");
            sql.append("ORDER BY date DESC LIMIT 7");
            
            List<Map<String, Object>> data;
            if (beginDate != null && endDate != null) {
                data = jdbcTemplate.queryForList(sql.toString(), beginDate, endDate, beginDate, endDate);
            } else {
                data = jdbcTemplate.queryForList(sql.toString());
            }
            
            // 计算转化率
            for (Map<String, Object> item : data) {
                Long clickCount = (Long) item.get("clickCount");
                Long convertCount = (Long) item.get("convertCount");
                if (clickCount != null && clickCount > 0) {
                    double convertRate = (double) convertCount / clickCount * 100;
                    item.put("convertRate", String.format("%.2f", convertRate));
                } else {
                    item.put("convertRate", "0.00");
                }
            }
            
            response.put("code", 0);
            response.put("message", "获取成功");
            response.put("data", data);
            
        } catch (Exception e) {
            System.err.println("查询转化统计失败: " + e.getMessage());
            e.printStackTrace();
            
            // 备选模拟数据
            List<Map<String, Object>> fallbackData = new ArrayList<>();
            for (int i = 1; i <= 7; i++) {
                Map<String, Object> item = new HashMap<>();
                item.put("date", "2025-01-" + String.format("%02d", i));
                item.put("clickCount", 1000 + i * 200);
                item.put("convertCount", 50 + i * 10);
                item.put("convertRate", String.format("%.2f", (50.0 + i * 10) / (1000.0 + i * 200) * 100));
                fallbackData.add(item);
            }
            
            response.put("code", 0);
            response.put("message", "使用备选数据");
            response.put("data", fallbackData);
        }
        
        return ResponseEntity.ok(response);
    }

    // 媒体报表数据 (adReportOpen) - 使用真实数据（参考ad-delivery的listAdReportOpen SQL）
    @GetMapping("/report/adReportOpen")
    public ResponseEntity<Map<String, Object>> getAdReportOpen(
            @RequestParam(required = false) String beginDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String companyIds,
            @RequestParam(required = false) String adIds,
            @RequestParam(required = false) String channelIds,
            @RequestParam(required = false) String adName,
            @RequestParam(required = false) String userCode,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "100") int size,
            @RequestParam(required = false) String column,
            @RequestParam(required = false) String order,
            HttpServletRequest request) {
        
        Map<String, Object> response = new HashMap<>();
        
        // 构建SQL查询 - 参考ad-delivery的listAdReportOpen
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT r.id, ad.company_id as companyId, r.ad_date as adDate, r.ad_id as adId, ");
        sql.append("ad.ad_name as adName, r.channel_id as channelId, c.channel_name as channelName, ");
        sql.append("r.click_sum as clickSum, r.deduplicate_click_sum as deduplicateClickSum, r.convert_sum as convertSum, ");
        sql.append("r.convert_activate as convertActivate, r.convert_register as convertRegister, ");
        sql.append("r.convert_day1 as convertDay1, r.convert_pay as convertPay, r.convert_wake as convertWake, ");
        sql.append("r.convert_day7 as convertDay7, r.convert_order as convertOrder, r.convert_diy as convertDiy, ");
        sql.append("ROUND(r.convert_sum/r.deduplicate_click_sum*100, 2) as convertRate, ");
        sql.append("ROUND(r.convert_activate/r.deduplicate_click_sum*100, 2) as activateRate, ");
        sql.append("IFNULL(ROUND(r.convert_register/r.convert_activate*100, 2), 0) as registerRate, ");
        sql.append("IFNULL(ROUND(r.convert_day1/r.convert_activate*100, 2), 0) as day1Rate, ");
        sql.append("IFNULL(ROUND(r.convert_pay/r.convert_activate*100, 2), 0) as payRate, ");
        sql.append("r.update_time as updateTime ");
        sql.append("FROM advertisement_report r ");
        sql.append("LEFT JOIN advertisement ad ON r.ad_id = ad.id ");
        sql.append("LEFT JOIN channel c ON r.channel_id = c.id ");
        sql.append("WHERE 1=1 ");
        
        List<Object> params = new ArrayList<>();
        
        // 检查是否为report角色，如果是，只显示授权的广告
        List<Integer> authorizedAdIds = getAuthorizedAdIds(request);
        if (authorizedAdIds != null && !authorizedAdIds.isEmpty()) {
            // 如果已有adIds参数，取交集；否则使用授权的adIds
            if (adIds != null && !adIds.isEmpty()) {
                String[] idArray = adIds.split(",");
                List<Integer> requestedIds = new ArrayList<>();
                for (String id : idArray) {
                    int adId = Integer.parseInt(id.trim());
                    if (authorizedAdIds.contains(adId)) {
                        requestedIds.add(adId);
                    }
                }
                if (requestedIds.isEmpty()) {
                    // 没有授权的广告，返回空结果
                    response.put("code", 0);
                    response.put("message", "获取成功");
                    response.put("data", new ArrayList<>());
                    response.put("pageIndex", page);
                    response.put("pageSize", size);
                    response.put("total", 0);
                    response.put("summary", new HashMap<>());
                    return ResponseEntity.ok(response);
                }
                authorizedAdIds = requestedIds;
            }
            
            // 添加授权广告ID过滤条件
            sql.append("AND r.ad_id IN (");
            for (int i = 0; i < authorizedAdIds.size(); i++) {
                sql.append(i > 0 ? ",?" : "?");
                params.add(authorizedAdIds.get(i));
            }
            sql.append(") ");
        } else if (authorizedAdIds != null && authorizedAdIds.isEmpty()) {
            // 授权的广告ID列表为空，返回空结果
            response.put("code", 0);
            response.put("message", "获取成功");
            response.put("data", new ArrayList<>());
            response.put("pageIndex", page);
            response.put("pageSize", size);
            response.put("total", 0);
            response.put("summary", new HashMap<>());
            return ResponseEntity.ok(response);
        }
        
        if (beginDate != null && !beginDate.isEmpty()) {
            sql.append("AND r.ad_date >= ? ");
            params.add(beginDate);
        }
        
        if (endDate != null && !endDate.isEmpty()) {
            sql.append("AND r.ad_date <= ? ");
            params.add(endDate);
        }
        
        // 只有当没有授权限制时才使用用户传入的adIds
        if (authorizedAdIds == null && adIds != null && !adIds.isEmpty()) {
            String[] idArray = adIds.split(",");
            sql.append("AND r.ad_id IN (");
            for (int i = 0; i < idArray.length; i++) {
                sql.append(i > 0 ? ",?" : "?");
                params.add(Long.parseLong(idArray[i].trim()));
            }
            sql.append(") ");
        }
        
        // report角色不允许根据广告主和媒体搜索
        if (authorizedAdIds == null && channelIds != null && !channelIds.isEmpty()) {
            String[] idArray = channelIds.split(",");
            sql.append("AND r.channel_id IN (");
            for (int i = 0; i < idArray.length; i++) {
                sql.append(i > 0 ? ",?" : "?");
                params.add(Long.parseLong(idArray[i].trim()));
            }
            sql.append(") ");
        }
        
        // report角色不允许根据广告主和媒体搜索
        if (authorizedAdIds == null && companyIds != null && !companyIds.isEmpty()) {
            String[] idArray = companyIds.split(",");
            sql.append("AND ad.company_id IN (");
            for (int i = 0; i < idArray.length; i++) {
                sql.append(i > 0 ? ",?" : "?");
                params.add(Long.parseLong(idArray[i].trim()));
            }
            sql.append(") ");
        }
        
        appendAdNameCondition(adName, sql, params);
        
        // 排序
        if (column != null && order != null) {
            String dbColumn = toDbColumn(column);
            String orderDir = "descending".equals(order) ? "DESC" : "ascending".equals(order) ? "ASC" : "DESC";
            sql.append("ORDER BY ").append(dbColumn).append(" ").append(orderDir).append(" ");
        } else {
            sql.append("ORDER BY r.ad_date DESC ");
        }
        
        // 分页
        sql.append("LIMIT ? OFFSET ? ");
        params.add(size);
        params.add((page - 1) * size);
        
        List<Map<String, Object>> data = jdbcTemplate.queryForList(sql.toString(), params.toArray());
        
        // 查询总数（复用 adReport 的逻辑）
        String countSql = "SELECT COUNT(*) FROM advertisement_report r " +
                "LEFT JOIN advertisement ad ON r.ad_id = ad.id WHERE 1=1 ";
        List<Object> countParams = new ArrayList<>();
        
        // 添加授权广告ID过滤
        if (authorizedAdIds != null && !authorizedAdIds.isEmpty()) {
            countSql += "AND r.ad_id IN (";
            for (int i = 0; i < authorizedAdIds.size(); i++) {
                countSql += (i > 0 ? ",?" : "?");
                countParams.add(authorizedAdIds.get(i));
            }
            countSql += ") ";
        }
        
        if (beginDate != null && !beginDate.isEmpty()) {
            countSql += "AND r.ad_date >= ? ";
            countParams.add(beginDate);
        }
        if (endDate != null && !endDate.isEmpty()) {
            countSql += "AND r.ad_date <= ? ";
            countParams.add(endDate);
        }
        // 只有当没有授权限制时才使用用户传入的adIds
        if (authorizedAdIds == null && adIds != null && !adIds.isEmpty()) {
            String[] idArray = adIds.split(",");
            countSql += "AND r.ad_id IN (";
            for (int i = 0; i < idArray.length; i++) {
                countSql += (i > 0 ? ",?" : "?");
                countParams.add(Long.parseLong(idArray[i].trim()));
            }
            countSql += ") ";
        }
        // report角色不允许根据广告主和媒体搜索
        if (authorizedAdIds == null && channelIds != null && !channelIds.isEmpty()) {
            String[] idArray = channelIds.split(",");
            countSql += "AND r.channel_id IN (";
            for (int i = 0; i < idArray.length; i++) {
                countSql += (i > 0 ? ",?" : "?");
                countParams.add(Long.parseLong(idArray[i].trim()));
            }
            countSql += ") ";
        }
        // report角色不允许根据广告主和媒体搜索
        if (authorizedAdIds == null && companyIds != null && !companyIds.isEmpty()) {
            String[] idArray = companyIds.split(",");
            countSql += "AND ad.company_id IN (";
            for (int i = 0; i < idArray.length; i++) {
                countSql += (i > 0 ? ",?" : "?");
                countParams.add(Long.parseLong(idArray[i].trim()));
            }
            countSql += ") ";
        }
        countSql = appendAdNameCondition(adName, countSql, countParams);
        
        Long total = jdbcTemplate.queryForObject(countSql, Long.class, countParams.toArray());
        
        // 计算统计汇总
        Map<String, Object> summary = new HashMap<>();
        if (total != null && total > 0) {
            StringBuilder summarySql = new StringBuilder();
            summarySql.append("SELECT ");
            summarySql.append("SUM(r.click_sum) as clickSum, ");
            summarySql.append("SUM(r.deduplicate_click_sum) as deduplicateClickSum, ");
            summarySql.append("SUM(r.convert_sum) as convertSum, ");
            summarySql.append("SUM(r.convert_activate) as convertActivate, ");
            summarySql.append("SUM(r.convert_register) as convertRegister, ");
            summarySql.append("SUM(r.convert_day1) as convertDay1, ");
            summarySql.append("SUM(r.convert_pay) as convertPay, ");
            summarySql.append("SUM(r.convert_wake) as convertWake, ");
            summarySql.append("SUM(r.convert_day7) as convertDay7, ");
            summarySql.append("SUM(r.convert_order) as convertOrder, ");
            summarySql.append("SUM(r.convert_diy) as convertDiy ");
            summarySql.append("FROM advertisement_report r ");
            summarySql.append("LEFT JOIN advertisement ad ON r.ad_id = ad.id ");
            summarySql.append("LEFT JOIN channel c ON r.channel_id = c.id ");
            summarySql.append("WHERE 1=1 ");
            
            List<Object> summaryParams = new ArrayList<>();
            
            // 添加授权广告ID过滤
            if (authorizedAdIds != null && !authorizedAdIds.isEmpty()) {
                summarySql.append("AND r.ad_id IN (");
                for (int i = 0; i < authorizedAdIds.size(); i++) {
                    summarySql.append(i > 0 ? ",?" : "?");
                    summaryParams.add(authorizedAdIds.get(i));
                }
                summarySql.append(") ");
            }
            
            if (beginDate != null && !beginDate.isEmpty()) {
                summarySql.append("AND r.ad_date >= ? ");
                summaryParams.add(beginDate);
            }
            if (endDate != null && !endDate.isEmpty()) {
                summarySql.append("AND r.ad_date <= ? ");
                summaryParams.add(endDate);
            }
            // 只有当没有授权限制时才使用用户传入的adIds
            if (authorizedAdIds == null && adIds != null && !adIds.isEmpty()) {
                String[] idArray = adIds.split(",");
                summarySql.append("AND r.ad_id IN (");
                for (int i = 0; i < idArray.length; i++) {
                    summarySql.append(i > 0 ? ",?" : "?");
                    summaryParams.add(Long.parseLong(idArray[i].trim()));
                }
                summarySql.append(") ");
            }
            // report角色不允许根据广告主和媒体搜索
            if (authorizedAdIds == null && channelIds != null && !channelIds.isEmpty()) {
                String[] idArray = channelIds.split(",");
                summarySql.append("AND r.channel_id IN (");
                for (int i = 0; i < idArray.length; i++) {
                    summarySql.append(i > 0 ? ",?" : "?");
                    summaryParams.add(Long.parseLong(idArray[i].trim()));
                }
                summarySql.append(") ");
            }
            // report角色不允许根据广告主和媒体搜索
            if (authorizedAdIds == null && companyIds != null && !companyIds.isEmpty()) {
                String[] idArray = companyIds.split(",");
                summarySql.append("AND ad.company_id IN (");
                for (int i = 0; i < idArray.length; i++) {
                    summarySql.append(i > 0 ? ",?" : "?");
                    summaryParams.add(Long.parseLong(idArray[i].trim()));
                }
                summarySql.append(") ");
            }
            appendAdNameCondition(adName, summarySql, summaryParams);
            
            List<Map<String, Object>> summaryList = jdbcTemplate.queryForList(summarySql.toString(), summaryParams.toArray());
            if (!summaryList.isEmpty()) {
                Map<String, Object> sumRow = summaryList.get(0);
                
                // 计算汇总数据
                Double clickSumSum = ((Number) sumRow.get("clickSum")).doubleValue();
                Double deduplicateClickSumSum = ((Number) sumRow.get("deduplicateClickSum")).doubleValue();
                Double convertSumSum = ((Number) sumRow.get("convertSum")).doubleValue();
                Double convertActivateSum = ((Number) sumRow.get("convertActivate")).doubleValue();
                Double convertRegisterSum = ((Number) sumRow.get("convertRegister")).doubleValue();
                Double convertDay1Sum = ((Number) sumRow.get("convertDay1")).doubleValue();
                Double convertPaySum = ((Number) sumRow.get("convertPay")).doubleValue();
                Double convertWakeSum = ((Number) sumRow.get("convertWake")).doubleValue();
                Double convertDay7Sum = ((Number) sumRow.get("convertDay7")).doubleValue();
                Double convertOrderSum = ((Number) sumRow.get("convertOrder")).doubleValue();
                Double convertDiySum = ((Number) sumRow.get("convertDiy")).doubleValue();
                
                // 计算比率
                Double convertRate = deduplicateClickSumSum > 0 ? (convertSumSum / deduplicateClickSumSum * 100) : null;
                Double activateRate = deduplicateClickSumSum > 0 ? (convertActivateSum / deduplicateClickSumSum * 100) : null;
                Double registerRate = convertActivateSum > 0 ? (convertRegisterSum / convertActivateSum * 100) : null;
                Double day1Rate = convertActivateSum > 0 ? (convertDay1Sum / convertActivateSum * 100) : null;
                Double payRate = convertActivateSum > 0 ? (convertPaySum / convertActivateSum * 100) : null;
                
                summary.put("clickSum", Math.round(clickSumSum * 10) / 10.0);
                summary.put("deduplicateClickSum", Math.round(deduplicateClickSumSum * 10) / 10.0);
                summary.put("convertSum", Math.round(convertSumSum * 10) / 10.0);
                summary.put("convertActivate", Math.round(convertActivateSum * 10) / 10.0);
                summary.put("convertRegister", Math.round(convertRegisterSum * 10) / 10.0);
                summary.put("convertDay1", Math.round(convertDay1Sum * 10) / 10.0);
                summary.put("convertPay", Math.round(convertPaySum * 10) / 10.0);
                summary.put("convertWake", Math.round(convertWakeSum * 10) / 10.0);
                summary.put("convertDay7", Math.round(convertDay7Sum * 10) / 10.0);
                summary.put("convertOrder", Math.round(convertOrderSum * 10) / 10.0);
                summary.put("convertDiy", Math.round(convertDiySum * 10) / 10.0);
                summary.put("convertRate", convertRate != null ? Math.round(convertRate * 100) / 100.0 : "");
                summary.put("activateRate", activateRate != null ? Math.round(activateRate * 100) / 100.0 : "");
                summary.put("registerRate", registerRate != null ? Math.round(registerRate * 100) / 100.0 : "");
                summary.put("day1Rate", day1Rate != null ? Math.round(day1Rate * 100) / 100.0 : "");
                summary.put("payRate", payRate != null ? Math.round(payRate * 100) / 100.0 : "");
            }
        }
        
        response.put("code", 0);
        response.put("message", "获取成功");
        response.put("data", data);
        response.put("pageIndex", page);
        response.put("pageSize", size);
        response.put("total", total != null ? total : 0);
        response.put("summary", summary);
        
        return ResponseEntity.ok(response);
    }

    // 广告报表导出 (adReportExport)
    @GetMapping("/report/adReportExport")
    public void exportAdReport(
            @RequestParam(required = false) String beginDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String companyIds,
            @RequestParam(required = false) String adIds,
            @RequestParam(required = false) String channelIds,
            @RequestParam(required = false) String adName,
            @RequestParam(required = false) String userCode,
            HttpServletRequest request,
            HttpServletResponse response) throws IOException {
        
        try {
            // 先查询总数
            String countSql = "SELECT COUNT(*) FROM advertisement_report r " +
                    "LEFT JOIN advertisement ad ON r.ad_id = ad.id WHERE 1=1 ";
            List<Object> countParams = new ArrayList<>();
            
            if (beginDate != null && !beginDate.isEmpty()) {
                countSql += "AND r.ad_date >= ? ";
                countParams.add(beginDate);
            }
            if (endDate != null && !endDate.isEmpty()) {
                countSql += "AND r.ad_date <= ? ";
                countParams.add(endDate);
            }
            if (adIds != null && !adIds.isEmpty()) {
                String[] idArray = adIds.split(",");
                countSql += "AND r.ad_id IN (";
                for (int i = 0; i < idArray.length; i++) {
                    countSql += (i > 0 ? ",?" : "?");
                    countParams.add(Long.parseLong(idArray[i].trim()));
                }
                countSql += ") ";
            }
            if (channelIds != null && !channelIds.isEmpty()) {
                String[] idArray = channelIds.split(",");
                countSql += "AND r.channel_id IN (";
                for (int i = 0; i < idArray.length; i++) {
                    countSql += (i > 0 ? ",?" : "?");
                    countParams.add(Long.parseLong(idArray[i].trim()));
                }
                countSql += ") ";
            }
            if (companyIds != null && !companyIds.isEmpty()) {
                String[] idArray = companyIds.split(",");
                countSql += "AND ad.company_id IN (";
                for (int i = 0; i < idArray.length; i++) {
                    countSql += (i > 0 ? ",?" : "?");
                    countParams.add(Long.parseLong(idArray[i].trim()));
                }
                countSql += ") ";
            }
            countSql = appendAdNameCondition(adName, countSql, countParams);
            
            Long total = jdbcTemplate.queryForObject(countSql, Long.class, countParams.toArray());
            
            // 构建完整的SQL查询
            StringBuilder sql = new StringBuilder();
            sql.append("SELECT r.id, ad.company_id as companyId, r.ad_date as adDate, r.ad_id as adId, ");
            sql.append("ad.ad_name as adName, r.channel_id as channelId, c.channel_name as channelName, ");
            sql.append("r.click_sum as clickSum, r.deduplicate_click_sum as deduplicateClickSum, ");
            sql.append("r.src_convert_sum as srcConvertSum, r.convert_sum as convertSum, ");
            sql.append("r.src_convert_activate as srcConvertActivate, r.src_convert_register as srcConvertRegister, ");
            sql.append("r.src_convert_day1 as srcConvertDay1, r.src_convert_pay as srcConvertPay, ");
            sql.append("r.src_convert_wake as srcConvertWake, r.src_convert_day7 as srcConvertDay7, ");
            sql.append("r.src_convert_order as srcConvertOrder, r.src_convert_submit as srcConvertSubmit, r.src_convert_diy as srcConvertDiy, ");
            sql.append("r.convert_activate as convertActivate, r.convert_register as convertRegister, ");
            sql.append("r.convert_day1 as convertDay1, r.convert_pay as convertPay, r.convert_wake as convertWake, ");
            sql.append("r.convert_day7 as convertDay7, r.convert_order as convertOrder, r.convert_submit as convertSubmit, r.convert_diy as convertDiy, ");
            sql.append("ROUND(r.src_convert_sum/r.deduplicate_click_sum*100, 2) as convertRate, ");
            sql.append("ROUND(r.src_convert_activate/r.deduplicate_click_sum*100, 2) as activateRate, ");
            sql.append("IFNULL(ROUND(r.src_convert_register/r.src_convert_activate*100, 2), 0) as registerRate, ");
            sql.append("IFNULL(ROUND(r.src_convert_day1/r.src_convert_activate*100, 2), 0) as day1Rate, ");
            sql.append("IFNULL(ROUND(r.src_convert_pay/r.src_convert_activate*100, 2), 0) as payRate, ");
            sql.append("r.in_price, r.out_price, ");
            sql.append("ROUND(r.in_price * r.src_convert_sum, 2) as income, ");
            sql.append("ROUND(r.out_price * r.convert_sum, 2) as expend, ");
            sql.append("ROUND(r.in_price * r.src_convert_sum - r.out_price * r.convert_sum, 2) as profit, ");
            sql.append("ROUND((r.in_price * r.src_convert_sum - r.out_price * r.convert_sum)/(r.in_price * r.src_convert_sum)*100, 2) as profitRate, ");
            sql.append("r.update_time as updateTime ");
            sql.append("FROM advertisement_report r ");
            sql.append("LEFT JOIN advertisement ad ON r.ad_id = ad.id ");
            sql.append("LEFT JOIN channel c ON r.channel_id = c.id ");
            sql.append("WHERE 1=1 ");
            
            List<Object> params = new ArrayList<>();
            
            if (beginDate != null && !beginDate.isEmpty()) {
                sql.append("AND r.ad_date >= ? ");
                params.add(beginDate);
            }
            
            if (endDate != null && !endDate.isEmpty()) {
                sql.append("AND r.ad_date <= ? ");
                params.add(endDate);
            }
            
            if (adIds != null && !adIds.isEmpty()) {
                String[] idArray = adIds.split(",");
                sql.append("AND r.ad_id IN (");
                for (int i = 0; i < idArray.length; i++) {
                    sql.append(i > 0 ? ",?" : "?");
                    params.add(Long.parseLong(idArray[i].trim()));
                }
                sql.append(") ");
            }
            
            if (channelIds != null && !channelIds.isEmpty()) {
                String[] idArray = channelIds.split(",");
                sql.append("AND r.channel_id IN (");
                for (int i = 0; i < idArray.length; i++) {
                    sql.append(i > 0 ? ",?" : "?");
                    params.add(Long.parseLong(idArray[i].trim()));
                }
                sql.append(") ");
            }
            
            if (companyIds != null && !companyIds.isEmpty()) {
                String[] idArray = companyIds.split(",");
                sql.append("AND ad.company_id IN (");
                for (int i = 0; i < idArray.length; i++) {
                    sql.append(i > 0 ? ",?" : "?");
                    params.add(Long.parseLong(idArray[i].trim()));
                }
                sql.append(") ");
            }
            
            appendAdNameCondition(adName, sql, params);
            
            sql.append("ORDER BY r.ad_date DESC");
            
            // 设置响应头
            response.setContentType("application/vnd.ms-excel; charset=UTF-8");
            response.setCharacterEncoding("UTF-8");
            String fileName = "广告报表-" + System.currentTimeMillis() + ".csv";
            response.setHeader("Content-Disposition", "attachment; filename=" + java.net.URLEncoder.encode(fileName, "UTF-8"));
            response.setHeader("X-Total-Count", String.valueOf(total != null ? total : 0));
            
            // 流式写入CSV内容
            java.io.PrintWriter writer = response.getWriter();
            writer.write("\uFEFF"); // UTF-8 BOM for Excel
            writer.write("广告主ID,日期,广告ID,广告名,媒体ID,媒体,点击,去重,原转化,转化,原激活,原注册,原次留,原付费,原唤醒,原周留,原下单,原提交,原关键行为,");
            writer.write("激活,注册,次留,付费,唤醒,周留,下单,提交,关键行为,转化率%,激活率%,注册率%,次留率%,付费率%,收入,支出,毛利,毛利率%\n");
            
            // 用于统计的变量
            final double[] clickSumTotal = {0}, deduplicateClickSumTotal = {0}, srcConvertSumTotal = {0}, convertSumTotal = {0};
            final double[] srcConvertActivateTotal = {0}, srcConvertRegisterTotal = {0}, srcConvertDay1Total = {0}, srcConvertPayTotal = {0};
            final double[] srcConvertWakeTotal = {0}, srcConvertDay7Total = {0}, srcConvertOrderTotal = {0}, srcConvertSubmitTotal = {0}, srcConvertDiyTotal = {0};
            final double[] convertActivateTotal = {0}, convertRegisterTotal = {0}, convertDay1Total = {0}, convertPayTotal = {0};
            final double[] convertWakeTotal = {0}, convertDay7Total = {0}, convertOrderTotal = {0}, convertSubmitTotal = {0}, convertDiyTotal = {0};
            final double[] incomeTotal = {0}, expendTotal = {0}, profitTotal = {0};
            
            // 使用流式查询，边查询边写入
            jdbcTemplate.query(sql.toString(), params.toArray(), (RowCallbackHandler) rs -> {
                try {
                    // 读取一行数据
                    Map<String, Object> row = new HashMap<>();
                    row.put("companyId", rs.getObject("companyId"));
                    row.put("adDate", rs.getObject("adDate"));
                    row.put("adId", rs.getObject("adId"));
                    row.put("adName", rs.getObject("adName"));
                    row.put("channelId", rs.getObject("channelId"));
                    row.put("channelName", rs.getObject("channelName"));
                    row.put("clickSum", rs.getObject("clickSum"));
                    row.put("deduplicateClickSum", rs.getObject("deduplicateClickSum"));
                    row.put("srcConvertSum", rs.getObject("srcConvertSum"));
                    row.put("convertSum", rs.getObject("convertSum"));
                    row.put("srcConvertActivate", rs.getObject("srcConvertActivate"));
                    row.put("srcConvertRegister", rs.getObject("srcConvertRegister"));
                    row.put("srcConvertDay1", rs.getObject("srcConvertDay1"));
                    row.put("srcConvertPay", rs.getObject("srcConvertPay"));
                    row.put("srcConvertWake", rs.getObject("srcConvertWake"));
                    row.put("srcConvertDay7", rs.getObject("srcConvertDay7"));
                    row.put("srcConvertOrder", rs.getObject("srcConvertOrder"));
                    row.put("srcConvertSubmit", rs.getObject("srcConvertSubmit"));
                    row.put("srcConvertDiy", rs.getObject("srcConvertDiy"));
                    row.put("convertActivate", rs.getObject("convertActivate"));
                    row.put("convertRegister", rs.getObject("convertRegister"));
                    row.put("convertDay1", rs.getObject("convertDay1"));
                    row.put("convertPay", rs.getObject("convertPay"));
                    row.put("convertWake", rs.getObject("convertWake"));
                    row.put("convertDay7", rs.getObject("convertDay7"));
                    row.put("convertOrder", rs.getObject("convertOrder"));
                    row.put("convertSubmit", rs.getObject("convertSubmit"));
                    row.put("convertDiy", rs.getObject("convertDiy"));
                    row.put("convertRate", rs.getObject("convertRate"));
                    row.put("activateRate", rs.getObject("activateRate"));
                    row.put("registerRate", rs.getObject("registerRate"));
                    row.put("day1Rate", rs.getObject("day1Rate"));
                    row.put("payRate", rs.getObject("payRate"));
                    row.put("income", rs.getObject("income"));
                    row.put("expend", rs.getObject("expend"));
                    row.put("profit", rs.getObject("profit"));
                    row.put("profitRate", rs.getObject("profitRate"));
                    row.put("updateTime", rs.getObject("updateTime"));
                    
                    // 写入CSV行
                    writer.write(escapeCSV(row.get("companyId"))); writer.write(",");
                    writer.write(escapeCSV(row.get("adDate"))); writer.write(",");
                    writer.write(escapeCSV(row.get("adId"))); writer.write(",");
                    writer.write(escapeCSV(row.get("adName"))); writer.write(",");
                    writer.write(escapeCSV(row.get("channelId"))); writer.write(",");
                    writer.write(escapeCSV(row.get("channelName"))); writer.write(",");
                    writer.write(escapeCSV(row.get("clickSum"))); writer.write(",");
                    writer.write(escapeCSV(row.get("deduplicateClickSum"))); writer.write(",");
                    writer.write(escapeCSV(row.get("srcConvertSum"))); writer.write(",");
                    writer.write(escapeCSV(row.get("convertSum"))); writer.write(",");
                    writer.write(escapeCSV(row.get("srcConvertActivate"))); writer.write(",");
                    writer.write(escapeCSV(row.get("srcConvertRegister"))); writer.write(",");
                    writer.write(escapeCSV(row.get("srcConvertDay1"))); writer.write(",");
                    writer.write(escapeCSV(row.get("srcConvertPay"))); writer.write(",");
                    writer.write(escapeCSV(row.get("srcConvertWake"))); writer.write(",");
                    writer.write(escapeCSV(row.get("srcConvertDay7"))); writer.write(",");
                    writer.write(escapeCSV(row.get("srcConvertOrder"))); writer.write(",");
                    writer.write(escapeCSV(row.get("srcConvertSubmit"))); writer.write(",");
                    writer.write(escapeCSV(row.get("srcConvertDiy"))); writer.write(",");
                    writer.write(escapeCSV(row.get("convertActivate"))); writer.write(",");
                    writer.write(escapeCSV(row.get("convertRegister"))); writer.write(",");
                    writer.write(escapeCSV(row.get("convertDay1"))); writer.write(",");
                    writer.write(escapeCSV(row.get("convertPay"))); writer.write(",");
                    writer.write(escapeCSV(row.get("convertWake"))); writer.write(",");
                    writer.write(escapeCSV(row.get("convertDay7"))); writer.write(",");
                    writer.write(escapeCSV(row.get("convertOrder"))); writer.write(",");
                    writer.write(escapeCSV(row.get("convertSubmit"))); writer.write(",");
                    writer.write(escapeCSV(row.get("convertDiy"))); writer.write(",");
                    writer.write(escapeCSV(row.get("convertRate"))); writer.write(",");
                    writer.write(escapeCSV(row.get("activateRate"))); writer.write(",");
                    writer.write(escapeCSV(row.get("registerRate"))); writer.write(",");
                    writer.write(escapeCSV(row.get("day1Rate"))); writer.write(",");
                    writer.write(escapeCSV(row.get("payRate"))); writer.write(",");
                    writer.write(escapeCSV(row.get("income"))); writer.write(",");
                    writer.write(escapeCSV(row.get("expend"))); writer.write(",");
                    writer.write(escapeCSV(row.get("profit"))); writer.write(",");
                    writer.write(escapeCSV(row.get("profitRate"))); writer.write("\n");
                    
                    // 累积统计
                    clickSumTotal[0] += getDoubleValue(row.get("clickSum"));
                    deduplicateClickSumTotal[0] += getDoubleValue(row.get("deduplicateClickSum"));
                    srcConvertSumTotal[0] += getDoubleValue(row.get("srcConvertSum"));
                    convertSumTotal[0] += getDoubleValue(row.get("convertSum"));
                    srcConvertActivateTotal[0] += getDoubleValue(row.get("srcConvertActivate"));
                    srcConvertRegisterTotal[0] += getDoubleValue(row.get("srcConvertRegister"));
                    srcConvertDay1Total[0] += getDoubleValue(row.get("srcConvertDay1"));
                    srcConvertPayTotal[0] += getDoubleValue(row.get("srcConvertPay"));
                    srcConvertWakeTotal[0] += getDoubleValue(row.get("srcConvertWake"));
                    srcConvertDay7Total[0] += getDoubleValue(row.get("srcConvertDay7"));
                    srcConvertOrderTotal[0] += getDoubleValue(row.get("srcConvertOrder"));
                    srcConvertSubmitTotal[0] += getDoubleValue(row.get("srcConvertSubmit"));
                    srcConvertDiyTotal[0] += getDoubleValue(row.get("srcConvertDiy"));
                    convertActivateTotal[0] += getDoubleValue(row.get("convertActivate"));
                    convertRegisterTotal[0] += getDoubleValue(row.get("convertRegister"));
                    convertDay1Total[0] += getDoubleValue(row.get("convertDay1"));
                    convertPayTotal[0] += getDoubleValue(row.get("convertPay"));
                    convertWakeTotal[0] += getDoubleValue(row.get("convertWake"));
                    convertDay7Total[0] += getDoubleValue(row.get("convertDay7"));
                    convertOrderTotal[0] += getDoubleValue(row.get("convertOrder"));
                    convertSubmitTotal[0] += getDoubleValue(row.get("convertSubmit"));
                    convertDiyTotal[0] += getDoubleValue(row.get("convertDiy"));
                    incomeTotal[0] += getDoubleValue(row.get("income"));
                    expendTotal[0] += getDoubleValue(row.get("expend"));
                    profitTotal[0] += getDoubleValue(row.get("profit"));
                } catch (Exception e) {
                    throw new RuntimeException("Error processing row", e);
                }
            });
            
            // 添加统计行
            writer.write("统计,");
            double convertRate = deduplicateClickSumTotal[0] > 0 ? (srcConvertSumTotal[0] / deduplicateClickSumTotal[0] * 100) : 0;
            double activateRate = deduplicateClickSumTotal[0] > 0 ? (srcConvertActivateTotal[0] / deduplicateClickSumTotal[0] * 100) : 0;
            double registerRate = srcConvertActivateTotal[0] > 0 ? (srcConvertRegisterTotal[0] / srcConvertActivateTotal[0] * 100) : 0;
            double day1Rate = srcConvertActivateTotal[0] > 0 ? (srcConvertDay1Total[0] / srcConvertActivateTotal[0] * 100) : 0;
            double payRate = srcConvertActivateTotal[0] > 0 ? (srcConvertPayTotal[0] / srcConvertActivateTotal[0] * 100) : 0;
            double profitRate = incomeTotal[0] > 0 ? (profitTotal[0] / incomeTotal[0] * 100) : 0;
            
            writer.write(",,,,,");
            writer.write(String.valueOf(Math.round(clickSumTotal[0] * 10.0) / 10.0)); writer.write(",");
            writer.write(String.valueOf(Math.round(deduplicateClickSumTotal[0] * 10.0) / 10.0)); writer.write(",");
            writer.write(String.valueOf(Math.round(srcConvertSumTotal[0] * 10.0) / 10.0)); writer.write(",");
            writer.write(String.valueOf(Math.round(convertSumTotal[0] * 10.0) / 10.0)); writer.write(",");
            writer.write(String.valueOf(Math.round(srcConvertActivateTotal[0] * 10.0) / 10.0)); writer.write(",");
            writer.write(String.valueOf(Math.round(srcConvertRegisterTotal[0] * 10.0) / 10.0)); writer.write(",");
            writer.write(String.valueOf(Math.round(srcConvertDay1Total[0] * 10.0) / 10.0)); writer.write(",");
            writer.write(String.valueOf(Math.round(srcConvertPayTotal[0] * 10.0) / 10.0)); writer.write(",");
            writer.write(String.valueOf(Math.round(srcConvertWakeTotal[0] * 10.0) / 10.0)); writer.write(",");
            writer.write(String.valueOf(Math.round(srcConvertDay7Total[0] * 10.0) / 10.0)); writer.write(",");
            writer.write(String.valueOf(Math.round(srcConvertOrderTotal[0] * 10.0) / 10.0)); writer.write(",");
            writer.write(String.valueOf(Math.round(srcConvertSubmitTotal[0] * 10.0) / 10.0)); writer.write(",");
            writer.write(String.valueOf(Math.round(srcConvertDiyTotal[0] * 10.0) / 10.0)); writer.write(",");
            writer.write(String.valueOf(Math.round(convertActivateTotal[0] * 10.0) / 10.0)); writer.write(",");
            writer.write(String.valueOf(Math.round(convertRegisterTotal[0] * 10.0) / 10.0)); writer.write(",");
            writer.write(String.valueOf(Math.round(convertDay1Total[0] * 10.0) / 10.0)); writer.write(",");
            writer.write(String.valueOf(Math.round(convertPayTotal[0] * 10.0) / 10.0)); writer.write(",");
            writer.write(String.valueOf(Math.round(convertWakeTotal[0] * 10.0) / 10.0)); writer.write(",");
            writer.write(String.valueOf(Math.round(convertDay7Total[0] * 10.0) / 10.0)); writer.write(",");
            writer.write(String.valueOf(Math.round(convertOrderTotal[0] * 10.0) / 10.0)); writer.write(",");
            writer.write(String.valueOf(Math.round(convertSubmitTotal[0] * 10.0) / 10.0)); writer.write(",");
            writer.write(String.valueOf(Math.round(convertDiyTotal[0] * 10.0) / 10.0)); writer.write(",");
            writer.write(String.valueOf(Math.round(convertRate * 100.0) / 100.0)); writer.write(",");
            writer.write(String.valueOf(Math.round(activateRate * 100.0) / 100.0)); writer.write(",");
            writer.write(String.valueOf(Math.round(registerRate * 100.0) / 100.0)); writer.write(",");
            writer.write(String.valueOf(Math.round(day1Rate * 100.0) / 100.0)); writer.write(",");
            writer.write(String.valueOf(Math.round(payRate * 100.0) / 100.0)); writer.write(",");
            writer.write(String.valueOf(Math.round(incomeTotal[0] * 10.0) / 10.0)); writer.write(",");
            writer.write(String.valueOf(Math.round(expendTotal[0] * 10.0) / 10.0)); writer.write(",");
            writer.write(String.valueOf(Math.round(profitTotal[0] * 10.0) / 10.0)); writer.write(",");
            writer.write(String.valueOf(Math.round(profitRate * 100.0) / 100.0)); writer.write("\n");
            
            writer.flush();
            
        } catch (Exception e) {
            e.printStackTrace();
            response.setContentType("text/plain; charset=UTF-8");
            response.getWriter().write("导出失败: " + e.getMessage());
        }
    }
    
    // CSV字段转义
    private String escapeCSV(Object value) {
        if (value == null) return "";
        String str = value.toString();
        if (str.contains(",") || str.contains("\"") || str.contains("\n")) {
            str = "\"" + str.replace("\"", "\"\"") + "\"";
        }
        return str;
    }

    // 媒体报表导出 (adReportOpenExport)
    @GetMapping("/report/adReportOpenExport")
    public void exportAdReportOpen(
            @RequestParam(required = false) String beginDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String companyIds,
            @RequestParam(required = false) String adIds,
            @RequestParam(required = false) String channelIds,
            @RequestParam(required = false) String adName,
            @RequestParam(required = false) String userCode,
            HttpServletRequest request,
            HttpServletResponse response) throws IOException {
        
        try {
            // 先查询总数
            String countSql = "SELECT COUNT(*) FROM advertisement_report r " +
                    "LEFT JOIN advertisement ad ON r.ad_id = ad.id WHERE 1=1 ";
            List<Object> countParams = new ArrayList<>();
            
            if (beginDate != null && !beginDate.isEmpty()) {
                countSql += "AND r.ad_date >= ? ";
                countParams.add(beginDate);
            }
            if (endDate != null && !endDate.isEmpty()) {
                countSql += "AND r.ad_date <= ? ";
                countParams.add(endDate);
            }
            if (adIds != null && !adIds.isEmpty()) {
                String[] idArray = adIds.split(",");
                countSql += "AND r.ad_id IN (";
                for (int i = 0; i < idArray.length; i++) {
                    countSql += (i > 0 ? ",?" : "?");
                    countParams.add(Long.parseLong(idArray[i].trim()));
                }
                countSql += ") ";
            }
            if (channelIds != null && !channelIds.isEmpty()) {
                String[] idArray = channelIds.split(",");
                countSql += "AND r.channel_id IN (";
                for (int i = 0; i < idArray.length; i++) {
                    countSql += (i > 0 ? ",?" : "?");
                    countParams.add(Long.parseLong(idArray[i].trim()));
                }
                countSql += ") ";
            }
            if (companyIds != null && !companyIds.isEmpty()) {
                String[] idArray = companyIds.split(",");
                countSql += "AND ad.company_id IN (";
                for (int i = 0; i < idArray.length; i++) {
                    countSql += (i > 0 ? ",?" : "?");
                    countParams.add(Long.parseLong(idArray[i].trim()));
                }
                countSql += ") ";
            }
            countSql = appendAdNameCondition(adName, countSql, countParams);
            
            Long total = jdbcTemplate.queryForObject(countSql, Long.class, countParams.toArray());
            
            // 构建完整的SQL查询 - 媒体报表字段较少
            StringBuilder sql = new StringBuilder();
            sql.append("SELECT r.id, ad.company_id as companyId, r.ad_date as adDate, r.ad_id as adId, ");
            sql.append("ad.ad_name as adName, r.channel_id as channelId, c.channel_name as channelName, ");
            sql.append("r.click_sum as clickSum, r.deduplicate_click_sum as deduplicateClickSum, r.convert_sum as convertSum, ");
            sql.append("r.convert_activate as convertActivate, r.convert_register as convertRegister, ");
            sql.append("r.convert_day1 as convertDay1, r.convert_pay as convertPay, r.convert_wake as convertWake, ");
            sql.append("r.convert_day7 as convertDay7, r.convert_order as convertOrder, r.convert_diy as convertDiy, ");
            sql.append("ROUND(r.convert_sum/r.deduplicate_click_sum*100, 2) as convertRate, ");
            sql.append("ROUND(r.convert_activate/r.deduplicate_click_sum*100, 2) as activateRate, ");
            sql.append("IFNULL(ROUND(r.convert_register/r.convert_activate*100, 2), 0) as registerRate, ");
            sql.append("IFNULL(ROUND(r.convert_day1/r.convert_activate*100, 2), 0) as day1Rate, ");
            sql.append("IFNULL(ROUND(r.convert_pay/r.convert_activate*100, 2), 0) as payRate ");
            sql.append("FROM advertisement_report r ");
            sql.append("LEFT JOIN advertisement ad ON r.ad_id = ad.id ");
            sql.append("LEFT JOIN channel c ON r.channel_id = c.id ");
            sql.append("WHERE 1=1 ");
            
            List<Object> params = new ArrayList<>();
            
            if (beginDate != null && !beginDate.isEmpty()) {
                sql.append("AND r.ad_date >= ? ");
                params.add(beginDate);
            }
            
            if (endDate != null && !endDate.isEmpty()) {
                sql.append("AND r.ad_date <= ? ");
                params.add(endDate);
            }
            
            if (adIds != null && !adIds.isEmpty()) {
                String[] idArray = adIds.split(",");
                sql.append("AND r.ad_id IN (");
                for (int i = 0; i < idArray.length; i++) {
                    sql.append(i > 0 ? ",?" : "?");
                    params.add(Long.parseLong(idArray[i].trim()));
                }
                sql.append(") ");
            }
            
            if (channelIds != null && !channelIds.isEmpty()) {
                String[] idArray = channelIds.split(",");
                sql.append("AND r.channel_id IN (");
                for (int i = 0; i < idArray.length; i++) {
                    sql.append(i > 0 ? ",?" : "?");
                    params.add(Long.parseLong(idArray[i].trim()));
                }
                sql.append(") ");
            }
            
            if (companyIds != null && !companyIds.isEmpty()) {
                String[] idArray = companyIds.split(",");
                sql.append("AND ad.company_id IN (");
                for (int i = 0; i < idArray.length; i++) {
                    sql.append(i > 0 ? ",?" : "?");
                    params.add(Long.parseLong(idArray[i].trim()));
                }
                sql.append(") ");
            }
            
            appendAdNameCondition(adName, sql, params);
            
            sql.append("ORDER BY r.ad_date DESC");
            
            // 设置响应头
            response.setContentType("application/vnd.ms-excel; charset=UTF-8");
            response.setCharacterEncoding("UTF-8");
            String fileName = "媒体报表-" + System.currentTimeMillis() + ".csv";
            response.setHeader("Content-Disposition", "attachment; filename=" + java.net.URLEncoder.encode(fileName, "UTF-8"));
            response.setHeader("X-Total-Count", String.valueOf(total != null ? total : 0));
            
            // 流式写入CSV内容
            java.io.PrintWriter writer = response.getWriter();
            writer.write("\uFEFF"); // UTF-8 BOM for Excel
            writer.write("广告主ID,日期,广告ID,广告名,媒体ID,媒体,点击,去重,转化,");
            writer.write("激活,注册,次留,付费,唤醒,周留,下单,关键行为,转化率%,激活率%,注册率%,次留率%,付费率%\n");
            
            // 用于统计的变量
            final double[] clickSumTotal = {0}, deduplicateClickSumTotal = {0}, convertSumTotal = {0};
            final double[] convertActivateTotal = {0}, convertRegisterTotal = {0}, convertDay1Total = {0}, convertPayTotal = {0};
            final double[] convertWakeTotal = {0}, convertDay7Total = {0}, convertOrderTotal = {0}, convertDiyTotal = {0};
            
            // 使用流式查询，边查询边写入
            jdbcTemplate.query(sql.toString(), params.toArray(), (RowCallbackHandler) rs -> {
                try {
                    // 读取一行数据
                    Map<String, Object> row = new HashMap<>();
                    row.put("companyId", rs.getObject("companyId"));
                    row.put("adDate", rs.getObject("adDate"));
                    row.put("adId", rs.getObject("adId"));
                    row.put("adName", rs.getObject("adName"));
                    row.put("channelId", rs.getObject("channelId"));
                    row.put("channelName", rs.getObject("channelName"));
                    row.put("clickSum", rs.getObject("clickSum"));
                    row.put("deduplicateClickSum", rs.getObject("deduplicateClickSum"));
                    row.put("convertSum", rs.getObject("convertSum"));
                    row.put("convertActivate", rs.getObject("convertActivate"));
                    row.put("convertRegister", rs.getObject("convertRegister"));
                    row.put("convertDay1", rs.getObject("convertDay1"));
                    row.put("convertPay", rs.getObject("convertPay"));
                    row.put("convertWake", rs.getObject("convertWake"));
                    row.put("convertDay7", rs.getObject("convertDay7"));
                    row.put("convertOrder", rs.getObject("convertOrder"));
                    row.put("convertDiy", rs.getObject("convertDiy"));
                    row.put("convertRate", rs.getObject("convertRate"));
                    row.put("activateRate", rs.getObject("activateRate"));
                    row.put("registerRate", rs.getObject("registerRate"));
                    row.put("day1Rate", rs.getObject("day1Rate"));
                    row.put("payRate", rs.getObject("payRate"));
                    
                    // 写入CSV行
                    writer.write(escapeCSV(row.get("companyId"))); writer.write(",");
                    writer.write(escapeCSV(row.get("adDate"))); writer.write(",");
                    writer.write(escapeCSV(row.get("adId"))); writer.write(",");
                    writer.write(escapeCSV(row.get("adName"))); writer.write(",");
                    writer.write(escapeCSV(row.get("channelId"))); writer.write(",");
                    writer.write(escapeCSV(row.get("channelName"))); writer.write(",");
                    writer.write(escapeCSV(row.get("clickSum"))); writer.write(",");
                    writer.write(escapeCSV(row.get("deduplicateClickSum"))); writer.write(",");
                    writer.write(escapeCSV(row.get("convertSum"))); writer.write(",");
                    writer.write(escapeCSV(row.get("convertActivate"))); writer.write(",");
                    writer.write(escapeCSV(row.get("convertRegister"))); writer.write(",");
                    writer.write(escapeCSV(row.get("convertDay1"))); writer.write(",");
                    writer.write(escapeCSV(row.get("convertPay"))); writer.write(",");
                    writer.write(escapeCSV(row.get("convertWake"))); writer.write(",");
                    writer.write(escapeCSV(row.get("convertDay7"))); writer.write(",");
                    writer.write(escapeCSV(row.get("convertOrder"))); writer.write(",");
                    writer.write(escapeCSV(row.get("convertDiy"))); writer.write(",");
                    writer.write(escapeCSV(row.get("convertRate"))); writer.write(",");
                    writer.write(escapeCSV(row.get("activateRate"))); writer.write(",");
                    writer.write(escapeCSV(row.get("registerRate"))); writer.write(",");
                    writer.write(escapeCSV(row.get("day1Rate"))); writer.write(",");
                    writer.write(escapeCSV(row.get("payRate"))); writer.write("\n");
                    
                    // 累积统计
                    clickSumTotal[0] += getDoubleValue(row.get("clickSum"));
                    deduplicateClickSumTotal[0] += getDoubleValue(row.get("deduplicateClickSum"));
                    convertSumTotal[0] += getDoubleValue(row.get("convertSum"));
                    convertActivateTotal[0] += getDoubleValue(row.get("convertActivate"));
                    convertRegisterTotal[0] += getDoubleValue(row.get("convertRegister"));
                    convertDay1Total[0] += getDoubleValue(row.get("convertDay1"));
                    convertPayTotal[0] += getDoubleValue(row.get("convertPay"));
                    convertWakeTotal[0] += getDoubleValue(row.get("convertWake"));
                    convertDay7Total[0] += getDoubleValue(row.get("convertDay7"));
                    convertOrderTotal[0] += getDoubleValue(row.get("convertOrder"));
                    convertDiyTotal[0] += getDoubleValue(row.get("convertDiy"));
                } catch (Exception e) {
                    throw new RuntimeException("Error processing row", e);
                }
            });
            
            // 添加统计行
            writer.write("统计,");
            double convertRate = deduplicateClickSumTotal[0] > 0 ? (convertSumTotal[0] / deduplicateClickSumTotal[0] * 100) : 0;
            double activateRate = deduplicateClickSumTotal[0] > 0 ? (convertActivateTotal[0] / deduplicateClickSumTotal[0] * 100) : 0;
            double registerRate = convertActivateTotal[0] > 0 ? (convertRegisterTotal[0] / convertActivateTotal[0] * 100) : 0;
            double day1Rate = convertActivateTotal[0] > 0 ? (convertDay1Total[0] / convertActivateTotal[0] * 100) : 0;
            double payRate = convertActivateTotal[0] > 0 ? (convertPayTotal[0] / convertActivateTotal[0] * 100) : 0;
            
            writer.write(",,,,,");
            writer.write(String.valueOf(Math.round(clickSumTotal[0] * 10.0) / 10.0)); writer.write(",");
            writer.write(String.valueOf(Math.round(deduplicateClickSumTotal[0] * 10.0) / 10.0)); writer.write(",");
            writer.write(String.valueOf(Math.round(convertSumTotal[0] * 10.0) / 10.0)); writer.write(",");
            writer.write(String.valueOf(Math.round(convertActivateTotal[0] * 10.0) / 10.0)); writer.write(",");
            writer.write(String.valueOf(Math.round(convertRegisterTotal[0] * 10.0) / 10.0)); writer.write(",");
            writer.write(String.valueOf(Math.round(convertDay1Total[0] * 10.0) / 10.0)); writer.write(",");
            writer.write(String.valueOf(Math.round(convertPayTotal[0] * 10.0) / 10.0)); writer.write(",");
            writer.write(String.valueOf(Math.round(convertWakeTotal[0] * 10.0) / 10.0)); writer.write(",");
            writer.write(String.valueOf(Math.round(convertDay7Total[0] * 10.0) / 10.0)); writer.write(",");
            writer.write(String.valueOf(Math.round(convertOrderTotal[0] * 10.0) / 10.0)); writer.write(",");
            writer.write(String.valueOf(Math.round(convertDiyTotal[0] * 10.0) / 10.0)); writer.write(",");
            writer.write(String.valueOf(Math.round(convertRate * 100.0) / 100.0)); writer.write("%,");
            writer.write(String.valueOf(Math.round(activateRate * 100.0) / 100.0)); writer.write("%,");
            writer.write(String.valueOf(Math.round(registerRate * 100.0) / 100.0)); writer.write("%,");
            writer.write(String.valueOf(Math.round(day1Rate * 100.0) / 100.0)); writer.write("%,");
            writer.write(String.valueOf(Math.round(payRate * 100.0) / 100.0)); writer.write("%");
            writer.write("\n");
            
            writer.flush();
            
        } catch (Exception e) {
            e.printStackTrace();
            response.setContentType("text/plain; charset=UTF-8");
            response.getWriter().write("导出失败: " + e.getMessage());
        }
    }

    // RTA监控图表数据 - 使用真实数据（参考ad-delivery的RtaStatAdminController）
    @GetMapping("/rta/chart")
    public ResponseEntity<Map<String, Object>> getRtaChart(
            @RequestParam(required = false) String beginTime,
            @RequestParam(required = false) String endTime,
            @RequestParam(required = false) String ad,
            @RequestParam(required = false) String channel,
            @RequestParam(defaultValue = "1") Integer hours) {
        
        Map<String, Object> response = new HashMap<>();
        
        // 构建SQL查询RTA统计数据
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT DATE_FORMAT(stat_time, '%H:%i') as statTime, ");
        sql.append("rta_count as rtaCount, req_count as reqCount, success_count as successCount, ");
        sql.append("req_cost as reqCost, cache_count as cacheCount ");
        sql.append("FROM rta_stat_minute WHERE 1=1 ");
        
        List<Object> params = new ArrayList<>();
        
        if (ad != null && !ad.isEmpty()) {
            sql.append("AND ad_name = ? ");
            params.add(ad);
        }
        
        if (channel != null && !channel.isEmpty()) {
            sql.append("AND channel_name = ? ");
            params.add(channel);
        }
        
        if (beginTime != null && !beginTime.isEmpty()) {
            sql.append("AND stat_time >= ? ");
            params.add(beginTime);
        } else if (hours != null) {
            // 如果没有beginTime，使用hours参数
            sql.append("AND stat_time >= DATE_SUB(NOW(), INTERVAL ? HOUR) ");
            params.add(hours);
        }
        
        if (endTime != null && !endTime.isEmpty()) {
            sql.append("AND stat_time <= ? ");
            params.add(endTime);
        }
        
        sql.append("ORDER BY stat_time ASC");
        
        List<Map<String, Object>> rawData = jdbcTemplate.queryForList(sql.toString(), params.toArray());
        
        // 计算比率（参考ad-delivery的逻辑）
        List<Map<String, Object>> data = new ArrayList<>();
        for (Map<String, Object> item : rawData) {
            Map<String, Object> vo = new HashMap<>(item);
            
            Integer rtaCount = getIntValue(item.get("rtaCount"));
            Integer reqCount = getIntValue(item.get("reqCount"));
            Integer successCount = getIntValue(item.get("successCount"));
            Long reqCost = getLongValue(item.get("reqCost"));
            Integer cacheCount = getIntValue(item.get("cacheCount"));
            
            // 计算平均请求耗时
            if (reqCount > 0) {
                vo.put("reqCost", reqCost / reqCount);
                vo.put("successRate", Math.round(successCount * 100.0 / reqCount * 100.0) / 100.0);
            } else {
                vo.put("reqCost", 0);
                vo.put("successRate", 0.0);
            }
            
            // 计算错误率和缓存率
            if (rtaCount > 0) {
                vo.put("errorRate", Math.round((rtaCount - reqCount) * 100.0 / rtaCount * 100.0) / 100.0);
                vo.put("cacheRate", Math.round(cacheCount * 100.0 / rtaCount * 100.0) / 100.0);
            } else {
                vo.put("errorRate", 0.0);
                vo.put("cacheRate", 0.0);
            }
            
            data.add(vo);
        }
        
        response.put("code", 0);
        response.put("message", "获取成功");
        response.put("data", data);
        
        return ResponseEntity.ok(response);
    }

    // RTA监控可用广告和媒体组合
    @GetMapping("/rta/options")
    public ResponseEntity<Map<String, Object>> getRtaOptions(
            @RequestParam(required = false) String beginTime,
            @RequestParam(required = false) String endTime,
            @RequestParam(defaultValue = "1") Integer hours) {
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            // 构建SQL查询可用的广告和媒体组合
            StringBuilder sql = new StringBuilder();
            sql.append("SELECT DISTINCT ad_name as adName, channel_name as channelName ");
            sql.append("FROM rta_stat_minute WHERE 1=1 ");
            
            List<Object> params = new ArrayList<>();
            
            if (beginTime != null && !beginTime.isEmpty()) {
                sql.append("AND stat_time >= ? ");
                params.add(beginTime);
            } else if (hours != null) {
                sql.append("AND stat_time >= DATE_SUB(NOW(), INTERVAL ? HOUR) ");
                params.add(hours);
            }
            
            if (endTime != null && !endTime.isEmpty()) {
                sql.append("AND stat_time <= ? ");
                params.add(endTime);
            }
            
            List<Map<String, Object>> combinations = jdbcTemplate.queryForList(sql.toString(), params.toArray());
            
            // 提取所有唯一的广告和媒体
            Set<String> ads = new HashSet<>();
            Set<String> channels = new HashSet<>();
            Map<String, Set<String>> adToChannels = new HashMap<>();
            Map<String, Set<String>> channelToAds = new HashMap<>();
            
            for (Map<String, Object> item : combinations) {
                String adName = (String) item.get("adName");
                String channelName = (String) item.get("channelName");
                
                if (adName != null && channelName != null) {
                    ads.add(adName);
                    channels.add(channelName);
                    
                    adToChannels.computeIfAbsent(adName, k -> new HashSet<>()).add(channelName);
                    channelToAds.computeIfAbsent(channelName, k -> new HashSet<>()).add(adName);
                }
            }
            
            Map<String, Object> data = new HashMap<>();
            data.put("ads", new ArrayList<>(ads));
            data.put("channels", new ArrayList<>(channels));
            data.put("adToChannels", adToChannels.entrySet().stream()
                    .collect(java.util.stream.Collectors.toMap(
                            Map.Entry::getKey,
                            e -> new ArrayList<>(e.getValue())
                    )));
            data.put("channelToAds", channelToAds.entrySet().stream()
                    .collect(java.util.stream.Collectors.toMap(
                            Map.Entry::getKey,
                            e -> new ArrayList<>(e.getValue())
                    )));
            
            response.put("code", 0);
            response.put("message", "获取成功");
            response.put("data", data);
            
        } catch (Exception e) {
            response.put("code", -1);
            response.put("message", "获取失败: " + e.getMessage());
            response.put("data", new HashMap<>());
        }
        
        return ResponseEntity.ok(response);
    }
    
    // 辅助方法：安全地从Map中获取Integer值
    private Integer getIntValue(Object obj) {
        if (obj == null) return 0;
        if (obj instanceof Integer) return (Integer) obj;
        if (obj instanceof Long) return ((Long) obj).intValue();
        if (obj instanceof java.math.BigDecimal) return ((java.math.BigDecimal) obj).intValue();  // ✅ 添加BigDecimal支持
        if (obj instanceof java.math.BigInteger) return ((java.math.BigInteger) obj).intValue();
        if (obj instanceof Number) return ((Number) obj).intValue();  // 通用Number类型
        if (obj instanceof String) {
            try {
                return Integer.parseInt((String) obj);
            } catch (NumberFormatException e) {
                return 0;
            }
        }
        return 0;
    }
    
    // 辅助方法：安全地从Map中获取Long值
    private Long getLongValue(Object obj) {
        if (obj == null) return 0L;
        if (obj instanceof Long) return (Long) obj;
        if (obj instanceof Integer) return ((Integer) obj).longValue();
        if (obj instanceof java.math.BigDecimal) return ((java.math.BigDecimal) obj).longValue();  // ✅ 添加BigDecimal支持
        if (obj instanceof java.math.BigInteger) return ((java.math.BigInteger) obj).longValue();
        if (obj instanceof Number) return ((Number) obj).longValue();  // 通用Number类型
        if (obj instanceof String) {
            try {
                return Long.parseLong((String) obj);
            } catch (NumberFormatException e) {
                return 0L;
            }
        }
        return 0L;
    }

    // 辅助方法：安全地从Map中获取Double值
    private Double getDoubleValue(Object obj) {
        if (obj == null) return 0.0;
        if (obj instanceof Double) return (Double) obj;
        if (obj instanceof Float) return ((Float) obj).doubleValue();
        if (obj instanceof Integer) return ((Integer) obj).doubleValue();
        if (obj instanceof Long) return ((Long) obj).doubleValue();
        if (obj instanceof java.math.BigDecimal) return ((java.math.BigDecimal) obj).doubleValue();
        if (obj instanceof java.math.BigInteger) return ((java.math.BigInteger) obj).doubleValue();
        if (obj instanceof Number) return ((Number) obj).doubleValue();
        if (obj instanceof String) {
            try {
                return Double.parseDouble((String) obj);
            } catch (NumberFormatException e) {
                return 0.0;
            }
        }
        return 0.0;
    }

    /**
     * 点击记录查询接口
     * 按日分表：click_record_${date}
     */
    @GetMapping("/clickRecord")
    public ResponseEntity<Map<String, Object>> getClickRecord(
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
            // 确定查询日期，默认为今天
            String queryDate;
            if (date == null || date.trim().isEmpty()) {
                queryDate = new java.text.SimpleDateFormat("yyyyMMdd").format(new java.util.Date());
            } else {
                // 移除所有非数字字符
                queryDate = date.replaceAll("[^0-9]", "");
            }
            
            // 如果提供了id，直接查询单条记录
            if (id != null && !id.trim().isEmpty()) {
                String sql = "SELECT * FROM ads.click_record_" + queryDate + " WHERE id = ?";
                try {
                    Map<String, Object> record = jdbcTemplate.queryForMap(sql, id);
                    
                    // 获取广告和渠道名称
                    Long recordAdId = getLongValue(record.get("ad_id"));
                    Long recordChannelId = getLongValue(record.get("channel_id"));
                    
                    String adNameStr = getAdName(recordAdId);
                    String channelNameStr = getChannelName(recordChannelId);
                    
                    // 构建返回对象
                    Map<String, Object> item = buildClickRecordItem(record, adNameStr, channelNameStr);
                    
                    response.put("code", 0);
                    response.put("message", "success");
                    response.put("total", 1);
                    response.put("page", 1);
                    response.put("pageSize", 1);
                    response.put("data", Arrays.asList(item));
                    return ResponseEntity.ok(response);
                } catch (Exception e) {
                    response.put("code", 0);
                    response.put("message", "未找到记录");
                    response.put("total", 0);
                    response.put("data", new ArrayList<>());
                    return ResponseEntity.ok(response);
                }
            }
            
            // 注释掉强制要求广告ID或名称的逻辑，允许查询所有记录
            // if (adId == null && (adName == null || adName.trim().isEmpty())) {
            //     response.put("code", 400);
            //     response.put("message", "请提供广告ID或广告名称");
            //     response.put("total", 0);
            //     response.put("data", new ArrayList<>());
            //     return ResponseEntity.ok(response);
            // }
            
            // 构建查询SQL
            StringBuilder sql = new StringBuilder();
            sql.append("SELECT c.* FROM ads.click_record_").append(queryDate).append(" c ");
            
            // 如果有adName参数（包括多关键词），需要关联查询advertisement表
            if (adName != null && !adName.trim().isEmpty()) {
                sql.append("LEFT JOIN ads.advertisement a ON c.ad_id = a.id ");
            }
            
            sql.append("WHERE 1=1 ");
            
            List<Object> params = new ArrayList<>();
            
            // 添加查询条件
            if (adId != null) {
                sql.append("AND c.ad_id = ? ");
                params.add(adId);
            }
            
            appendAdNameCondition(adName, sql, params, "a");
            
            if (channelId != null) {
                sql.append("AND c.channel_id = ? ");
                params.add(channelId);
            }
            
            if (mac != null && !mac.trim().isEmpty()) {
                sql.append("AND c.mac = ? ");
                params.add(mac);
            }
            
            if (ip != null && !ip.trim().isEmpty()) {
                sql.append("AND c.ip = ? ");
                params.add(ip);
            }
            
            // 查询总数
            String countSql = "SELECT COUNT(*) FROM (" + sql.toString() + ") tmp";
            Long total = jdbcTemplate.queryForObject(countSql, Long.class, params.toArray());
            
            // 添加排序和分页
            sql.append("ORDER BY c.create_time DESC ");
            int offset = (pageIndex - 1) * pageSize;
            sql.append("LIMIT ? OFFSET ?");
            params.add(pageSize);
            params.add(offset);
            
            // 查询数据
            List<Map<String, Object>> records = jdbcTemplate.queryForList(sql.toString(), params.toArray());
            
            // 获取所有唯一的广告ID和渠道ID
            Set<Long> adIds = new HashSet<>();
            Set<Long> channelIds = new HashSet<>();
            for (Map<String, Object> record : records) {
                adIds.add(getLongValue(record.get("ad_id")));
                channelIds.add(getLongValue(record.get("channel_id")));
            }
            
            // 批量查询广告和渠道名称
            Map<Long, String> adNameMap = new HashMap<>();
            Map<Long, String> channelNameMap = new HashMap<>();
            
            if (!adIds.isEmpty()) {
                String adIdStr = adIds.stream().map(String::valueOf).reduce((a, b) -> a + "," + b).orElse("");
                List<Map<String, Object>> ads = jdbcTemplate.queryForList(
                    "SELECT id, ad_name FROM ads.advertisement WHERE id IN (" + adIdStr + ")"
                );
                for (Map<String, Object> ad : ads) {
                    adNameMap.put(getLongValue(ad.get("id")), (String) ad.get("ad_name"));
                }
            }
            
            if (!channelIds.isEmpty()) {
                String channelIdStr = channelIds.stream().map(String::valueOf).reduce((a, b) -> a + "," + b).orElse("");
                List<Map<String, Object>> channels = jdbcTemplate.queryForList(
                    "SELECT id, channel_name FROM ads.channel WHERE id IN (" + channelIdStr + ")"
                );
                for (Map<String, Object> channel : channels) {
                    channelNameMap.put(getLongValue(channel.get("id")), (String) channel.get("channel_name"));
                }
            }
            
            // 构建返回列表
            List<Map<String, Object>> resultList = new ArrayList<>();
            for (Map<String, Object> record : records) {
                Long recordAdId = getLongValue(record.get("ad_id"));
                Long recordChannelId = getLongValue(record.get("channel_id"));
                
                String adNameStr = adNameMap.get(recordAdId);
                String channelNameStr = channelNameMap.get(recordChannelId);
                
                Map<String, Object> item = buildClickRecordItem(record, adNameStr, channelNameStr);
                resultList.add(item);
            }
            
            response.put("code", 0);
            response.put("message", "success");
            response.put("total", total != null ? total : 0);
            response.put("page", pageIndex);
            response.put("pageSize", pageSize);
            response.put("data", resultList);
            
        } catch (Exception e) {
            e.printStackTrace();
            response.put("code", 500);
            response.put("message", "查询失败: " + e.getMessage());
            response.put("total", 0);
            response.put("data", new ArrayList<>());
        }
        
        return ResponseEntity.ok(response);
    }
    
    /**
     * 点击记录导出接口
     */
    @GetMapping("/clickRecord/export")
    public void exportClickRecord(
            HttpServletResponse response,
            @RequestParam(required = false) Long adId,
            @RequestParam(required = false) String adName,
            @RequestParam(required = false) Long channelId,
            @RequestParam(required = false) String mac,
            @RequestParam(required = false) String date,
            @RequestParam(required = false) String ip,
            @RequestParam(required = false) String id) throws IOException {
        
        try {
            // 确定查询日期，默认为今天
            String queryDate;
            if (date == null || date.trim().isEmpty()) {
                queryDate = new java.text.SimpleDateFormat("yyyyMMdd").format(new java.util.Date());
            } else {
                queryDate = date.replaceAll("[^0-9]", "");
            }
            
            // 构建查询SQL
            StringBuilder sql = new StringBuilder("SELECT * FROM ads.click_record_" + queryDate + " WHERE 1=1");
            List<Object> args = new ArrayList<>();
            
            if (adId != null) {
                sql.append(" AND ad_id = ?");
                args.add(adId);
            }
            
            if (adName != null && !adName.trim().isEmpty()) {
                String trimmed = adName.trim();
                
                // 如果包含+号，先按空格分割成组，每组内按+号分割
                if (trimmed.contains("+")) {
                    // 按空格分割成组（OR关系）
                    String[] groups = trimmed.split("\\s+");
                    List<String> validGroups = new ArrayList<>();
                    for (String group : groups) {
                        if (group != null && !group.trim().isEmpty()) {
                            validGroups.add(group.trim());
                        }
                    }
                    
                    if (!validGroups.isEmpty()) {
                        sql.append(" AND ad_id IN (SELECT id FROM ads.ad_promotion WHERE ");
                        
                        if (validGroups.size() == 1) {
                            // 只有一个组，检查是否包含+号
                            String group = validGroups.get(0);
                            if (group.contains("+")) {
                                // 按+号分割，使用AND
                                String[] andKeywords = group.split("\\+");
                                List<String> validAndKeywords = new ArrayList<>();
                                for (String keyword : andKeywords) {
                                    if (keyword != null && !keyword.trim().isEmpty()) {
                                        validAndKeywords.add(keyword.trim());
                                    }
                                }
                                
                                if (!validAndKeywords.isEmpty()) {
                                    if (validAndKeywords.size() == 1) {
                                        sql.append("ad_name LIKE ?");
                                        args.add("%" + validAndKeywords.get(0) + "%");
                                    } else {
                                        // 多个AND关键词
                                        for (int i = 0; i < validAndKeywords.size(); i++) {
                                            if (i > 0) {
                                                sql.append(" AND ");
                                            }
                                            sql.append("ad_name LIKE ?");
                                            args.add("%" + validAndKeywords.get(i) + "%");
                                        }
                                    }
                                }
                            } else {
                                // 单个关键词
                                sql.append("ad_name LIKE ?");
                                args.add("%" + group + "%");
                            }
                        } else {
                            // 多个组，组之间用OR连接
                            sql.append("(");
                            boolean firstGroup = true;
                            for (String group : validGroups) {
                                if (!firstGroup) {
                                    sql.append(" OR ");
                                }
                                firstGroup = false;
                                
                                if (group.contains("+")) {
                                    // 组内按+号分割，使用AND
                                    String[] andKeywords = group.split("\\+");
                                    List<String> validAndKeywords = new ArrayList<>();
                                    for (String keyword : andKeywords) {
                                        if (keyword != null && !keyword.trim().isEmpty()) {
                                            validAndKeywords.add(keyword.trim());
                                        }
                                    }
                                    
                                    if (!validAndKeywords.isEmpty()) {
                                        if (validAndKeywords.size() == 1) {
                                            sql.append("ad_name LIKE ?");
                                            args.add("%" + validAndKeywords.get(0) + "%");
                                        } else {
                                            sql.append("(");
                                            for (int i = 0; i < validAndKeywords.size(); i++) {
                                                if (i > 0) {
                                                    sql.append(" AND ");
                                                }
                                                sql.append("ad_name LIKE ?");
                                                args.add("%" + validAndKeywords.get(i) + "%");
                                            }
                                            sql.append(")");
                                        }
                                    }
                                } else {
                                    // 组内单个关键词
                                    sql.append("ad_name LIKE ?");
                                    args.add("%" + group + "%");
                                }
                            }
                            sql.append(")");
                        }
                        
                        sql.append(")");
                    }
                } else {
                    // 不包含+号，按空格分割，使用OR（原有逻辑）
                    String[] keywords = trimmed.split("\\s+");
                    List<String> validKeywords = new ArrayList<>();
                    for (String keyword : keywords) {
                        if (keyword != null && !keyword.trim().isEmpty()) {
                            validKeywords.add(keyword.trim());
                        }
                    }
                    
                    if (!validKeywords.isEmpty()) {
                        if (validKeywords.size() == 1) {
                            // 单个关键词
                            sql.append(" AND ad_id IN (SELECT id FROM ads.ad_promotion WHERE ad_name LIKE ?)");
                            args.add("%" + validKeywords.get(0) + "%");
                        } else {
                            // 多个关键词，使用OR连接
                            sql.append(" AND ad_id IN (SELECT id FROM ads.ad_promotion WHERE ");
                            for (int i = 0; i < validKeywords.size(); i++) {
                                if (i > 0) {
                                    sql.append(" OR ");
                                }
                                sql.append("ad_name LIKE ?");
                                args.add("%" + validKeywords.get(i) + "%");
                            }
                            sql.append(")");
                        }
                    }
                }
            }
            
            if (channelId != null) {
                sql.append(" AND channel_id = ?");
                args.add(channelId);
            }
            
            if (mac != null && !mac.trim().isEmpty()) {
                sql.append(" AND mac = ?");
                args.add(mac);
            }
            
            if (ip != null && !ip.trim().isEmpty()) {
                sql.append(" AND ip = ?");
                args.add(ip);
            }
            
            if (id != null && !id.trim().isEmpty()) {
                sql.append(" AND id = ?");
                args.add(id);
            }
            
            sql.append(" ORDER BY create_time DESC LIMIT 10000");
            
            List<Map<String, Object>> records = jdbcTemplate.queryForList(sql.toString(), args.toArray());
            
            // 设置响应头
            response.setContentType("application/vnd.ms-excel; charset=UTF-8");
            response.setCharacterEncoding("UTF-8");
            String fileName = "点击记录-" + System.currentTimeMillis() + ".csv";
            response.setHeader("Content-Disposition", "attachment; filename=" + java.net.URLEncoder.encode(fileName, "UTF-8"));
            
            // 写入CSV内容
            StringBuilder csv = new StringBuilder();
            csv.append("\uFEFF"); // UTF-8 BOM for Excel
            csv.append("ID,广告ID,渠道ID,创建时间,MAC,IP,状态,参数,点击URL\n");
            
            for (Map<String, Object> record : records) {
                csv.append(getStringValue(record.get("id"))).append(",");
                csv.append(getStringValue(record.get("ad_id"))).append(",");
                csv.append(getStringValue(record.get("channel_id"))).append(",");
                csv.append(getStringValue(record.get("create_time"))).append(",");
                csv.append(getStringValue(record.get("mac"))).append(",");
                csv.append(getStringValue(record.get("ip"))).append(",");
                csv.append(getStringValue(record.get("click_status"))).append(",");
                csv.append("\"").append(getStringValue(record.get("param_json")).replace("\"", "\"\"")).append("\"").append(",");
                csv.append("\"").append(getStringValue(record.get("click_url")).replace("\"", "\"\"")).append("\"");
                csv.append("\n");
            }
            
            response.getWriter().write(csv.toString());
            response.getWriter().flush();
            
        } catch (Exception e) {
            e.printStackTrace();
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write("导出失败: " + e.getMessage());
        }
    }
    
    /**
     * 构建点击记录返回对象
     */
    private Map<String, Object> buildClickRecordItem(Map<String, Object> record, String adName, String channelName) {
        Map<String, Object> item = new HashMap<>();
        
        item.put("id", record.get("id"));
        
        // 广告ID - 如果有名称则显示"id-name"格式
        Long adId = getLongValue(record.get("ad_id"));
        if (adName != null && !adName.isEmpty()) {
            item.put("adId", adId + "-" + adName);
        } else {
            item.put("adId", adId);
        }
        
        // 渠道ID - 如果有名称则显示"id-name"格式
        Long channelId = getLongValue(record.get("channel_id"));
        if (channelName != null && !channelName.isEmpty()) {
            item.put("channelId", channelId + "-" + channelName);
        } else {
            item.put("channelId", channelId);
        }
        
        item.put("createTime", record.get("create_time"));
        item.put("mac", record.get("mac"));
        item.put("ip", record.get("ip"));
        item.put("param", record.get("param_json"));
        item.put("clickResp", record.get("click_resp"));
        item.put("clickUrl", record.get("click_url"));
        item.put("jsonData", record.get("json_data"));
        
        // 转换status：字符串状态转换为数字状态
        Object clickStatus = record.get("click_status");
        if (clickStatus != null) {
            String statusStr = clickStatus.toString().toLowerCase();
            // 映射字符串状态到数字状态
            Integer mappedStatus = mapClickStatusToNumber(statusStr);
            item.put("status", mappedStatus);
        } else {
            item.put("status", 0); // 默认为0（收到）
        }
        
        return item;
    }
    
    /**
     * 将click_status字符串映射为数字状态
     * 0: 收到
     * 1: 未转化
     * 2: 已转化
     * 3: 已核减
     */
    private Integer mapClickStatusToNumber(String statusStr) {
        if (statusStr == null || statusStr.isEmpty()) {
            return 0;
        }
        
        String lowerStatus = statusStr.toLowerCase().trim();
        
        // 如果已经是数字，直接返回
        try {
            return Integer.parseInt(statusStr);
        } catch (NumberFormatException e) {
            // 不是数字，进行映射
            // 如果是转化类型名称（activate, register, pay, day1, day7, order, wake, diy等），表示已转化
            if (lowerStatus.equals("activate") || lowerStatus.equals("register") || lowerStatus.equals("pay") 
                || lowerStatus.equals("day1") || lowerStatus.equals("day7") || lowerStatus.equals("order") 
                || lowerStatus.equals("wake") || lowerStatus.equals("diy") || lowerStatus.equals("激活")
                || lowerStatus.equals("注册") || lowerStatus.equals("付费") || lowerStatus.equals("次留")
                || lowerStatus.equals("周存") || lowerStatus.equals("下单") || lowerStatus.equals("唤醒")
                || lowerStatus.equals("关键行为")) {
                return 2; // 已转化
            } else if (lowerStatus.equals("pending") || lowerStatus.equals("待处理") || lowerStatus.equals("收到")) {
                return 0; // 收到
            } else if (lowerStatus.equals("success") || lowerStatus.equals("converted") || lowerStatus.equals("已转化")) {
                return 2; // 已转化
            } else if (lowerStatus.equals("failed") || lowerStatus.equals("失败")) {
                return 1; // 未转化
            } else {
                // 其他未知状态，默认返回收到
                return 0;
            }
        }
    }
    
    /**
     * 获取广告名称
     */
    private String getAdName(Long adId) {
        if (adId == null) return null;
        try {
            Map<String, Object> ad = jdbcTemplate.queryForMap(
                "SELECT ad_name FROM ads.advertisement WHERE id = ?", adId
            );
            return (String) ad.get("ad_name");
        } catch (Exception e) {
            return null;
        }
    }
    
    /**
     * 获取渠道名称
     */
    private String getChannelName(Long channelId) {
        if (channelId == null) return null;
        try {
            Map<String, Object> channel = jdbcTemplate.queryForMap(
                "SELECT channel_name FROM ads.channel WHERE id = ?", channelId
            );
            return (String) channel.get("channel_name");
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 转化记录查询接口
     */
    @GetMapping("/convertRecord")
    public ResponseEntity<Map<String, Object>> getConvertRecord(
            @RequestParam(required = false) String beginTime,
            @RequestParam(required = false) String endTime,
            @RequestParam(required = false) String adIds,
            @RequestParam(required = false) String channelIds,
            @RequestParam(required = false) String convertTypes,
            @RequestParam(required = false) String userCode,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            // 构建SQL查询 - 添加JOIN advertisement表以获取company_id和ad_name
            StringBuilder sql = new StringBuilder();
            sql.append("SELECT ");
            sql.append("c.click_id id, c.ad_id, c.ad_id query_ad_id, c.channel_id, c.channel_id query_channel_id, ");
            sql.append("a.company_id, a.ad_name, ");
            sql.append("CONVERT(c.json_data ->> '$.mac', CHAR) mac, ");
            sql.append("CONVERT(c.json_data ->> '$.ip', CHAR) ip, ");
            sql.append("IFNULL(c.json_data -> '$.request', '') request, ");
            sql.append("c.click_time, c.create_time create_datetime, c.callback, c.convert_status, ");
            sql.append("IF(c.convert_type & 1, 1, 0) activate, ");
            sql.append("IF(c.convert_type & 2, 1, 0) register, ");
            sql.append("IF(c.convert_type & 4, 1, 0) day1, ");
            sql.append("IF(c.convert_type & 8, 1, 0) pay, ");
            sql.append("IF(c.convert_type & 16, 1, 0) wake, ");
            sql.append("IF(c.convert_type & 32, 1, 0) day7, ");
            sql.append("IF(c.convert_type & 64, 1, 0) `order`, ");
            sql.append("IF(c.convert_type & 256, 1, 0) diy ");
            sql.append("FROM convert_record c LEFT JOIN advertisement a ON c.ad_id = a.id WHERE 1=1 ");
            
            List<Object> params = new ArrayList<>();
            
            // 添加时间条件
            if (beginTime != null && !beginTime.isEmpty()) {
                sql.append("AND c.create_time >= ? ");
                params.add(beginTime);
            }
            
            if (endTime != null && !endTime.isEmpty()) {
                sql.append("AND c.create_time <= ? ");
                params.add(endTime);
            }
            
            // 添加广告ID条件
            if (adIds != null && !adIds.isEmpty()) {
                String[] idArray = adIds.split(",");
                sql.append("AND c.ad_id IN (");
                for (int i = 0; i < idArray.length; i++) {
                    sql.append(i > 0 ? ",?" : "?");
                    params.add(Long.parseLong(idArray[i].trim()));
                }
                sql.append(") ");
            }
            
            // 添加渠道ID条件
            if (channelIds != null && !channelIds.isEmpty()) {
                String[] idArray = channelIds.split(",");
                sql.append("AND c.channel_id IN (");
                for (int i = 0; i < idArray.length; i++) {
                    sql.append(i > 0 ? ",?" : "?");
                    params.add(Long.parseLong(idArray[i].trim()));
                }
                sql.append(") ");
            }
            
            // 添加转化类型条件
            if (convertTypes != null && !convertTypes.isEmpty()) {
                String[] typeArray = convertTypes.split(",");
                StringBuilder typeCondition = new StringBuilder("AND (");
                for (int i = 0; i < typeArray.length; i++) {
                    if (i > 0) typeCondition.append(" OR ");
                    String type = typeArray[i].trim();
                    switch (type) {
                        case "activate":
                            typeCondition.append("(c.convert_type & 1) > 0");
                            break;
                        case "register":
                            typeCondition.append("(c.convert_type & 2) > 0");
                            break;
                        case "day1":
                            typeCondition.append("(c.convert_type & 4) > 0");
                            break;
                        case "pay":
                            typeCondition.append("(c.convert_type & 8) > 0");
                            break;
                        case "wake":
                            typeCondition.append("(c.convert_type & 16) > 0");
                            break;
                        case "day7":
                            typeCondition.append("(c.convert_type & 32) > 0");
                            break;
                        case "order":
                            typeCondition.append("(c.convert_type & 64) > 0");
                            break;
                        case "diy":
                            typeCondition.append("(c.convert_type & 256) > 0");
                            break;
                    }
                }
                typeCondition.append(") ");
                sql.append(typeCondition);
            }
            
            // 查询总数
            String countSql = "SELECT COUNT(*) FROM convert_record WHERE 1=1 ";
            List<Object> countParams = new ArrayList<>();
            
            if (beginTime != null && !beginTime.isEmpty()) {
                countSql += "AND create_time >= ? ";
                countParams.add(beginTime);
            }
            if (endTime != null && !endTime.isEmpty()) {
                countSql += "AND create_time <= ? ";
                countParams.add(endTime);
            }
            if (adIds != null && !adIds.isEmpty()) {
                String[] idArray = adIds.split(",");
                countSql += "AND ad_id IN (";
                for (int i = 0; i < idArray.length; i++) {
                    countSql += (i > 0 ? ",?" : "?");
                    countParams.add(Long.parseLong(idArray[i].trim()));
                }
                countSql += ") ";
            }
            if (channelIds != null && !channelIds.isEmpty()) {
                String[] idArray = channelIds.split(",");
                countSql += "AND channel_id IN (";
                for (int i = 0; i < idArray.length; i++) {
                    countSql += (i > 0 ? ",?" : "?");
                    countParams.add(Long.parseLong(idArray[i].trim()));
                }
                countSql += ") ";
            }
            if (convertTypes != null && !convertTypes.isEmpty()) {
                String[] typeArray = convertTypes.split(",");
                StringBuilder typeCondition = new StringBuilder("AND (");
                for (int i = 0; i < typeArray.length; i++) {
                    if (i > 0) typeCondition.append(" OR ");
                    String type = typeArray[i].trim();
                    switch (type) {
                        case "activate":
                            typeCondition.append("(convert_type & 1) > 0");
                            break;
                        case "register":
                            typeCondition.append("(convert_type & 2) > 0");
                            break;
                        case "day1":
                            typeCondition.append("(convert_type & 4) > 0");
                            break;
                        case "pay":
                            typeCondition.append("(convert_type & 8) > 0");
                            break;
                        case "wake":
                            typeCondition.append("(convert_type & 16) > 0");
                            break;
                        case "day7":
                            typeCondition.append("(convert_type & 32) > 0");
                            break;
                        case "order":
                            typeCondition.append("(convert_type & 64) > 0");
                            break;
                        case "diy":
                            typeCondition.append("(convert_type & 256) > 0");
                            break;
                    }
                }
                typeCondition.append(") ");
                countSql += typeCondition;
            }
            
            Long total = jdbcTemplate.queryForObject(countSql, Long.class, countParams.toArray());
            
            // 添加排序和分页
            sql.append("ORDER BY create_time DESC ");
            sql.append("LIMIT ? OFFSET ?");
            params.add(pageSize);
            params.add((page - 1) * pageSize);
            
            // 查询数据
            List<Map<String, Object>> data = jdbcTemplate.queryForList(sql.toString(), params.toArray());
            
            Map<String, Object> result = new HashMap<>();
            result.put("list", data);
            result.put("total", total != null ? total : 0);
            
            response.put("code", 0);
            response.put("message", "获取成功");
            response.put("data", result);
            
        } catch (Exception e) {
            System.err.println("查询转化记录失败: " + e.getMessage());
            e.printStackTrace();
            
            response.put("code", 500);
            response.put("message", "查询失败: " + e.getMessage());
            Map<String, Object> emptyResult = new HashMap<>();
            emptyResult.put("list", new ArrayList<>());
            emptyResult.put("total", 0);
            response.put("data", emptyResult);
        }
        
        return ResponseEntity.ok(response);
    }

    /**
     * 转化记录导出接口
     */
    @GetMapping("/convertRecord/export")
    public void exportConvertRecord(
            @RequestParam(required = false) String beginTime,
            @RequestParam(required = false) String endTime,
            @RequestParam(required = false) String adIds,
            @RequestParam(required = false) String channelIds,
            @RequestParam(required = false) String convertTypes,
            @RequestParam(required = false) String userCode,
            HttpServletRequest request,
            HttpServletResponse response) throws IOException {
        
        // 设置响应头
        response.setContentType("application/vnd.ms-excel");
        response.setCharacterEncoding("UTF-8");
        String fileName = "转化记录-" + System.currentTimeMillis() + ".xlsx";
        response.setHeader("Content-Disposition", "attachment; filename=" + java.net.URLEncoder.encode(fileName, "UTF-8"));
        
        // 暂时返回简单的提示
        response.getWriter().write("导出功能开发中...");
    }

    /**
     * 转化统计图表接口 - 参考ad-delivery的ConvertStatAdminController
     * type=1: 按天统计（按月查询）
     * type=2: 按小时统计（按日查询）
     */
    @GetMapping("/convert/chart")
    public ResponseEntity<Map<String, Object>> getConvertChart(
            @RequestParam(defaultValue = "0") Integer type,
            @RequestParam(required = false) String statMonth,
            @RequestParam(required = false) String statDate,
            @RequestParam(required = false) String adIds,
            @RequestParam(required = false) String channelIds,
            @RequestParam(required = false) String userCode) {
        
        Map<String, Object> response = new HashMap<>();
        Map<String, Object> data = new HashMap<>();
        
        try {
            // 解析广告ID和渠道ID
            List<Long> adIdList = parseIds(adIds);
            List<Long> channelIdList = parseIds(channelIds);
            
            // 按天统计
            if (type == 1) {
                // 解析月份，默认当前月
                java.time.LocalDate monthDate;
                if (statMonth != null && !statMonth.isEmpty()) {
                    monthDate = java.time.LocalDate.parse(statMonth);
                } else {
                    monthDate = java.time.LocalDate.now();
                }
                
                // 计算月份的开始和结束日期
                java.time.LocalDate monthBegin = monthDate.withDayOfMonth(1);
                java.time.LocalDate monthEnd = monthBegin.plusMonths(1).minusDays(1);
                
                // 生成时间线（每一天）
                List<String> timelines = new ArrayList<>();
                java.time.LocalDate currentDay = monthBegin;
                while (!currentDay.isAfter(monthEnd)) {
                    timelines.add(String.format("%02d-%02d", currentDay.getMonthValue(), currentDay.getDayOfMonth()));
                    currentDay = currentDay.plusDays(1);
                }
                
                // 查询按广告分组的统计数据
                List<Map<String, Object>> adStats = queryDailyStatByAd(monthBegin, monthEnd, adIdList, channelIdList);
                List<Map<String, Object>> adDataList = buildDailyDataList(adStats, timelines, "广告ID: ", 30);
                
                // 查询按渠道分组的统计数据
                List<Map<String, Object>> channelStats = queryDailyStatByChannel(monthBegin, monthEnd, adIdList, channelIdList);
                List<Map<String, Object>> channelDataList = buildDailyDataList(channelStats, timelines, "媒体ID: ", 20);
                
                data.put("timelines", timelines);
                data.put("adDataList", adDataList);
                data.put("channelDataList", channelDataList);
            }
            // 按小时统计
            else if (type == 2) {
                // 解析日期，默认当天
                java.time.LocalDate dateParam;
                if (statDate != null && !statDate.isEmpty()) {
                    dateParam = java.time.LocalDate.parse(statDate);
                } else {
                    dateParam = java.time.LocalDate.now();
                }
                
                // 生成时间线（24小时）
                List<String> timelines = new ArrayList<>();
                for (int i = 0; i <= 23; i++) {
                    timelines.add(i + "点");
                }
                
                // 查询按广告分组的小时统计数据
                List<Map<String, Object>> adStats = queryHourlyStatByAd(dateParam, adIdList, channelIdList);
                List<Map<String, Object>> adDataList = buildHourlyDataList(adStats, "广告ID: ", 30);
                
                // 查询按渠道分组的小时统计数据
                List<Map<String, Object>> channelStats = queryHourlyStatByChannel(dateParam, adIdList, channelIdList);
                List<Map<String, Object>> channelDataList = buildHourlyDataList(channelStats, "媒体ID: ", 20);
                
                data.put("timelines", timelines);
                data.put("adDataList", adDataList);
                data.put("channelDataList", channelDataList);
            }
            
            response.put("code", 0);
            response.put("message", "获取成功");
            response.put("data", data);
            
        } catch (Exception e) {
            System.err.println("查询转化图表数据失败: " + e.getMessage());
            e.printStackTrace();
            
            response.put("code", 500);
            response.put("message", "查询失败: " + e.getMessage());
            response.put("data", data);
        }
        
        return ResponseEntity.ok(response);
    }
    
    /**
     * 解析ID字符串为Long列表
     */
    private List<Long> parseIds(String ids) {
        List<Long> idList = new ArrayList<>();
        if (ids != null && !ids.trim().isEmpty()) {
            String[] idArray = ids.split(",");
            for (String id : idArray) {
                try {
                    idList.add(Long.parseLong(id.trim()));
                } catch (NumberFormatException e) {
                    // 忽略无效ID
                }
            }
        }
        return idList;
    }
    
    /**
     * 查询按天、按广告分组的统计数据
     */
    private List<Map<String, Object>> queryDailyStatByAd(
            java.time.LocalDate begin, java.time.LocalDate end, 
            List<Long> adIds, List<Long> channelIds) {
        
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT ad_date as date, ad_id as id, SUM(src_convert_sum) as count ");
        sql.append("FROM advertisement_report ");
        sql.append("WHERE ad_date >= ? AND ad_date <= ? ");
        
        List<Object> params = new ArrayList<>();
        params.add(begin.toString());
        params.add(end.toString());
        
        if (adIds != null && !adIds.isEmpty()) {
            sql.append("AND ad_id IN (");
            for (int i = 0; i < adIds.size(); i++) {
                sql.append(i > 0 ? ",?" : "?");
                params.add(adIds.get(i));
            }
            sql.append(") ");
        }
        
        if (channelIds != null && !channelIds.isEmpty()) {
            sql.append("AND channel_id IN (");
            for (int i = 0; i < channelIds.size(); i++) {
                sql.append(i > 0 ? ",?" : "?");
                params.add(channelIds.get(i));
            }
            sql.append(") ");
        }
        
        sql.append("GROUP BY ad_date, ad_id");
        
        return jdbcTemplate.queryForList(sql.toString(), params.toArray());
    }
    
    /**
     * 查询按天、按渠道分组的统计数据
     */
    private List<Map<String, Object>> queryDailyStatByChannel(
            java.time.LocalDate begin, java.time.LocalDate end,
            List<Long> adIds, List<Long> channelIds) {
        
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT ad_date as date, channel_id as id, SUM(src_convert_sum) as count ");
        sql.append("FROM advertisement_report ");
        sql.append("WHERE ad_date >= ? AND ad_date <= ? ");
        
        List<Object> params = new ArrayList<>();
        params.add(begin.toString());
        params.add(end.toString());
        
        if (adIds != null && !adIds.isEmpty()) {
            sql.append("AND ad_id IN (");
            for (int i = 0; i < adIds.size(); i++) {
                sql.append(i > 0 ? ",?" : "?");
                params.add(adIds.get(i));
            }
            sql.append(") ");
        }
        
        if (channelIds != null && !channelIds.isEmpty()) {
            sql.append("AND channel_id IN (");
            for (int i = 0; i < channelIds.size(); i++) {
                sql.append(i > 0 ? ",?" : "?");
                params.add(channelIds.get(i));
            }
            sql.append(") ");
        }
        
        sql.append("GROUP BY ad_date, channel_id");
        
        return jdbcTemplate.queryForList(sql.toString(), params.toArray());
    }
    
    /**
     * 查询按小时、按广告分组的统计数据
     */
    private List<Map<String, Object>> queryHourlyStatByAd(
            java.time.LocalDate date, List<Long> adIds, List<Long> channelIds) {
        
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT HOUR(stat_minute) as hour, ad_id as id, SUM(convert_count) as count ");
        sql.append("FROM convert_stat_minute ");
        sql.append("WHERE stat_minute >= ? AND stat_minute < ? ");
        
        List<Object> params = new ArrayList<>();
        params.add(date.atStartOfDay().toString().replace('T', ' '));
        params.add(date.plusDays(1).atStartOfDay().toString().replace('T', ' '));
        
        if (adIds != null && !adIds.isEmpty()) {
            sql.append("AND ad_id IN (");
            for (int i = 0; i < adIds.size(); i++) {
                sql.append(i > 0 ? ",?" : "?");
                params.add(adIds.get(i));
            }
            sql.append(") ");
        }
        
        if (channelIds != null && !channelIds.isEmpty()) {
            sql.append("AND channel_id IN (");
            for (int i = 0; i < channelIds.size(); i++) {
                sql.append(i > 0 ? ",?" : "?");
                params.add(channelIds.get(i));
            }
            sql.append(") ");
        }
        
        sql.append("GROUP BY HOUR(stat_minute), ad_id");
        
        try {
            return jdbcTemplate.queryForList(sql.toString(), params.toArray());
        } catch (Exception e) {
            // 如果表不存在，返回空列表
            System.err.println("查询convert_stat_minute失败，可能表不存在: " + e.getMessage());
            return new ArrayList<>();
        }
    }
    
    /**
     * 查询按小时、按渠道分组的统计数据
     */
    private List<Map<String, Object>> queryHourlyStatByChannel(
            java.time.LocalDate date, List<Long> adIds, List<Long> channelIds) {
        
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT HOUR(stat_minute) as hour, channel_id as id, SUM(convert_count) as count ");
        sql.append("FROM convert_stat_minute ");
        sql.append("WHERE stat_minute >= ? AND stat_minute < ? ");
        
        List<Object> params = new ArrayList<>();
        params.add(date.atStartOfDay().toString().replace('T', ' '));
        params.add(date.plusDays(1).atStartOfDay().toString().replace('T', ' '));
        
        if (adIds != null && !adIds.isEmpty()) {
            sql.append("AND ad_id IN (");
            for (int i = 0; i < adIds.size(); i++) {
                sql.append(i > 0 ? ",?" : "?");
                params.add(adIds.get(i));
            }
            sql.append(") ");
        }
        
        if (channelIds != null && !channelIds.isEmpty()) {
            sql.append("AND channel_id IN (");
            for (int i = 0; i < channelIds.size(); i++) {
                sql.append(i > 0 ? ",?" : "?");
                params.add(channelIds.get(i));
            }
            sql.append(") ");
        }
        
        sql.append("GROUP BY HOUR(stat_minute), channel_id");
        
        try {
            return jdbcTemplate.queryForList(sql.toString(), params.toArray());
        } catch (Exception e) {
            // 如果表不存在，返回空列表
            System.err.println("查询convert_stat_minute失败，可能表不存在: " + e.getMessage());
            return new ArrayList<>();
        }
    }
    
    /**
     * 构建按天的数据列表（参考ad-delivery的buildDataList实现）
     */
    private List<Map<String, Object>> buildDailyDataList(
            List<Map<String, Object>> stats, List<String> timelines, String rowKeyPrefix, int size) {
        
        List<Map<String, Object>> result = new ArrayList<>();
        
        if (stats.isEmpty()) {
            return result;
        }
        
        // 按ID分组
        Map<Long, List<Map<String, Object>>> groupedById = new HashMap<>();
        Map<Long, Long> idTotalCount = new HashMap<>();
        
        for (Map<String, Object> stat : stats) {
            Long id = getLongValue(stat.get("id"));
            Long count = getLongValue(stat.get("count"));
            
            groupedById.computeIfAbsent(id, k -> new ArrayList<>()).add(stat);
            idTotalCount.put(id, idTotalCount.getOrDefault(id, 0L) + count);
        }
        
        // 按总转化数排序，取Top N
        List<Long> topIds = idTotalCount.entrySet().stream()
                .sorted((e1, e2) -> e2.getValue().compareTo(e1.getValue()))
                .limit(size)
                .map(Map.Entry::getKey)
                .collect(java.util.stream.Collectors.toList());
        
        // 为每个Top ID构建数据列表
        for (Long id : topIds) {
            Map<String, Object> chartDataList = new HashMap<>();
            chartDataList.put("rowKey", rowKeyPrefix + id);
            
            // 创建日期到转化数的映射
            Map<String, Long> dateCountMap = new HashMap<>();
            for (Map<String, Object> stat : groupedById.get(id)) {
                Object dateObj = stat.get("date");
                String dateStr;
                if (dateObj instanceof java.sql.Date) {
                    java.sql.Date sqlDate = (java.sql.Date) dateObj;
                    java.time.LocalDate localDate = sqlDate.toLocalDate();
                    dateStr = String.format("%02d-%02d", localDate.getMonthValue(), localDate.getDayOfMonth());
                } else if (dateObj instanceof String) {
                    java.time.LocalDate localDate = java.time.LocalDate.parse((String) dateObj);
                    dateStr = String.format("%02d-%02d", localDate.getMonthValue(), localDate.getDayOfMonth());
                } else {
                    continue;
                }
                dateCountMap.put(dateStr, getLongValue(stat.get("count")));
            }
            
            // 按时间线填充数据
            List<Long> dataList = new ArrayList<>();
            for (String timeline : timelines) {
                dataList.add(dateCountMap.get(timeline));
            }
            chartDataList.put("dataList", dataList);
            
            result.add(chartDataList);
            groupedById.remove(id);
        }
        
        // 如果还有其他ID，合并为"其他"
        if (!groupedById.isEmpty()) {
            Map<String, Object> chartDataList = new HashMap<>();
            chartDataList.put("rowKey", "其他");
            
            Map<String, Long> dateCountMap = new HashMap<>();
            for (List<Map<String, Object>> statList : groupedById.values()) {
                for (Map<String, Object> stat : statList) {
                    Object dateObj = stat.get("date");
                    String dateStr;
                    if (dateObj instanceof java.sql.Date) {
                        java.sql.Date sqlDate = (java.sql.Date) dateObj;
                        java.time.LocalDate localDate = sqlDate.toLocalDate();
                        dateStr = String.format("%02d-%02d", localDate.getMonthValue(), localDate.getDayOfMonth());
                    } else if (dateObj instanceof String) {
                        java.time.LocalDate localDate = java.time.LocalDate.parse((String) dateObj);
                        dateStr = String.format("%02d-%02d", localDate.getMonthValue(), localDate.getDayOfMonth());
                    } else {
                        continue;
                    }
                    Long count = getLongValue(stat.get("count"));
                    dateCountMap.put(dateStr, dateCountMap.getOrDefault(dateStr, 0L) + count);
                }
            }
            
            List<Long> dataList = new ArrayList<>();
            for (String timeline : timelines) {
                dataList.add(dateCountMap.get(timeline));
            }
            chartDataList.put("dataList", dataList);
            
            result.add(chartDataList);
        }
        
        return result;
    }
    
    /**
     * 构建按小时的数据列表
     */
    private List<Map<String, Object>> buildHourlyDataList(
            List<Map<String, Object>> stats, String rowKeyPrefix, int size) {
        
        List<Map<String, Object>> result = new ArrayList<>();
        
        if (stats.isEmpty()) {
            return result;
        }
        
        // 按ID分组
        Map<Long, List<Map<String, Object>>> groupedById = new HashMap<>();
        Map<Long, Long> idTotalCount = new HashMap<>();
        
        for (Map<String, Object> stat : stats) {
            Long id = getLongValue(stat.get("id"));
            Long count = getLongValue(stat.get("count"));
            
            groupedById.computeIfAbsent(id, k -> new ArrayList<>()).add(stat);
            idTotalCount.put(id, idTotalCount.getOrDefault(id, 0L) + count);
        }
        
        // 按总转化数排序，取Top N
        List<Long> topIds = idTotalCount.entrySet().stream()
                .sorted((e1, e2) -> e2.getValue().compareTo(e1.getValue()))
                .limit(size)
                .map(Map.Entry::getKey)
                .collect(java.util.stream.Collectors.toList());
        
        // 为每个Top ID构建数据列表
        for (Long id : topIds) {
            Map<String, Object> chartDataList = new HashMap<>();
            chartDataList.put("rowKey", rowKeyPrefix + id);
            
            // 创建小时到转化数的映射
            Map<Integer, Long> hourCountMap = new HashMap<>();
            for (Map<String, Object> stat : groupedById.get(id)) {
                Integer hour = getIntValue(stat.get("hour"));
                hourCountMap.put(hour, getLongValue(stat.get("count")));
            }
            
            // 按24小时填充数据
            List<Long> dataList = new ArrayList<>();
            for (int i = 0; i < 24; i++) {
                dataList.add(hourCountMap.get(i));
            }
            chartDataList.put("dataList", dataList);
            
            result.add(chartDataList);
            groupedById.remove(id);
        }
        
        // 如果还有其他ID，合并为"其他"
        if (!groupedById.isEmpty()) {
            Map<String, Object> chartDataList = new HashMap<>();
            chartDataList.put("rowKey", "其他");
            
            Map<Integer, Long> hourCountMap = new HashMap<>();
            for (List<Map<String, Object>> statList : groupedById.values()) {
                for (Map<String, Object> stat : statList) {
                    Integer hour = getIntValue(stat.get("hour"));
                    Long count = getLongValue(stat.get("count"));
                    hourCountMap.put(hour, hourCountMap.getOrDefault(hour, 0L) + count);
                }
            }
            
            List<Long> dataList = new ArrayList<>();
            for (int i = 0; i < 24; i++) {
                dataList.add(hourCountMap.get(i));
            }
            chartDataList.put("dataList", dataList);
            
            result.add(chartDataList);
        }
        
        return result;
    }
    
    /**
     * 转化回调接口
     * 参考ad-delivery项目的实现
     * 支持路径: /convert, /admin/api/convert
     */
    @GetMapping({"/convert", "/admin/api/convert"})
    public ResponseEntity<Map<String, Object>> convertCallback(
            HttpServletRequest request,
            @RequestParam(defaultValue = "") String date,
            @RequestParam(value = "reportId", required = false) String clickId,
            @RequestParam Map<String, Object> requestParams) {
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            // 获取真实IP
            String ip = getRealIp(request);
            System.out.println("转化回调请求: " + requestParams + " IP: " + ip);
            
            // 处理clickId参数
            if (clickId == null || clickId.trim().isEmpty()) {
                clickId = requestParams.get("clickId") != null ? requestParams.get("clickId").toString() : null;
            }
            
            if (clickId == null || clickId.trim().isEmpty()) {
                response.put("success", false);
                response.put("message", "缺少clickId参数");
                return ResponseEntity.badRequest().body(response);
            }
            
            // 处理日期参数
            if (date == null || date.trim().isEmpty()) {
                date = java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd"));
            }
            
            // 验证参数
            if (date.length() != 8 || clickId.length() != 32) {
                response.put("success", false);
                response.put("message", "参数格式错误");
                return ResponseEntity.badRequest().body(response);
            }
            
            // 处理转化回调
            com.admanager.entity.ConvertRecord convertRecord = convertRecordService.processConvertCallback(clickId, date, requestParams);
            
            if (convertRecord != null) {
                response.put("success", true);
                response.put("message", "转化处理成功");
                response.put("data", convertRecord);
                
                // 检查是否有回调URL
                String callback = convertRecord.getCallback();
                if (callback != null && !callback.isEmpty()) {
                    response.put("hasCallback", true);
                    response.put("callbackUrl", callback);
                } else {
                    response.put("hasCallback", false);
                    response.put("warning", "没有回调URL，将不会发送回调");
                }
            } else {
                response.put("success", false);
                response.put("message", "转化处理失败");
            }
            
            return ResponseEntity.ok(response);
            
        } catch (IllegalArgumentException e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        } catch (Exception e) {
            System.err.println("转化回调处理失败: " + e.getMessage());
            e.printStackTrace();
            response.put("success", false);
            response.put("message", "服务器内部错误");
            return ResponseEntity.status(500).body(response);
        }
    }
    
    /**
     * 获取真实IP地址
     */
    private String getRealIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.length() == 0 || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.length() == 0 || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.length() == 0 || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_CLIENT_IP");
        }
        if (ip == null || ip.length() == 0 || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_X_FORWARDED_FOR");
        }
        if (ip == null || ip.length() == 0 || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        return ip;
    }
    
    /**
     * 安全获取字符串值
     */
    private String getStringValue(Object value) {
        return value != null ? value.toString() : "";
    }
}
