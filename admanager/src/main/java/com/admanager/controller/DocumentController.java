package com.admanager.controller;

import com.admanager.entity.User;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 文档管理控制器
 * 用于管理广告主和媒体的对接文档
 * 文档内容存储在数据库中
 */
@Controller
@RequestMapping("/api/documents")
public class DocumentController {

    private final JdbcTemplate adsJdbcTemplate;
    private final JdbcTemplate admanagerJdbcTemplate;

    public DocumentController(
            @Qualifier("adsJdbcTemplate") JdbcTemplate adsJdbcTemplate,
            @Qualifier("admanagerJdbcTemplate") JdbcTemplate admanagerJdbcTemplate) {
        this.adsJdbcTemplate = adsJdbcTemplate;
        this.admanagerJdbcTemplate = admanagerJdbcTemplate;
    }

    /**
     * 检查用户是否为report角色
     */
    private boolean isReportRole(HttpServletRequest request) {
        try {
            HttpSession session = request.getSession();
            User user = (User) session.getAttribute("USER_SESSION");
            if (user == null) {
                return false;
            }
            
            String sql = "SELECT r.rolecode " +
                    "FROM t_s_base_user u " +
                    "LEFT JOIN t_s_role_user ru ON u.ID = ru.userid " +
                    "LEFT JOIN t_s_role r ON ru.roleid = r.ID " +
                    "WHERE u.ID = ?";
            List<String> roleCodes = admanagerJdbcTemplate.queryForList(sql, String.class, user.getId())
                    .stream()
                    .filter(roleCode -> roleCode != null && !roleCode.trim().isEmpty())
                    .collect(Collectors.toList());
            
            return roleCodes.contains("report");
        } catch (Exception e) {
            System.err.println("检查用户角色失败: " + e.getMessage());
            return false;
        }
    }

    /**
     * 上传文档或添加URL链接
     * @param file 文件（可选，当documentType为FILE时必填）
     * @param documentType 文档类型：FILE-文件，URL-链接
     * @param url 文档URL（当documentType为URL时必填）
     * @param entityType 实体类型：company(广告主) 或 channel(媒体) 或 ad-promotion-external(广告外投)
     * @param entityId 实体ID
     * @param title 文档标题
     * @param description 文档描述（可选）
     */
    @PostMapping("/upload")
    @ResponseBody
    public Map<String, Object> uploadDocument(
            @RequestParam(value = "file", required = false) MultipartFile file,
            @RequestParam("documentType") String documentType,
            @RequestParam(value = "url", required = false) String url,
            @RequestParam("entityType") String entityType,
            @RequestParam("entityId") Long entityId,
            @RequestParam("title") String title,
            @RequestParam(value = "description", required = false) String description,
            HttpServletRequest request) {
        
        Map<String, Object> result = new HashMap<>();
        
        try {
            // 验证文档类型
            if (!documentType.equals("FILE") && !documentType.equals("URL")) {
                result.put("code", 1);
                result.put("message", "文档类型必须是FILE或URL");
                return result;
            }
            
            // 验证实体类型
            if (!entityType.equals("company") && !entityType.equals("channel") && !entityType.equals("ad-promotion-external")) {
                result.put("code", 1);
                result.put("message", "实体类型必须是company、channel或ad-promotion-external");
                return result;
            }
            
            // 检查权限：如果是广告外投类型，report角色不能上传
            if (entityType.equals("ad-promotion-external") && isReportRole(request)) {
                result.put("code", 1);
                result.put("message", "report角色无权上传文档");
                return result;
            }
            
            String sql;
            Object[] params;
            
            if (documentType.equals("FILE")) {
                // 文件类型验证
                if (file == null || file.isEmpty()) {
                    result.put("code", 1);
                    result.put("message", "文件不能为空");
                    return result;
                }
                
                // 限制文件大小（10MB）
                long maxSize = 10 * 1024 * 1024;
                if (file.getSize() > maxSize) {
                    result.put("code", 1);
                    result.put("message", "文件大小不能超过10MB");
                    return result;
                }
                
                // 获取文件信息
                String fileName = file.getOriginalFilename();
                String contentType = file.getContentType();
                byte[] fileContent = file.getBytes();
                long fileSize = file.getSize();
                
                // 获取文件扩展名
                String fileType = "";
                if (fileName != null && fileName.contains(".")) {
                    fileType = fileName.substring(fileName.lastIndexOf(".") + 1).toLowerCase();
                }
                
                // 插入文件类型文档
                sql = "INSERT INTO documents " +
                        "(title, description, document_type, file_name, file_content, file_size, file_type, mime_type, " +
                        "entity_type, entity_id, creator, editor, status) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1)";
                
                params = new Object[]{
                        title,
                        description != null ? description : "",
                        documentType,
                        fileName,
                        fileContent,
                        fileSize,
                        fileType,
                        contentType != null ? contentType : "application/octet-stream",
                        entityType,
                        entityId,
                        "admin", // 创建人，实际应从session获取
                        "admin"  // 编辑人
                };
            } else {
                // URL类型验证
                if (url == null || url.trim().isEmpty()) {
                    result.put("code", 1);
                    result.put("message", "URL不能为空");
                    return result;
                }
                
                // 简单的URL验证
                try {
                    java.net.URI.create(url);
                } catch (IllegalArgumentException e) {
                    result.put("code", 1);
                    result.put("message", "无效的URL格式");
                    return result;
                }
                
                // 从URL中提取可能的文件类型
                String fileType = "";
                String fileName = "";
                if (url.contains(".")) {
                    String path = url.substring(0, url.contains("?") ? url.indexOf("?") : url.length());
                    int lastDot = path.lastIndexOf(".");
                    if (lastDot > 0) {
                        String ext = path.substring(lastDot + 1).toLowerCase();
                        if (ext.length() <= 5) { // 合理的扩展名长度
                            fileType = ext;
                            fileName = path.substring(path.lastIndexOf("/") + 1);
                        }
                    }
                }
                
                // 插入URL类型文档
                sql = "INSERT INTO documents " +
                        "(title, description, document_type, url, file_name, file_type, " +
                        "entity_type, entity_id, creator, editor, status) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1)";
                
                params = new Object[]{
                        title,
                        description != null ? description : "",
                        documentType,
                        url,
                        fileName != null && !fileName.isEmpty() ? fileName : "外部链接",
                        fileType,
                        entityType,
                        entityId,
                        "admin", // 创建人，实际应从session获取
                        "admin"  // 编辑人
                };
            }
            
            int rows = adsJdbcTemplate.update(sql, params);
            
            if (rows > 0) {
                result.put("code", 0);
                result.put("message", documentType.equals("FILE") ? "上传成功" : "添加成功");
            } else {
                result.put("code", 1);
                result.put("message", "操作失败");
            }
        } catch (Exception e) {
            result.put("code", 1);
            result.put("message", "操作失败: " + e.getMessage());
            e.printStackTrace();
        }
        
        return result;
    }

