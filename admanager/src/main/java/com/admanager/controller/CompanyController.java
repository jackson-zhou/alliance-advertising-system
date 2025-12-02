package com.admanager.controller;

import com.admanager.entity.Notes;
import com.admanager.repository.NotesRepository;
import com.admanager.util.SearchUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 公司管理控制器
 * 专门处理广告主（公司）相关的页面路由和API
 */
@Controller
@RequestMapping("/company")
public class CompanyController {

    private final JdbcTemplate adsJdbcTemplate;
    
    @Autowired
    private NotesRepository notesRepository;

    public CompanyController(@Qualifier("adsJdbcTemplate") JdbcTemplate adsJdbcTemplate) {
        this.adsJdbcTemplate = adsJdbcTemplate;
    }

    // 旧的页面路由已迁移至前端 SPA，此处不再提供模板页面映射。

    /**
     * 获取公司列表数据 - API接口
     */
    @GetMapping("/api/list")
    @ResponseBody
    public Map<String, Object> listCompanyApi(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "rows", defaultValue = "20") int rows,
            @RequestParam(value = "sort", required = false) String sort,
            @RequestParam(value = "order", defaultValue = "asc") String order,
            @RequestParam(value = "companyId", required = false) String companyId,
            @RequestParam(value = "companyName", required = false) String companyName,
            @RequestParam(value = "companyType", required = false) String companyType,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "contactName", required = false) String contactName,
            @RequestParam(value = "contactPhoneNumber", required = false) String contactPhoneNumber,
            @RequestParam(value = "contactMailbox", required = false) String contactMailbox,
            @RequestParam(value = "createTimeStart", required = false) String createTimeStart,
            @RequestParam(value = "createTimeEnd", required = false) String createTimeEnd
    ) {
        int offset = (page - 1) * rows;
        String orderBy = (sort != null && !sort.trim().isEmpty()) ? sort : "id";
        if (!order.equalsIgnoreCase("asc")) order = "desc";

        try {
            StringBuilder where = new StringBuilder(" WHERE status = 1 ");
            List<Object> args = new ArrayList<>();

            if (companyId != null && !companyId.isEmpty()) { 
                where.append(" AND id LIKE ?"); 
                args.add("%" + companyId + "%"); 
            }
            SearchUtils.appendMultiKeywordCondition(companyName, where, args, "company_name");
            if (companyType != null && !companyType.isEmpty()) { 
                where.append(" AND company_type = ?"); 
                args.add(companyType); 
            }
            if (status != null && !status.isEmpty()) { 
                where.append(" AND status = ?"); 
                args.add(status); 
            }
            SearchUtils.appendMultiKeywordCondition(contactName, where, args, "contact_name");
            if (contactPhoneNumber != null && !contactPhoneNumber.isEmpty()) { 
                where.append(" AND contact_phone_number LIKE ?"); 
                args.add("%" + contactPhoneNumber + "%"); 
            }
            if (contactMailbox != null && !contactMailbox.isEmpty()) { 
                where.append(" AND contact_mailbox LIKE ?"); 
                args.add("%" + contactMailbox + "%"); 
            }
            if (createTimeStart != null && !createTimeStart.isEmpty()) { 
                where.append(" AND create_time >= ?"); 
                args.add(createTimeStart + " 00:00:00"); 
            }
            if (createTimeEnd != null && !createTimeEnd.isEmpty()) { 
                where.append(" AND create_time <= ?"); 
                args.add(createTimeEnd + " 23:59:59"); 
            }

            String countSql = "SELECT COUNT(*) FROM ads.company" + where;
            Long total = adsJdbcTemplate.queryForObject(countSql, Long.class, args.toArray());

            String selectSql = "SELECT * FROM ads.company" + where + " ORDER BY " + orderBy + " " + order + " LIMIT ? OFFSET ?";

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
     * 新增公司记录
     */
    @PostMapping("/api/add")
    @ResponseBody
    public Map<String, Object> addCompany(
            @RequestParam("companyName") String companyName,
            @RequestParam("companyType") String companyType,
            @RequestParam(value = "convertKey", required = false) String convertKey,
            @RequestParam(value = "activateValue", required = false) String activateValue,
            @RequestParam(value = "registerValue", required = false) String registerValue,
            @RequestParam(value = "day1Value", required = false) String day1Value,
            @RequestParam(value = "payValue", required = false) String payValue,
            @RequestParam(value = "wakeValue", required = false) String wakeValue,
            @RequestParam(value = "day7Value", required = false) String day7Value,
            @RequestParam(value = "orderValue", required = false) String orderValue,
            @RequestParam(value = "diyValue", required = false) String diyValue) {
        Map<String, Object> result = new HashMap<>();
        
        try {
            String insertSql = "INSERT INTO ads.company (" +
                    "company_name, company_type, convert_key, activate_value, register_value, " +
                    "day1_value, pay_value, wake_value, day7_value, order_value, diy_value, " +
                    "creator, create_time, editor, edit_time, status" +
                    ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW(), ?, NOW(), ?)";
            
            int rows = adsJdbcTemplate.update(insertSql,
                    companyName,
                    Integer.parseInt(companyType),
                    convertKey != null ? convertKey : "",
                    activateValue != null ? activateValue : "",
                    registerValue != null ? registerValue : "",
                    day1Value != null ? day1Value : "",
                    payValue != null ? payValue : "",
                    wakeValue != null ? wakeValue : "",
                    day7Value != null ? day7Value : "",
                    orderValue != null ? orderValue : "",
                    diyValue != null ? diyValue : "",
                    "admin", // 创建人
                    "admin", // 编辑人
                    1 // 状态
            );
            
            if (rows > 0) {
                result.put("code", 0);
                result.put("message", "新增成功");
            } else {
                result.put("code", 1);
                result.put("message", "新增失败");
            }
        } catch (Exception e) {
            result.put("code", 1);
            result.put("message", "新增失败: " + e.getMessage());
        }
        
        return result;
    }

    /**
     * 更新公司记录
     */
    @PostMapping("/api/update")
    @ResponseBody
    public Map<String, Object> updateCompany(
            @RequestParam("companyId") Long companyId,
            @RequestParam("companyName") String companyName,
            @RequestParam("companyType") String companyType,
            @RequestParam(value = "convertKey", required = false) String convertKey,
            @RequestParam(value = "activateValue", required = false) String activateValue,
            @RequestParam(value = "registerValue", required = false) String registerValue,
            @RequestParam(value = "day1Value", required = false) String day1Value,
            @RequestParam(value = "payValue", required = false) String payValue,
            @RequestParam(value = "wakeValue", required = false) String wakeValue,
            @RequestParam(value = "day7Value", required = false) String day7Value,
            @RequestParam(value = "orderValue", required = false) String orderValue,
            @RequestParam(value = "diyValue", required = false) String diyValue,
            @RequestParam(value = "notesContent", required = false) String notesContent) {
        Map<String, Object> result = new HashMap<>();
        
        try {
            String updateSql = "UPDATE ads.company SET " +
                    "company_name = ?, company_type = ?, convert_key = ?, activate_value = ?, " +
                    "register_value = ?, day1_value = ?, pay_value = ?, wake_value = ?, " +
                    "day7_value = ?, order_value = ?, diy_value = ?, " +
                    "editor = ?, edit_time = NOW() " +
                    "WHERE id = ?";
            
            int rows = adsJdbcTemplate.update(updateSql,
                    companyName,
                    Integer.parseInt(companyType),
                    convertKey != null ? convertKey : "",
                    activateValue != null ? activateValue : "",
                    registerValue != null ? registerValue : "",
                    day1Value != null ? day1Value : "",
                    payValue != null ? payValue : "",
                    wakeValue != null ? wakeValue : "",
                    day7Value != null ? day7Value : "",
                    orderValue != null ? orderValue : "",
                    diyValue != null ? diyValue : "",
                    "admin", // 编辑人
                    companyId
            );
            
            if (rows > 0) {
                // 保存注意事项（即使内容为空也要保存，以便清空现有内容）
                String finalNotesContent = notesContent != null ? notesContent : "";
                saveCompanyNotes("company", companyId, finalNotesContent);
                
                result.put("code", 0);
                result.put("message", "修改成功");
            } else {
                result.put("code", 1);
                result.put("message", "未找到要修改的记录");
            }
        } catch (Exception e) {
            result.put("code", 1);
            result.put("message", "修改失败: " + e.getMessage());
        }
        
        return result;
    }

    /**
     * 删除公司记录（将status设为0）
     */
    @PostMapping("/api/delete")
    @ResponseBody
    public Map<String, Object> deleteCompany(@RequestParam("companyId") Long companyId) {
        Map<String, Object> result = new HashMap<>();
        
        try {
            String updateSql = "UPDATE ads.company SET status = 0, edit_time = NOW() WHERE id = ?";
            int rows = adsJdbcTemplate.update(updateSql, companyId);
            
            if (rows > 0) {
                result.put("code", 0);
                result.put("message", "删除成功");
            } else {
                result.put("code", 1);
                result.put("message", "未找到要删除的记录");
            }
        } catch (Exception e) {
            result.put("code", 1);
            result.put("message", "删除失败: " + e.getMessage());
        }
        
        return result;
    }

    /**
     * 复制公司记录
     */
    @PostMapping("/api/copy")
    @ResponseBody
    public Map<String, Object> copyCompany(@RequestParam("companyId") Long companyId) {
        Map<String, Object> result = new HashMap<>();
        
        try {
            // 查询原记录
            String selectSql = "SELECT * FROM ads.company WHERE id = ?";
            Map<String, Object> originalCompany = adsJdbcTemplate.queryForMap(selectSql, companyId);
            
            if (originalCompany.isEmpty()) {
                result.put("code", 1);
                result.put("message", "未找到要复制的记录");
                return result;
            }
            
            // 插入新记录，排除id字段，让数据库自动生成新ID
            String insertSql = "INSERT INTO ads.company (" +
                    "company_name, company_type, convert_key, activate_value, register_value, " +
                    "day1_value, pay_value, wake_value, day7_value, order_value, diy_value, " +
                    "creator, create_time, editor, edit_time, status" +
                    ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW(), ?, NOW(), ?)";
            
            int rows = adsJdbcTemplate.update(insertSql,
                    originalCompany.get("company_name") + "_副本",
                    originalCompany.get("company_type"),
                    originalCompany.get("convert_key"),
                    originalCompany.get("activate_value"),
                    originalCompany.get("register_value"),
                    originalCompany.get("day1_value"),
                    originalCompany.get("pay_value"),
                    originalCompany.get("wake_value"),
                    originalCompany.get("day7_value"),
                    originalCompany.get("order_value"),
                    originalCompany.get("diy_value"),
                    originalCompany.get("creator"),
                    originalCompany.get("editor"),
                    originalCompany.get("status") != null ? originalCompany.get("status") : 1
            );
            
            if (rows > 0) {
                result.put("code", 0);
                result.put("message", "复制成功");
            } else {
                result.put("code", 1);
                result.put("message", "复制失败");
            }
        } catch (Exception e) {
            result.put("code", 1);
            result.put("message", "复制失败: " + e.getMessage());
        }
        
        return result;
    }

    /**
     * 获取公司选项列表（用于下拉框）
     * 返回格式：{code: id, company_name: "id-公司名"}
     */
    @GetMapping("/api/options")
    @ResponseBody
    public List<Map<String, Object>> getCompanyOptions() {
        try {
            String sql = "SELECT id AS code, CONCAT(id, '-', company_name) AS company_name FROM ads.company WHERE status = 1 ORDER BY id";
            return adsJdbcTemplate.queryForList(sql);
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }
    
    /**
     * 获取指定公司的详细信息
     */
    @GetMapping("/api/get/{companyId}")
    @ResponseBody
    public Map<String, Object> getCompany(@PathVariable Long companyId) {
        Map<String, Object> result = new HashMap<>();
        try {
            String sql = "SELECT * FROM ads.company WHERE id = ?";
            List<Map<String, Object>> companies = adsJdbcTemplate.queryForList(sql, companyId);
            
            if (!companies.isEmpty()) {
                result.put("code", 0);
                result.put("message", "获取成功");
                result.put("data", companies.get(0));
            } else {
                result.put("code", 1);
                result.put("message", "未找到指定公司");
                result.put("data", null);
            }
        } catch (Exception e) {
            result.put("code", 1);
            result.put("message", "获取失败: " + e.getMessage());
            result.put("data", null);
        }
        return result;
    }
    
    /**
     * 获取指定公司的注意事项
     */
    @GetMapping("/api/notes/{companyId}")
    @ResponseBody
    public Map<String, Object> getCompanyNotes(@PathVariable Long companyId) {
        Map<String, Object> result = new HashMap<>();
        
        try {
            Optional<Notes> notes = notesRepository.findByEntityTypeAndEntityId("company", companyId);
            
            if (notes.isPresent()) {
                result.put("code", 0);
                result.put("message", "获取成功");
                result.put("data", notes.get());
            } else {
                result.put("code", 0);
                result.put("message", "暂无注意事项");
                result.put("data", null);
            }
        } catch (Exception e) {
            result.put("code", 1);
            result.put("message", "获取失败: " + e.getMessage());
            result.put("data", null);
        }
        
        return result;
    }
    
    
    /**
     * 保存注意事项的辅助方法
     */
    private void saveCompanyNotes(String entityType, Long entityId, String content) {
        try {
            Optional<Notes> existingNotes = notesRepository.findByEntityTypeAndEntityId(entityType, entityId);
            Notes notes;
            if (existingNotes.isPresent()) {
                notes = existingNotes.get();
                notes.setContent(content);
                notes.setUpdateTime(LocalDateTime.now());
            } else {
                notes = new Notes();
                notes.setEntityType(entityType);
                notes.setEntityId(entityId);
                notes.setTitle("注意事项");
                notes.setContent(content);
                notes.setCreateTime(LocalDateTime.now());
                notes.setUpdateTime(LocalDateTime.now());
            }
            notesRepository.save(notes);
        } catch (Exception e) {
            // 记录错误但不影响主流程
            System.err.println("保存注意事项失败: " + e.getMessage());
        }
    }
}
