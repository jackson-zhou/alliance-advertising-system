package com.admanager.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import org.springframework.web.util.UriComponents;
import org.springframework.web.util.UriComponentsBuilder;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import com.admanager.entity.User;
import com.admanager.entity.Notes;
import com.admanager.repository.NotesRepository;
import com.admanager.service.AdPromotionValidationService;
import com.admanager.service.AdPromotionValidationService.ValidationResult;
import com.admanager.service.AdPromotionValidationService.ValidationError;
import java.time.LocalDateTime;

/**
 * 广告投放管理控制器
 * 专门处理广告投放相关的页面路由和API
 */
@Controller
@RequestMapping("/ad-promotion")
public class AdPromotionController {

    private final JdbcTemplate adsJdbcTemplate;
    private final JdbcTemplate admanagerJdbcTemplate;
    private final AdPromotionValidationService validationService;
    
    @Autowired
    private NotesRepository notesRepository;
    
    // 常量定义
    // 旧常量保留时会触发未使用告警，现统一移除未用常量
    
    // 参数模式匹配
    private static final Pattern PARAM_PATTERN = Pattern.compile("^\\{.+}$");
    
    // 系统配置
    private static final String SCHEME = "https";
    private static final String DOMAIN = System.getProperty("ad.domain", "localhost");