    /**
     * 获取文档列表（不包含文件内容）
     * @param entityType 实体类型：company 或 channel
     * @param entityId 实体ID
     */
    @GetMapping("/list")
    @ResponseBody
    public Map<String, Object> listDocuments(
            @RequestParam("entityType") String entityType,
            @RequestParam("entityId") Long entityId) {
        
        Map<String, Object> result = new HashMap<>();
        
        try {
            String sql = "SELECT id, title, description, document_type, url, file_name, file_size, file_type, " +
                    "download_count, creator, create_time, editor, edit_time " +
                    "FROM documents " +
                    "WHERE entity_type = ? AND entity_id = ? AND status = 1 " +
                    "ORDER BY create_time DESC";
            
            List<Map<String, Object>> documents = adsJdbcTemplate.queryForList(sql, entityType, entityId);
            
            result.put("code", 0);
            result.put("message", "success");
            result.put("data", documents);
            result.put("total", documents.size());
        } catch (Exception e) {
            result.put("code", 1);
            result.put("message", "查询失败: " + e.getMessage());
            result.put("data", new ArrayList<>());
            e.printStackTrace();
        }
        
        return result;
    }

    /**
     * 获取广告外投共享文档列表（不包含文件内容）
     * 所有广告外投详情页共享同一份文档，使用固定的 entityType='ad-promotion-external' 和 entityId=0
     */
    @GetMapping("/list/external")
    @ResponseBody
    public Map<String, Object> listExternalDocuments() {
        
        Map<String, Object> result = new HashMap<>();
        
        try {
            String sql = "SELECT id, title, description, document_type, url, file_name, file_size, file_type, " +
                    "download_count, creator, create_time, editor, edit_time " +
                    "FROM documents " +
                    "WHERE entity_type = 'ad-promotion-external' AND entity_id = 0 AND status = 1 " +
                    "ORDER BY create_time DESC";
            
            List<Map<String, Object>> documents = adsJdbcTemplate.queryForList(sql);
            
            result.put("code", 0);
            result.put("message", "success");
            result.put("data", documents);
            result.put("total", documents.size());
        } catch (Exception e) {
            result.put("code", 1);
            result.put("message", "查询失败: " + e.getMessage());
            result.put("data", new ArrayList<>());
            e.printStackTrace();
        }
        
        return result;
    }

