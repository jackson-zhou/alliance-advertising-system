package com.admanager.controller;

import com.admanager.entity.Notes;
import com.admanager.repository.NotesRepository;
import com.admanager.util.SearchUtils;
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
 * 媒体（渠道）管理控制器
 * 专门处理媒体相关的页面路由和API
 */
@Controller
@RequestMapping("/channel")
public class ChannelController {

    private final JdbcTemplate adsJdbcTemplate;
    private final NotesRepository notesRepository;

    public ChannelController(@Qualifier("adsJdbcTemplate") JdbcTemplate adsJdbcTemplate, NotesRepository notesRepository) {
        this.adsJdbcTemplate = adsJdbcTemplate;
        this.notesRepository = notesRepository;
    }

    // 旧的模板页面路由已迁移至前端 SPA，此处不再提供页面映射。

    /**
     * 获取媒体列表数据 - API接口
     */
    @GetMapping("/api/list")
    @ResponseBody
    public Map<String, Object> listChannelApi(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "rows", defaultValue = "20") int rows,
            @RequestParam(value = "sort", required = false) String sort,
            @RequestParam(value = "order", defaultValue = "asc") String order,
            @RequestParam(value = "channelId", required = false) String channelId,
            @RequestParam(value = "channelName", required = false) String channelName,
            @RequestParam(value = "channelType", required = false) String channelType,
            @RequestParam(value = "contactName", required = false) String contactName,
            @RequestParam(value = "createTimeStart", required = false) String createTimeStart,
            @RequestParam(value = "createTimeEnd", required = false) String createTimeEnd
    ) {
        int offset = (page - 1) * rows;
        String orderBy = (sort != null && !sort.trim().isEmpty()) ? sort : "id";
        if (!order.equalsIgnoreCase("asc")) order = "desc";

        try {
            StringBuilder where = new StringBuilder(" WHERE status = 1 ");
            List<Object> args = new ArrayList<>();

            if (channelId != null && !channelId.isEmpty()) {
                where.append(" AND id LIKE ?");
                args.add("%" + channelId + "%");
            }
            SearchUtils.appendMultiKeywordCondition(channelName, where, args, "channel_name");
            if (channelType != null && !channelType.isEmpty()) {
                where.append(" AND channel_type = ?");
                args.add(channelType);
            }
            SearchUtils.appendMultiKeywordCondition(contactName, where, args, "contact_name");
            if (createTimeStart != null && !createTimeStart.isEmpty()) {
                where.append(" AND create_time >= ?");
                args.add(createTimeStart + " 00:00:00");
            }
            if (createTimeEnd != null && !createTimeEnd.isEmpty()) {
                where.append(" AND create_time <= ?");
                args.add(createTimeEnd + " 23:59:59");
            }

            String countSql = "SELECT COUNT(*) FROM ads.channel" + where;
            Long total = adsJdbcTemplate.queryForObject(countSql, Long.class, args.toArray());

            String selectSql = "SELECT id, channel_name, channel_type, contact_name, " +
                    "channel_mailbox, channel_web, contact_mailbox, contact_phone_number, contact_qq, contact_wechat, contact_position, " +
                    "convert_key, activate_value, register_value, day1_value, pay_value, wake_value, day7_value, order_value, submit_value, diy_value, " +
                    "json_data -> '$.type' as type, json_data -> '$.placeHolderType' as placeHolderType, " +
                    "creator, create_time, editor, edit_time " +
                    "FROM ads.channel" + where + " ORDER BY " + orderBy + " " + order + " LIMIT ? OFFSET ?";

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
     * 新增媒体记录
     */
    @PostMapping("/api/add")
    @ResponseBody
    public Map<String, Object> addChannel(
            @RequestParam("channelName") String channelName,
            @RequestParam("channelType") String channelType,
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
            String insertSql = "INSERT INTO ads.channel (" +
                    "channel_name, channel_type, convert_key, activate_value, register_value, " +
                    "day1_value, pay_value, wake_value, day7_value, order_value, diy_value, " +
                    "creator, create_time, status" +
                    ") VALUES (?, ?, TRIM(?), TRIM(?), TRIM(?), TRIM(?), TRIM(?), TRIM(?), TRIM(?), TRIM(?), TRIM(?), ?, NOW(), ?)";

            int rows = adsJdbcTemplate.update(insertSql,
                    channelName,
                    Integer.parseInt(channelType),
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
     * 更新媒体记录
     */
    @PostMapping("/api/update")
    @ResponseBody
    public Map<String, Object> updateChannel(
            @RequestParam("channelId") Long channelId,
            @RequestParam("channelName") String channelName,
            @RequestParam("channelType") String channelType,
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
            String updateSql = "UPDATE ads.channel SET " +
                    "channel_name = ?, channel_type = ?, convert_key = TRIM(?), activate_value = TRIM(?), " +
                    "register_value = TRIM(?), day1_value = TRIM(?), pay_value = TRIM(?), wake_value = TRIM(?), " +
                    "day7_value = TRIM(?), order_value = TRIM(?), diy_value = TRIM(?), " +
                    "editor = ?, edit_time = NOW() " +
                    "WHERE id = ?";

            int rows = adsJdbcTemplate.update(updateSql,
                    channelName,
                    Integer.parseInt(channelType),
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
                    channelId
            );

            if (rows > 0) {
                // 保存注意事项
                String finalNotesContent = notesContent != null ? notesContent : "";
                saveChannelNotes("channel", channelId, finalNotesContent);
                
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
     * 删除媒体记录（将status设为0）
     */
    @PostMapping("/api/delete")
    @ResponseBody
    public Map<String, Object> deleteChannel(@RequestParam("channelId") Long channelId) {
        Map<String, Object> result = new HashMap<>();

        try {
            String updateSql = "UPDATE ads.channel SET status = 0, edit_time = NOW() WHERE id = ?";
            int rows = adsJdbcTemplate.update(updateSql, channelId);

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
     * 复制媒体记录
     */
    @PostMapping("/api/copy")
    @ResponseBody
    public Map<String, Object> copyChannel(@RequestParam("channelId") Long channelId) {
        Map<String, Object> result = new HashMap<>();

        try {
            // 查询原记录
            String selectSql = "SELECT * FROM ads.channel WHERE id = ?";
            Map<String, Object> originalChannel = adsJdbcTemplate.queryForMap(selectSql, channelId);

            if (originalChannel.isEmpty()) {
                result.put("code", 1);
                result.put("message", "未找到要复制的记录");
                return result;
            }

            // 插入新记录
            String insertSql = "INSERT INTO ads.channel (" +
                    "channel_name, channel_type, convert_key, activate_value, register_value, " +
                    "day1_value, pay_value, wake_value, day7_value, order_value, diy_value, " +
                    "creator, create_time, editor, edit_time, status" +
                    ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW(), ?, NOW(), ?)";

            int rows = adsJdbcTemplate.update(insertSql,
                    originalChannel.get("channel_name") + "_副本",
                    originalChannel.get("channel_type"),
                    originalChannel.get("convert_key"),
                    originalChannel.get("activate_value"),
                    originalChannel.get("register_value"),
                    originalChannel.get("day1_value"),
                    originalChannel.get("pay_value"),
                    originalChannel.get("wake_value"),
                    originalChannel.get("day7_value"),
                    originalChannel.get("order_value"),
                    originalChannel.get("diy_value"),
                    originalChannel.get("creator"),
                    originalChannel.get("editor"),
                    originalChannel.get("status") != null ? originalChannel.get("status") : 1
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
     * 获取媒体选项列表（用于下拉框）
     * 返回格式：{code: id, channel_name: "id-媒体名"}
     */
    @GetMapping("/api/options")
    @ResponseBody
    public List<Map<String, Object>> getChannelOptions() {
        try {
            String sql = "SELECT id AS code, CONCAT(id, '-', channel_name) AS channel_name FROM ads.channel WHERE status = 1 ORDER BY id";
            return adsJdbcTemplate.queryForList(sql);
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    /**
     * 获取媒体注意事项
     */
    @GetMapping("/api/notes/{channelId}")
    @ResponseBody
    public Map<String, Object> getChannelNotes(@PathVariable Long channelId) {
        Map<String, Object> result = new HashMap<>();
        try {
            Optional<Notes> notes = notesRepository.findByEntityTypeAndEntityId("channel", channelId);
            result.put("code", 0);
            result.put("message", "success");
            if (notes.isPresent()) {
                result.put("data", notes.get());
            } else {
                result.put("data", null);
            }
        } catch (Exception e) {
            result.put("code", 1);
            result.put("message", "获取注意事项失败: " + e.getMessage());
            result.put("data", null);
        }
        return result;
    }

    /**
     * 保存媒体注意事项
     */
    private void saveChannelNotes(String entityType, Long entityId, String content) {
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
            e.printStackTrace();
        }
    }
}