    public AdPromotionController(@Qualifier("adsJdbcTemplate") JdbcTemplate adsJdbcTemplate,
                                  @Qualifier("admanagerJdbcTemplate") JdbcTemplate admanagerJdbcTemplate,
                                  AdPromotionValidationService validationService) {
        this.adsJdbcTemplate = adsJdbcTemplate;
        this.admanagerJdbcTemplate = admanagerJdbcTemplate;
        this.validationService = validationService;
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
            List<Integer> adIds = adsJdbcTemplate.queryForList(authSql, Integer.class, userCode);
            
            return adIds.isEmpty() ? null : adIds; // 如果为空，返回null表示无权限
        } catch (Exception e) {
            System.err.println("获取授权广告ID失败: " + e.getMessage());
            return null;
        }
    }
    
    /**
     * 为广告名多关键词搜索构建SQL条件和参数（支持自定义表别名）
     * 支持空格分隔（OR）和+号分隔（AND）的多个关键词
     * @param adName 广告名搜索关键词（可能包含多个空格分隔的关键词，或+号分隔的关键词）
     * @param sql 用于追加SQL条件的StringBuilder
     * @param params 用于添加参数的List
     * @param tableAlias 表别名（默认为"a"）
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
                        sql.append(" AND ").append(fieldName).append(" LIKE ?");
                        params.add("%" + validAndKeywords.get(0) + "%");
                    } else {
                        // 多个AND关键词
                        sql.append(" AND (");
                        for (int i = 0; i < validAndKeywords.size(); i++) {
                            if (i > 0) {
                                sql.append(" AND ");
                            }
                            sql.append(fieldName).append(" LIKE ?");
                            params.add("%" + validAndKeywords.get(i) + "%");
                        }
                        sql.append(")");
                    }
                } else {
                    // 单个关键词
                    sql.append(" AND ").append(fieldName).append(" LIKE ?");
                    params.add("%" + group + "%");
                }
            } else {
                // 多个组，组之间用OR连接
                sql.append(" AND (");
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
            
            if (validKeywords.isEmpty()) {
                return;
            }
            
            // 如果只有一个关键词，使用单个LIKE（保持向后兼容）
            if (validKeywords.size() == 1) {
                sql.append(" AND ").append(fieldName).append(" LIKE ?");
                params.add("%" + validKeywords.get(0) + "%");
            } else {
                // 多个关键词，使用OR连接
                sql.append(" AND (");
                for (int i = 0; i < validKeywords.size(); i++) {
                    if (i > 0) {
                        sql.append(" OR ");
                    }
                    sql.append(fieldName).append(" LIKE ?");
                    params.add("%" + validKeywords.get(i) + "%");
                }
                sql.append(")");
            }
        }
    }

    // 旧的模板页面路由已迁移至前端 SPA，此处不再提供页面映射。

    /**
     * 获取广告投放列表数据 - API接口
     */
    @GetMapping("/api/list")
    @ResponseBody
    public Map<String, Object> listPromotionApi(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "rows", defaultValue = "20") int rows,
            @RequestParam(value = "sort", required = false) String sort,
            @RequestParam(value = "order", defaultValue = "desc") String order,
            @RequestParam(value = "adId", required = false) Long adId,
            @RequestParam(value = "adName", required = false) String adName,
            @RequestParam(value = "channelId", required = false) Long channelId,
            @RequestParam(value = "companyId", required = false) Long companyId,
            @RequestParam(value = "status", required = false) Short status,
            @RequestParam(value = "traceType", required = false) String traceType,
            @RequestParam(value = "settleType", required = false) String settleType,
            @RequestParam(value = "traceUrl", required = false) String traceUrl,
            @RequestParam(value = "remark", required = false) String remark,
            @RequestParam(value = "secretKey", required = false) String secretKey,
            @RequestParam(value = "beginTime", required = false) String beginTime,
            @RequestParam(value = "endTime", required = false) String endTime,
            @RequestParam(value = "editBeginTime", required = false) String editBeginTime,
            @RequestParam(value = "editEndTime", required = false) String editEndTime,
            HttpServletRequest request
    ) {

        int offset = (page - 1) * rows;
        String orderBy = (sort != null && !sort.trim().isEmpty()) ? sort : "p.ad_id";
        if (!order.equalsIgnoreCase("asc")) order = "desc";

        try {
            // 构建基础查询 - 使用新的查询结构
            StringBuilder where = new StringBuilder(" WHERE p.status = 1 ");
            List<Object> args = new ArrayList<>();

            // 检查是否为report角色，如果是，只显示授权的广告
            List<Integer> authorizedAdIds = getAuthorizedAdIds(request);
            if (authorizedAdIds != null) {
                // 如果授权的广告ID列表为空，返回空结果
                if (authorizedAdIds.isEmpty()) {
                    Map<String, Object> result = new HashMap<>();
                    result.put("code", 0);
                    result.put("message", "success");
                    result.put("data", new ArrayList<>());
                    result.put("total", 0);
                    result.put("page", page);
                    result.put("rows", rows);
                    return result;
                }
                // 添加授权广告ID过滤条件
                where.append(" AND p.ad_id IN (");
                for (int i = 0; i < authorizedAdIds.size(); i++) {
                    if (i > 0) where.append(",");
                    where.append("?");
                    args.add(authorizedAdIds.get(i));
                }
                where.append(")");
            }
            
            // 添加筛选条件
            if (adId != null) { where.append(" AND p.ad_id = ?"); args.add(adId); }
            appendAdNameCondition(adName, where, args, "a");
            if (channelId != null) { where.append(" AND p.channel_id = ?"); args.add(channelId); }
            if (companyId != null) { where.append(" AND a.company_id = ?"); args.add(companyId); }
            if (status != null) { where.append(" AND p.promote_status = ?"); args.add(status); }
            if (traceType != null && !traceType.isEmpty()) { where.append(" AND a.settle_type = ?"); args.add(traceType); }
            if (settleType != null && !settleType.isEmpty()) { where.append(" AND a.settle_type = ?"); args.add(settleType); }
            if (traceUrl != null && !traceUrl.isEmpty()) { where.append(" AND a.trace_url LIKE ?"); args.add("%" + traceUrl + "%"); }
            if (remark != null && !remark.isEmpty()) { where.append(" AND a.json_data LIKE ?"); args.add("%" + remark + "%"); }
            if (secretKey != null && !secretKey.isEmpty()) { where.append(" AND p.secret_key LIKE ?"); args.add("%" + secretKey + "%"); }

            // 构建完整查询语句 - 包含广告主和媒体名称
            String baseFrom = "FROM promote_record p " +
                    "LEFT JOIN advertisement a ON p.ad_id = a.id " +
                    "LEFT JOIN company c ON a.company_id = c.id " +
                    "LEFT JOIN channel ch ON p.channel_id = ch.id";
            String baseSelect = "SELECT p.ad_id, a.ad_name, " +
                    "CONCAT(COALESCE(a.company_id, ''), '-', COALESCE(c.company_name, '')) company_name, " +
                    "CONCAT(COALESCE(p.channel_id, ''), '-', COALESCE(ch.channel_name, '')) channel_name, " +
                    "a.company_id, p.channel_id, " +
                    "p.deduct_rate, p.promote_status status, p.secret_key, a.preview_url, " +
                    "p.click_day_limit, p.convert_day_limit, p.convert_limit, p.in_price, p.out_price, p.income, " +
                    "a.mock_convert, a.mock_type, p.click_minute_limit, p.click_hour_limit, IFNULL(JSON_EXTRACT(a.json_data, '$.randomExpose'), 0) randomExpose, " +
                    "a.trace_url, a.expose_url, a.rta_url, a.settle_type, a.pkg_name, a.deep_link, " +
                    "p.trace_url gen_trace_url, p.expose_url gen_expose_url, " +
                    "IFNULL(JSON_EXTRACT(a.json_data, '$.remark'), '') remark, " +
                    "p.creator, p.create_time, p.editor, p.edit_time ";

            String countSql = "SELECT COUNT(*) " + baseFrom + where;
            Long total = adsJdbcTemplate.queryForObject(countSql, Long.class, args.toArray());

            String selectSql = baseSelect + baseFrom + where + " ORDER BY " + orderBy + " " + order + " LIMIT ? OFFSET ?";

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
            return result;
        }
    }

    /**
     * 编辑广告投放
     */
    @PostMapping("/api/edit")
    @ResponseBody
    @Transactional
    public Map<String, Object> editPromotion(
            @RequestParam(required = false) String id,
            @RequestParam(required = false) String ad_id,
            @RequestParam(required = false) String ad_name,
            @RequestParam(required = false) String company_id,
            @RequestParam(required = false) String channel_id,
            @RequestParam(required = false) String settle_type,
            @RequestParam(required = false) String trace_url,
            @RequestParam(required = false) String expose_url,
            @RequestParam(required = false) String rta_url,
            @RequestParam(required = false) String deep_link,
            @RequestParam(required = false) String mock_convert,
            @RequestParam(required = false) String mock_type,
            @RequestParam(required = false) String deduct_rate,
            @RequestParam(required = false) String preview_url,
            @RequestParam(required = false) String secret_key,
            @RequestParam(required = false) String pkg_name,
            @RequestParam(required = false) String click_minute_limit,
            @RequestParam(required = false) String click_hour_limit,
            @RequestParam(required = false) String click_day_limit,
            @RequestParam(required = false) String convert_day_limit,
            @RequestParam(required = false) String out_price,
            @RequestParam(required = false) String income,
            @RequestParam(required = false) String convert_limit,
            @RequestParam(required = false) String gen_trace_url,
            @RequestParam(required = false) String gen_expose_url) {
        
        Map<String, Object> result = new HashMap<>();
        
        System.out.println("=== 编辑广告投放请求 ===");
        System.out.println("id=" + id + ", ad_id=" + ad_id);
        System.out.println("company_id=" + company_id + ", channel_id=" + channel_id);
        
        try {
            // 执行校验
            Long companyId = null;
            Long channelId = null;
            
            if (company_id != null && !company_id.trim().isEmpty()) {
                try {
                    companyId = Long.parseLong(company_id.trim());
                } catch (NumberFormatException e) {
                    // 忽略解析错误
                }
            }
            
            if (channel_id != null && !channel_id.trim().isEmpty()) {
                try {
                    channelId = Long.parseLong(channel_id.trim());
                } catch (NumberFormatException e) {
                    // 忽略解析错误
                }
            }
            
            ValidationResult validationResult = validationService.validate(
                    companyId, channelId, trace_url, expose_url, deep_link);
            
            if (!validationResult.isValid()) {
                result.put("code", -1);
                result.put("message", "校验失败");
                List<Map<String, Object>> errors = new ArrayList<>();
                for (ValidationError error : validationResult.getErrors()) {
                    Map<String, Object> errorMap = new HashMap<>();
                    errorMap.put("field", error.getField());
                    errorMap.put("paramName", error.getParamName());
                    errorMap.put("expectedValue", error.getExpectedValue());
                    errorMap.put("actualValue", error.getActualValue());
                    errorMap.put("errorMessage", error.getErrorMessage());
                    errorMap.put("errorPosition", error.getErrorPosition());
                    errors.add(errorMap);
                }
                result.put("errors", errors);
                return result;
            }
            // 可选：更新 advertisement 表（当提供了 ad_id 时）
            String adSql = "UPDATE advertisement SET " +
                    "company_id = ?, " +
                    "ad_name = ?, " +
                    "preview_url = TRIM(?), " +
                    "trace_url = TRIM(?), " +
                    "expose_url = TRIM(?), " +
                    "rta_url = TRIM(?), " +
                    "deep_link = TRIM(?), " +
                    "mock_convert = TRIM(?), " +
                    "mock_type = ?, " +
                    "pkg_name = TRIM(?), " +
                    "settle_type = ?, " +
                    "editor = 'admin', " +
                    "edit_time = NOW() " +
                    "WHERE id = ?";
            
            List<Object> adParams = new ArrayList<>();
            adParams.add(company_id != null ? Integer.parseInt(company_id.trim()) : null);
            adParams.add(ad_name != null ? ad_name.trim() : null);
            adParams.add(preview_url != null ? preview_url.trim() : "");
            adParams.add(trace_url != null ? trace_url.trim() : "");
            adParams.add(expose_url != null ? expose_url.trim() : "");
            adParams.add(rta_url != null ? rta_url.trim() : "");
            adParams.add(deep_link != null ? deep_link.trim() : "");
            adParams.add(mock_convert != null ? mock_convert.trim() : "");
            adParams.add(mock_type != null ? Integer.parseInt(mock_type.trim()) : null);
            adParams.add(pkg_name != null ? pkg_name.trim() : "");
            adParams.add(settle_type != null ? Integer.parseInt(settle_type.trim()) : null);
            if (ad_id != null && !ad_id.trim().isEmpty()) {
                adParams.add(Integer.parseInt(ad_id.trim()));
                System.out.println("Advertisement SQL: " + adSql);
                System.out.println("Advertisement Params: " + adParams);
                int adUpdatedRows = adsJdbcTemplate.update(adSql, adParams.toArray());
                System.out.println("Advertisement updated rows: " + adUpdatedRows);
            }
            int adUpdatedRows = 0; // 广告更新非必需
            
            // 更新 promote_record 表（更新该广告的所有投放记录）
            String prSql = "UPDATE promote_record SET " +
                    "channel_id = ?, " +
                    "ad_creator = (SELECT creator FROM company WHERE id = ?), " +
                    "channel_creator = (SELECT creator FROM channel WHERE id = ?), " +
                    "promote_status = 1, " +
                    "deduct_rate = CASE " +
                    "WHEN ? IS NULL OR ? = '' THEN 0 " +
                    "WHEN CAST(? AS SIGNED) < 0 THEN 0 " +
                    "WHEN CAST(? AS SIGNED) > 100 THEN 100 " +
                    "ELSE CAST(? AS SIGNED) END, " +
                    "trace_url = ?, " +
                    "expose_url = ?, " +
                    "secret_key = TRIM(?), " +
                    "click_minute_limit = ?, " +
                    "click_hour_limit = ?, " +
                    "click_day_limit = ?, " +
                    "convert_day_limit = ?, " +
                    "editor = 'admin', " +
                    "edit_time = NOW(), " +
                    "out_price = ?, " +
                    "income = ?, " +
                    "convert_limit = ? " +
                    "WHERE ad_id = ? AND status = 1";
            
            List<Object> prParams = new ArrayList<>();
            prParams.add(channel_id != null ? Integer.parseInt(channel_id.trim()) : null);
            prParams.add(company_id != null ? Integer.parseInt(company_id.trim()) : null);
            prParams.add(channel_id != null ? Integer.parseInt(channel_id.trim()) : null);
            
            // 扣量比例参数（6个参数）
            String deductRateValue = deduct_rate != null ? deduct_rate.trim() : "";
            prParams.add(deductRateValue); // IS NULL 检查
            prParams.add(deductRateValue); // = '' 检查
            prParams.add(deductRateValue); // < 0 检查
            prParams.add(deductRateValue); // > 100 检查
            prParams.add(deductRateValue); // ELSE 值
            
            // 媒体链接参数
            prParams.add(gen_trace_url != null ? gen_trace_url.trim() : "");
            prParams.add(gen_expose_url != null ? gen_expose_url.trim() : "");
            
            prParams.add(secret_key != null ? secret_key.trim() : "");
            prParams.add(click_minute_limit != null ? Integer.parseInt(click_minute_limit.trim()) : null);
            prParams.add(click_hour_limit != null ? Integer.parseInt(click_hour_limit.trim()) : null);
            prParams.add(click_day_limit != null ? Integer.parseInt(click_day_limit.trim()) : null);
            prParams.add(convert_day_limit != null ? Integer.parseInt(convert_day_limit.trim()) : null);
            prParams.add(out_price != null ? Double.parseDouble(out_price.trim()) : null);
            prParams.add(income != null ? Double.parseDouble(income.trim()) : null);
            prParams.add(convert_limit != null ? Integer.parseInt(convert_limit.trim()) : null);
            // 使用 ad_id 更新所有投放记录
            if (ad_id != null && !ad_id.trim().isEmpty()) {
                prParams.add(Integer.parseInt(ad_id.trim()));
            } else {
                result.put("code", -1);
                result.put("message", "ad_id 不能为空");
                return result;
            }
            
            System.out.println("PromoteRecord SQL: " + prSql);
            System.out.println("PromoteRecord Params: " + prParams);
            
            int prUpdatedRows = adsJdbcTemplate.update(prSql, prParams.toArray());
            System.out.println("PromoteRecord updated rows: " + prUpdatedRows);
            
            if (adUpdatedRows > 0 || prUpdatedRows > 0) {
                result.put("code", 0);
                result.put("message", "更新成功");
            } else {
                result.put("code", 1);
                result.put("message", "未找到要更新的记录");
            }
            
        } catch (Exception e) {
            e.printStackTrace();
            result.put("code", 1);
            result.put("message", "更新失败: " + e.getMessage());
        }
        
        return result;
    }

    /**
     * 新增广告投放
     */
    @PostMapping("/api/add")
    @ResponseBody
    public Map<String, Object> addPromotion(
            @RequestParam(required = false) String ad_name,
            @RequestParam(required = false) String company_id,
            @RequestParam(required = false) String channel_id,
            @RequestParam(required = false) String settle_type,
            @RequestParam(required = false) String deduct_rate,
            @RequestParam(required = false) String mock_convert,
            @RequestParam(required = false) String mock_type,
            @RequestParam(required = false) String in_price,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String trace_type,
            @RequestParam(required = false) String click_minute_limit,
            @RequestParam(required = false) String click_hour_limit,
            @RequestParam(required = false) String click_day_limit,
            @RequestParam(required = false) String convert_day_limit,
            @RequestParam(required = false) String out_price,
            @RequestParam(required = false) String income,
            @RequestParam(required = false) String convert_limit,
            @RequestParam(required = false) String pkg_name,
            @RequestParam(required = false) String trace_url,
            @RequestParam(required = false) String expose_url,
            @RequestParam(required = false) String rta_url,
            @RequestParam(required = false) String gen_trace_url,
            @RequestParam(required = false) String gen_expose_url,
            @RequestParam(required = false) String json_data,
            @RequestParam(required = false) String secret_key,
            @RequestParam(required = false) String preview_url,
            @RequestParam(required = false) String deep_link,
            HttpServletRequest request) {

        Map<String, Object> result = new HashMap<>();
        try {
            // 执行校验
            Long companyId = null;
            Long channelId = null;
            
            if (company_id != null && !company_id.trim().isEmpty()) {
                try {
                    companyId = Long.parseLong(company_id.trim());
                } catch (NumberFormatException e) {
                    // 忽略解析错误
                }
            }
            
            if (channel_id != null && !channel_id.trim().isEmpty()) {
                try {
                    channelId = Long.parseLong(channel_id.trim());
                } catch (NumberFormatException e) {
                    // 忽略解析错误
                }
            }
            
            ValidationResult validationResult = validationService.validate(
                    companyId, channelId, trace_url, expose_url, deep_link);
            
            if (!validationResult.isValid()) {
                result.put("code", -1);
                result.put("message", "校验失败");
                List<Map<String, Object>> errors = new ArrayList<>();
                for (ValidationError error : validationResult.getErrors()) {
                    Map<String, Object> errorMap = new HashMap<>();
                    errorMap.put("field", error.getField());
                    errorMap.put("paramName", error.getParamName());
                    errorMap.put("expectedValue", error.getExpectedValue());
                    errorMap.put("actualValue", error.getActualValue());
                    errorMap.put("errorMessage", error.getErrorMessage());
                    errorMap.put("errorPosition", error.getErrorPosition());
                    errors.add(errorMap);
                }
                result.put("errors", errors);
                return result;
            }
            
            // 1) 插入 advertisement，获取 ad_id
            org.springframework.jdbc.support.KeyHolder adKeyHolder = new org.springframework.jdbc.support.GeneratedKeyHolder();
            String insertAdSql = "INSERT INTO advertisement (ad_name, company_id, trace_status, trace_type, preview_url, trace_url, expose_url, deep_link, pkg_name, settle_type, mock_convert, mock_type, creator, create_time, editor, edit_time) " +
                    "VALUES (?, ?, 1, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'system', NOW(), 'system', NOW())";

            adsJdbcTemplate.update(connection -> {
                java.sql.PreparedStatement ps = connection.prepareStatement(insertAdSql, new String[]{"id"});
                ps.setString(1, ad_name);
                if (company_id != null && !company_id.trim().isEmpty()) {
                    ps.setInt(2, Integer.parseInt(company_id.trim()));
                } else {
                    ps.setNull(2, java.sql.Types.INTEGER);
                }
                // trace_type，若未传则采用默认 async
                ps.setString(3, (trace_type != null && !trace_type.trim().isEmpty()) ? trace_type.trim() : "async");
                ps.setString(4, preview_url != null ? preview_url : "");
                ps.setString(5, trace_url != null ? trace_url : "");
                ps.setString(6, expose_url != null ? expose_url : "");
                ps.setString(7, deep_link != null ? deep_link : "");
                ps.setString(8, pkg_name != null ? pkg_name : "");
                ps.setObject(9, (settle_type != null && !settle_type.trim().isEmpty()) ? Integer.parseInt(settle_type.trim()) : null);
                ps.setObject(10, (mock_convert != null && !mock_convert.trim().isEmpty()) ? Double.parseDouble(mock_convert.trim()) : null);
                ps.setObject(11, (mock_type != null && !mock_type.trim().isEmpty()) ? Integer.parseInt(mock_type.trim()) : null);
                return ps;
            }, adKeyHolder);

            Number adIdNum = adKeyHolder.getKey();
            if (adIdNum == null) {
                throw new RuntimeException("获取广告ID失败");
            }
            int adId = adIdNum.intValue();

            // 2) 插入 promote_record
            org.springframework.jdbc.support.KeyHolder prKeyHolder = new org.springframework.jdbc.support.GeneratedKeyHolder();
            String insertPrSql = "INSERT INTO promote_record (ad_id, channel_id, deduct_rate, in_price, status, trace_type, " +
                    "click_minute_limit, click_hour_limit, click_day_limit, convert_day_limit, trace_url, expose_url, json_data, secret_key, " +
                    "out_price, income, convert_limit, creator, create_time, editor, edit_time) " +
                    "VALUES (?,?,?,?,?,?, ?,?,?,?,?,?,?,?, ?,?,?, 'system', NOW(), 'system', NOW())";

            adsJdbcTemplate.update(connection -> {
                java.sql.PreparedStatement ps = connection.prepareStatement(insertPrSql, new String[]{"id"});
                ps.setInt(1, adId);
                ps.setObject(2, (channel_id != null && !channel_id.trim().isEmpty()) ? Integer.parseInt(channel_id.trim()) : null);
                ps.setInt(3, (deduct_rate != null && !deduct_rate.trim().isEmpty()) ? Integer.parseInt(deduct_rate.trim()) : 0);
                ps.setDouble(4, (in_price != null && !in_price.trim().isEmpty()) ? Double.parseDouble(in_price.trim()) : 0.0);
                ps.setInt(5, (status != null && !status.trim().isEmpty()) ? Integer.parseInt(status.trim()) : 1);
                ps.setString(6, trace_type != null ? trace_type : "");
                ps.setInt(7, (click_minute_limit != null && !click_minute_limit.trim().isEmpty()) ? Integer.parseInt(click_minute_limit.trim()) : 0);
                ps.setInt(8, (click_hour_limit != null && !click_hour_limit.trim().isEmpty()) ? Integer.parseInt(click_hour_limit.trim()) : 0);
                ps.setInt(9, (click_day_limit != null && !click_day_limit.trim().isEmpty()) ? Integer.parseInt(click_day_limit.trim()) : 0);
                ps.setObject(10, (convert_day_limit != null && !convert_day_limit.trim().isEmpty()) ? Integer.parseInt(convert_day_limit.trim()) : null);
                ps.setString(11, gen_trace_url != null ? gen_trace_url : "");
                ps.setString(12, gen_expose_url != null ? gen_expose_url : "");
                ps.setString(13, json_data != null ? json_data : "");
                ps.setString(14, secret_key != null ? secret_key : "");
                ps.setObject(15, (out_price != null && !out_price.trim().isEmpty()) ? Double.parseDouble(out_price.trim()) : null);
                ps.setObject(16, (income != null && !income.trim().isEmpty()) ? Double.parseDouble(income.trim()) : null);
                ps.setObject(17, (convert_limit != null && !convert_limit.trim().isEmpty()) ? Integer.parseInt(convert_limit.trim()) : null);
                return ps;
            }, prKeyHolder);

            Number prIdNum = prKeyHolder.getKey();
            if (prIdNum == null) {
                throw new RuntimeException("获取promote_record ID失败");
            }
            int prId = prIdNum.intValue();

            result.put("code", 0);
            result.put("message", "success");
            result.put("id", prId); // 返回 promote_record.id
            result.put("adId", adId); // 也返回 ad_id 供前端使用
            return result;
        } catch (Exception e) {
            Map<String, Object> err = new HashMap<>();
            err.put("code", -1);
            err.put("message", "新增失败: " + e.getMessage());
            return err;
        }
    }

    /**
     * 删除广告投放（软删除该广告的所有投放记录）
     */
    @PostMapping("/api/delete")
    @ResponseBody
    @Transactional
    public Map<String, Object> deletePromotion(
            @RequestParam String id) { // ad_id (advertisement.id)
        
        Map<String, Object> result = new HashMap<>();
        
        try {
            // 更新 promote_record 表（软删除该广告的所有投放记录）
            String promoteSql = "UPDATE promote_record SET " +
                    "promote_status = 2, editor = 'admin', edit_time = NOW(), status = 0 " +
                    "WHERE ad_id = ? AND status = 1";
            
            int updatedRows = adsJdbcTemplate.update(promoteSql, id);
            
            if (updatedRows > 0) {
                result.put("code", 0);
                result.put("message", "删除成功");
            } else {
                result.put("code", 1);
                result.put("message", "未找到要删除的记录");
            }
            
        } catch (Exception e) {
            e.printStackTrace();
            result.put("code", 1);
            result.put("message", "删除失败: " + e.getMessage());
        }
        
        return result;
    }

    /**
     * 暂停/恢复广告投放（切换该广告所有投放记录的状态）
     */
    @PostMapping("/api/pause")
    @ResponseBody
    @Transactional
    public Map<String, Object> pausePromotion(@RequestParam String id) { // ad_id (advertisement.id)
        
        Map<String, Object> result = new HashMap<>();
        
        try {
            // 更新promote_record表（切换该广告所有投放记录的状态）
            String pauseSql = "UPDATE promote_record SET " +
                    "promote_status = CASE promote_status " +
                    "WHEN 1 THEN 2 " +
                    "WHEN 2 THEN 1 " +
                    "ELSE 0 END, " +
                    "editor = 'admin', edit_time = NOW() " +
                    "WHERE ad_id = ? AND status = 1";
            
            int updatedRows = adsJdbcTemplate.update(pauseSql, id);
            
            if (updatedRows > 0) {
                result.put("code", 0);
                result.put("message", "状态切换成功");
            } else {
                result.put("code", 1);
                result.put("message", "未找到要更新的记录");
            }
            
        } catch (Exception e) {
            e.printStackTrace();
            result.put("code", 1);
            result.put("message", "状态切换失败: " + e.getMessage());
        }
        
        return result;
    }

    /**
     * 生成广告投放链接（直接生成gen_trace_url和gen_expose_url）
     * 更新该广告（ad_id）的所有投放记录
     */
    @PostMapping("/api/generate")
    @ResponseBody
    @Transactional
    public Map<String, Object> generatePromotion(@RequestParam String id) {
        
        Map<String, Object> result = new HashMap<>();
        
        try {
            // 1. 获取promote_record和advertisement数据（通过ad_id查询）
            String querySql = "SELECT p.*, a.trace_url, a.expose_url, a.rta_url, a.mock_convert, a.mock_type, " +
                    "c.json_data as company_json, ch.json_data as channel_json " +
                    "FROM promote_record p " +
                    "LEFT JOIN advertisement a ON p.ad_id = a.id " +
                    "LEFT JOIN company c ON a.company_id = c.id " +
                    "LEFT JOIN channel ch ON p.channel_id = ch.id " +
                    "WHERE p.ad_id = ? AND p.status = 1";
            
            List<Map<String, Object>> records = adsJdbcTemplate.queryForList(querySql, id);
            if (records.isEmpty()) {
                result.put("code", 1);
                result.put("message", "未找到要生成的记录");
                return result;
            }
            
            Map<String, Object> record = records.get(0);
            String traceUrl = (String) record.get("trace_url");
            String exposeUrl = (String) record.get("expose_url");
            // String companyJson = (String) record.get("company_json");
            String channelJson = (String) record.get("channel_json");
            // 使用 ad_id 作为对外展示的广告ID
            String adId = id;
            
            // 2. 生成gen_trace_url
            String genTraceUrl = null;
            if (traceUrl != null && !traceUrl.trim().isEmpty()) {
                genTraceUrl = buildTraceUrl(traceUrl, channelJson, adId);
            }
            
            // 3. 生成gen_expose_url
            String genExposeUrl = null;
            if (exposeUrl != null && !exposeUrl.trim().isEmpty()) {
                genExposeUrl = buildExposeUrl(exposeUrl, channelJson, adId);
            }
            
            // 4. 更新数据库（更新该广告的所有投放记录）
            String updateSql = "UPDATE promote_record SET " +
                    "trace_url = ?, expose_url = ?,promote_status = 1, editor = 'admin', edit_time = NOW() " +
                    "WHERE ad_id = ? AND status = 1";
            
            int updatedRows = adsJdbcTemplate.update(updateSql, genTraceUrl, genExposeUrl, id);
            
            if (updatedRows > 0) {
                result.put("code", 0);
                result.put("message", "链接生成成功");
                result.put("genTraceUrl", genTraceUrl);
                result.put("genExposeUrl", genExposeUrl);
            } else {
                result.put("code", 1);
                result.put("message", "更新记录失败");
            }
            
        } catch (Exception e) {
            e.printStackTrace();
            result.put("code", 1);
            result.put("message", "生成失败: " + e.getMessage());
        }
        
        return result;
    }
    
    /**
     * 构建监测链接
     */
    private String buildTraceUrl(String originalUrl, String channelJson, String adId) {
        try {
            UriComponentsBuilder builder = UriComponentsBuilder.newInstance()
                    .scheme(SCHEME)
                    .host(DOMAIN)
                    .path("report")
                    .queryParam("adId", adId != null ? adId : "UNKNOWN");
            
            UriComponents originalUri = UriComponentsBuilder.fromUriString(originalUrl).build();
            originalUri.getQueryParams().forEach((key, list) -> {
                if (!list.isEmpty()) {
                    String value = list.get(0);
                    if (value != null && PARAM_PATTERN.matcher(value).matches()) {
                        String placeholder = toPlaceHolder(value.substring(1, value.length() - 1), 1);
                        builder.replaceQueryParam(key, placeholder);
                    }
                }
            });
            
            return builder.build().toUriString();
        } catch (Exception e) {
            return originalUrl; // 如果生成失败，返回原始URL
        }
    }
    
    /**
     * 构建曝光链接
     */
    private String buildExposeUrl(String originalUrl, String channelJson, String adId) {
        try {
            UriComponentsBuilder builder = UriComponentsBuilder.newInstance()
                    .scheme(SCHEME)
                    .host(DOMAIN)
                    .path("expose")
                    .queryParam("adId", adId != null ? adId : "UNKNOWN");
            
            UriComponents originalUri = UriComponentsBuilder.fromUriString(originalUrl).build();
            originalUri.getQueryParams().forEach((key, list) -> {
                if (!list.isEmpty()) {
                    String value = list.get(0);
                    if (value != null && PARAM_PATTERN.matcher(value).matches()) {
                        String placeholder = toPlaceHolder(value.substring(1, value.length() - 1), 1);
                        builder.replaceQueryParam(key, placeholder);
                    }
                }
            });
            
            return builder.build().toUriString();
        } catch (Exception e) {
            return originalUrl; // 如果生成失败，返回原始URL
        }
    }
    
    /**
     * 转换为占位符
     */
    private static String toPlaceHolder(String key, int type) {
        if (type == 1) {
            return String.format("__%s__", key.toUpperCase());
        }
        if (type == 2) {
            return String.format("_%s_", key.toUpperCase());
        }
        if (type == 3) {
            return String.format("$%s$", key);
        }
        if (type == 4) {
            return String.format("{%s}", key.toUpperCase());
        }
        return String.format("{%s}", key);
    }
    
    /**
     * 获取广告投放注意事项
     */
    @GetMapping("/api/notes/{id}")
    @ResponseBody
    public Map<String, Object> getNotes(@PathVariable String id) {
        Map<String, Object> result = new HashMap<>();
        
        try {
            Long promotionId = Long.parseLong(id);
            Optional<Notes> notesOpt = notesRepository.findByEntityTypeAndEntityId("promotion", promotionId);
            
            if (notesOpt.isPresent()) {
                Notes notes = notesOpt.get();
                result.put("code", 0);
                result.put("data", Map.of("content", notes.getContent() != null ? notes.getContent() : ""));
            } else {
                result.put("code", 0);
                result.put("data", Map.of("content", ""));
            }
        } catch (NumberFormatException e) {
            result.put("code", 1);
            result.put("message", "无效的ID格式");
        } catch (Exception e) {
            e.printStackTrace();
            result.put("code", 1);
            result.put("message", "获取注意事项失败: " + e.getMessage());
        }
        
        return result;
    }
    
    /**
     * 保存广告投放注意事项
     */
    @PostMapping("/api/notes/{id}")
    @ResponseBody
    @Transactional
    public Map<String, Object> saveNotes(@PathVariable String id, @RequestParam String content) {
        Map<String, Object> result = new HashMap<>();
        
        try {
            Long promotionId = Long.parseLong(id);
            Optional<Notes> existingNotes = notesRepository.findByEntityTypeAndEntityId("promotion", promotionId);
            
            Notes notes;
            if (existingNotes.isPresent()) {
                notes = existingNotes.get();
                notes.setContent(content);
                notes.setUpdateTime(LocalDateTime.now());
            } else {
                notes = new Notes();
                notes.setEntityType("promotion");
                notes.setEntityId(promotionId);
                notes.setTitle("注意事项");
                notes.setContent(content);
                notes.setCreateTime(LocalDateTime.now());
                notes.setUpdateTime(LocalDateTime.now());
            }
            
            notesRepository.save(notes);
            result.put("code", 0);
            result.put("message", "保存成功");
        } catch (NumberFormatException e) {
            result.put("code", 1);
            result.put("message", "无效的ID格式");
        } catch (Exception e) {
            e.printStackTrace();
            result.put("code", 1);
            result.put("message", "保存失败: " + e.getMessage());
        }
        
        return result;
    }
    
    /**
     * 生成监测链接（不更新数据库）
     */
    @PostMapping("/api/generate-trace")
    @ResponseBody
    public Map<String, Object> generateTraceUrl(@RequestParam String traceUrl, @RequestParam String adId) {
        Map<String, Object> result = new HashMap<>();
        
        try {
            String genTraceUrl = buildTraceUrl(traceUrl, null, adId);
            result.put("code", 0);
            result.put("message", "生成成功");
            result.put("genTraceUrl", genTraceUrl);
        } catch (Exception e) {
            e.printStackTrace();
            result.put("code", 1);
            result.put("message", "生成失败: " + e.getMessage());
        }
        
        return result;
    }
    
    /**
     * 生成曝光链接（不更新数据库）
     */
    @PostMapping("/api/generate-expose")
    @ResponseBody
    public Map<String, Object> generateExposeUrl(@RequestParam String exposeUrl, @RequestParam String adId) {
        Map<String, Object> result = new HashMap<>();
        
        try {
            String genExposeUrl = buildExposeUrl(exposeUrl, null, adId);
            result.put("code", 0);
            result.put("message", "生成成功");
            result.put("genExposeUrl", genExposeUrl);
        } catch (Exception e) {
            e.printStackTrace();
            result.put("code", 1);
            result.put("message", "生成失败: " + e.getMessage());
        }
        
        return result;
    }
    
    /**
     * 复制广告投放（复制该广告的所有投放记录）
     */
    @PostMapping("/api/copy")
    @ResponseBody
    @Transactional
    public Map<String, Object> copyPromotion(@RequestParam String id) { // ad_id (advertisement.id)
        Map<String, Object> result = new HashMap<>();
        
        try {
            // 第一步：复制advertisement表记录
            String copyAdSql = "INSERT INTO advertisement(" +
                    "company_id, ad_name, trace_status, trace_type, trace_url, expose_url, " +
                    "creator, create_time" +
                    ") " +
                    "SELECT company_id, ad_name, trace_status, trace_type, trace_url, expose_url, " +
                    "'admin', NOW() " +
                    "FROM advertisement " +
                    "WHERE id = ?";
            
            int adRows = adsJdbcTemplate.update(copyAdSql, id);
            
            if (adRows == 0) {
                result.put("code", 1);
                result.put("message", "未找到要复制的广告记录");
                return result;
            }
            
            // 获取新插入的advertisement ID
            String getNewAdIdSql = "SELECT LAST_INSERT_ID()";
            Long newAdId = adsJdbcTemplate.queryForObject(getNewAdIdSql, Long.class);
            
            if (newAdId == null) {
                result.put("code", 1);
                result.put("message", "获取新广告ID失败");
                return result;
            }
            
            // 第二步：复制promote_record表记录（复制该广告的所有投放记录）
            String copyPromoteSql = "INSERT INTO promote_record(" +
                    "ad_id, channel_id, ad_creator, channel_creator, in_price, out_price, " +
                    "deduct_rate, trace_type, secret_key, creator, create_time" +
                    ") " +
                    "SELECT ?, channel_id, ad_creator, channel_creator, in_price, out_price, " +
                    "deduct_rate, trace_type, secret_key, 'admin', NOW() " +
                    "FROM promote_record " +
                    "WHERE ad_id = ? AND status = 1";
            
            int copiedRows = adsJdbcTemplate.update(copyPromoteSql, newAdId.longValue(), id);
            
            if (copiedRows == 0) {
                result.put("code", 1);
                result.put("message", "没有可复制的投放记录");
                return result;
            }
            
            result.put("code", 0);
            result.put("message", "复制成功");
            result.put("adId", newAdId); // 返回新的 advertisement.id
            result.put("copiedRows", copiedRows); // 返回复制的投放记录数量
            
        } catch (Exception e) {
            e.printStackTrace();
            result.put("code", 1);
            result.put("message", "复制失败: " + e.getMessage());
        }
        
        return result;
    }

    /**
     * 实时校验接口
     */
    @PostMapping("/api/validate")
    @ResponseBody
    public Map<String, Object> validatePromotion(
            @RequestParam(required = false) String company_id,
            @RequestParam(required = false) String channel_id,
            @RequestParam(required = false) String trace_url,
            @RequestParam(required = false) String expose_url,
            @RequestParam(required = false) String deep_link) {
        
        Map<String, Object> result = new HashMap<>();
        
        try {
            Long companyId = null;
            Long channelId = null;
            
            if (company_id != null && !company_id.trim().isEmpty()) {
                try {
                    companyId = Long.parseLong(company_id.trim());
                } catch (NumberFormatException e) {
                    result.put("code", -1);
                    result.put("message", "无效的广告主ID");
                    return result;
                }
            }
            
            if (channel_id != null && !channel_id.trim().isEmpty()) {
                try {
                    channelId = Long.parseLong(channel_id.trim());
                } catch (NumberFormatException e) {
                    result.put("code", -1);
                    result.put("message", "无效的媒体ID");
                    return result;
                }
            }
            
            ValidationResult validationResult = validationService.validate(
                    companyId, channelId, trace_url, expose_url, deep_link);
            
            if (validationResult.isValid()) {
                result.put("code", 0);
                result.put("message", "校验通过");
                result.put("errors", new ArrayList<>());
            } else {
                result.put("code", -1);
                result.put("message", "校验失败");
                List<Map<String, Object>> errors = new ArrayList<>();
                for (ValidationError error : validationResult.getErrors()) {
                    Map<String, Object> errorMap = new HashMap<>();
                    errorMap.put("field", error.getField());
                    errorMap.put("paramName", error.getParamName());
                    errorMap.put("expectedValue", error.getExpectedValue());
                    errorMap.put("actualValue", error.getActualValue());
                    errorMap.put("errorMessage", error.getErrorMessage());
                    errorMap.put("errorPosition", error.getErrorPosition());
                    errors.add(errorMap);
                }
                result.put("errors", errors);
            }
        } catch (Exception e) {
            e.printStackTrace();
            result.put("code", -1);
            result.put("message", "校验过程发生异常: " + e.getMessage());
            result.put("errors", new ArrayList<>());
        }
        
        return result;
    }

    /**
     * 修复 deep link 接口
     */
    @PostMapping("/api/fix-deeplink")
    @ResponseBody
    public Map<String, Object> fixDeepLink(
            @RequestParam(required = false) String deep_link,
            @RequestParam(required = false) String company_id,
            @RequestParam(required = false) String channel_id) {
        
        Map<String, Object> result = new HashMap<>();
        
        try {
            if (deep_link == null || deep_link.trim().isEmpty()) {
                result.put("code", -1);
                result.put("message", "deep_link 不能为空");
                return result;
            }
            
            if (channel_id == null || channel_id.trim().isEmpty()) {
                result.put("code", -1);
                result.put("message", "媒体ID 不能为空");
                return result;
            }
            
            Long companyId = null;
            Long channelId = null;
            
            try {
                channelId = Long.parseLong(channel_id.trim());
            } catch (NumberFormatException e) {
                result.put("code", -1);
                result.put("message", "无效的媒体ID");
                return result;
            }
            
            if (company_id != null && !company_id.trim().isEmpty()) {
                try {
                    companyId = Long.parseLong(company_id.trim());
                } catch (NumberFormatException e) {
                    // company_id 可选，忽略错误
                }
            }
            
            String fixedDeepLink = validationService.fixDeepLink(deep_link, companyId, channelId);
            
            result.put("code", 0);
            result.put("message", "修复成功");
            result.put("deep_link", fixedDeepLink);
        } catch (Exception e) {
            e.printStackTrace();
            result.put("code", -1);
            result.put("message", "修复失败: " + e.getMessage());
        }
        
        return result;
    }

    /**
     * 修复 URL 接口（trace_url 或 expose_url）
     */
    @PostMapping("/api/fix-url")
    @ResponseBody
    public Map<String, Object> fixUrl(
            @RequestParam(required = false) String url,
            @RequestParam(required = false) String expected_value) {
        
        Map<String, Object> result = new HashMap<>();
        
        try {
            if (url == null || url.trim().isEmpty()) {
                result.put("code", -1);
                result.put("message", "URL 不能为空");
                return result;
            }
            
            if (expected_value == null || expected_value.trim().isEmpty()) {
                result.put("code", -1);
                result.put("message", "期望值不能为空");
                return result;
            }
            
            String fixedUrl = validationService.fixUrl(url, expected_value);
            
            result.put("code", 0);
            result.put("message", "修复成功");
            result.put("url", fixedUrl);
        } catch (Exception e) {
            e.printStackTrace();
            result.put("code", -1);
            result.put("message", "修复失败: " + e.getMessage());
        }
        
        return result;
    }

    /**
     * 根据期望值修复 deep link 接口
     */
    @PostMapping("/api/fix-deeplink-by-expected")
    @ResponseBody
    public Map<String, Object> fixDeepLinkByExpected(
            @RequestParam(required = false) String deep_link,
            @RequestParam(required = false) String expected_value) {
        
        Map<String, Object> result = new HashMap<>();
        
        try {
            if (deep_link == null || deep_link.trim().isEmpty()) {
                result.put("code", -1);
                result.put("message", "deep_link 不能为空");
                return result;
            }
            
            if (expected_value == null || expected_value.trim().isEmpty()) {
                result.put("code", -1);
                result.put("message", "期望值不能为空");
                return result;
            }
            
            String fixedDeepLink = validationService.fixDeepLinkByExpectedValue(deep_link, expected_value);
            
            result.put("code", 0);
            result.put("message", "修复成功");
            result.put("deep_link", fixedDeepLink);
        } catch (Exception e) {
            e.printStackTrace();
            result.put("code", -1);
            result.put("message", "修复失败: " + e.getMessage());
        }
        
        return result;
    }
}