    /**
     * 下载文档或打开URL链接
     * @param id 文档ID
     */
    @GetMapping("/download/{id}")
    public ResponseEntity<?> downloadDocument(@PathVariable Long id) {
        try {
            String sql = "SELECT document_type, url, file_name, file_content, mime_type FROM documents WHERE id = ? AND status = 1";
            
            Map<String, Object> doc = adsJdbcTemplate.queryForMap(sql, id);
            String documentType = (String) doc.get("document_type");
            
            // 更新下载次数
            adsJdbcTemplate.update("UPDATE documents SET download_count = download_count + 1 WHERE id = ?", id);
            
            // 如果是URL类型，重定向到URL
            if ("URL".equals(documentType)) {
                String url = (String) doc.get("url");
                if (url != null && !url.isEmpty()) {
                    return ResponseEntity.status(302)
                            .header(HttpHeaders.LOCATION, url)
                            .build();
                } else {
                    return ResponseEntity.notFound().build();
                }
            }
            
            // 文件类型，返回文件内容
            String fileName = (String) doc.get("file_name");
            byte[] fileContent = (byte[]) doc.get("file_content");
            String mimeType = (String) doc.get("mime_type");
            
            if (fileContent == null) {
                return ResponseEntity.notFound().build();
            }
            
            // 编码文件名，支持中文
            String encodedFileName = URLEncoder.encode(fileName, StandardCharsets.UTF_8.toString())
                    .replaceAll("\\+", "%20");
            
            ByteArrayResource resource = new ByteArrayResource(fileContent);
            
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encodedFileName)
                    .contentType(MediaType.parseMediaType(mimeType != null ? mimeType : "application/octet-stream"))
                    .contentLength(fileContent.length)
                    .body(resource);
                    
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * 删除文档（软删除）
     * @param id 文档ID
     */
    @PostMapping("/delete/{id}")
    @ResponseBody
    public Map<String, Object> deleteDocument(@PathVariable Long id, HttpServletRequest request) {
        Map<String, Object> result = new HashMap<>();
        
        try {
            // 先查询文档信息，检查是否为广告外投文档
            String checkSql = "SELECT entity_type FROM documents WHERE id = ? AND status = 1";
            List<Map<String, Object>> docs = adsJdbcTemplate.queryForList(checkSql, id);
            
            if (docs.isEmpty()) {
                result.put("code", 1);
                result.put("message", "未找到要删除的文档");
                return result;
            }
            
            String entityType = (String) docs.get(0).get("entity_type");
            
            // 检查权限：如果是广告外投类型，report角色不能删除
            if ("ad-promotion-external".equals(entityType) && isReportRole(request)) {
                result.put("code", 1);
                result.put("message", "report角色无权删除文档");
                return result;
            }
            
            String sql = "UPDATE documents SET status = 0, edit_time = NOW() WHERE id = ?";
            int rows = adsJdbcTemplate.update(sql, id);
            
            if (rows > 0) {
                result.put("code", 0);
                result.put("message", "删除成功");
            } else {
                result.put("code", 1);
                result.put("message", "未找到要删除的文档");
            }
        } catch (Exception e) {
            result.put("code", 1);
            result.put("message", "删除失败: " + e.getMessage());
            e.printStackTrace();
        }
        
        return result;
    }

    /**
     * 更新文档信息（不包括文件内容）
     * @param id 文档ID
     * @param title 文档标题
     * @param description 文档描述
     */
    @PostMapping("/update/{id}")
    @ResponseBody
    public Map<String, Object> updateDocument(
            @PathVariable Long id,
            @RequestParam("title") String title,
            @RequestParam(value = "description", required = false) String description) {
        
        Map<String, Object> result = new HashMap<>();
        
        try {
            String sql = "UPDATE documents SET title = ?, description = ?, editor = ?, edit_time = NOW() WHERE id = ?";
            int rows = adsJdbcTemplate.update(sql, title, description, "admin", id);
            
            if (rows > 0) {
                result.put("code", 0);
                result.put("message", "更新成功");
            } else {
                result.put("code", 1);
                result.put("message", "未找到要更新的文档");
            }
        } catch (Exception e) {
            result.put("code", 1);
            result.put("message", "更新失败: " + e.getMessage());
            e.printStackTrace();
        }
        
        return result;
    }
}

