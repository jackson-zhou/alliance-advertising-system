package com.admanager.util;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * RTA文档导入工具
 * 从指定目录扫描文件并导入到documents表
 */
@Component
public class DocumentImporter implements CommandLineRunner {

    private final JdbcTemplate adsJdbcTemplate;
    
    // URL正则表达式
    private static final Pattern URL_PATTERN = Pattern.compile(
        "https?://[\\w\\-\\.]+(:\\d+)?(/[\\w\\-\\._~:/?#\\[\\]@!$&'()*+,;=%]*)?",
        Pattern.CASE_INSENSITIVE
    );
    
    // 文件大小限制：10MB
    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024;
    
    // MIME类型映射
    private static final Map<String, String> MIME_TYPES = new HashMap<>();
    static {
        MIME_TYPES.put("pdf", "application/pdf");
        MIME_TYPES.put("doc", "application/msword");
        MIME_TYPES.put("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document");
        MIME_TYPES.put("xls", "application/vnd.ms-excel");
        MIME_TYPES.put("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        MIME_TYPES.put("txt", "text/plain");
        MIME_TYPES.put("md", "text/markdown");
        MIME_TYPES.put("json", "application/json");
    }

    @Autowired
    public DocumentImporter(@Qualifier("adsJdbcTemplate") JdbcTemplate adsJdbcTemplate) {
        this.adsJdbcTemplate = adsJdbcTemplate;
    }

    @Override
    public void run(String... args) {
        // 只在有 --import-documents 参数时才执行导入
        boolean shouldImport = false;
        // 文档资源目录，可通过环境变量或参数配置
        String baseDir = System.getProperty("documents.base.dir", "./src/test/resources");
        
        for (int i = 0; i < args.length; i++) {
            if ("--import-documents".equals(args[i])) {
                shouldImport = true;
                if (i + 1 < args.length && !args[i + 1].startsWith("--")) {
                    baseDir = args[i + 1];
                }
                break;
            }
        }
        
        if (shouldImport) {
            System.out.println("开始导入RTA文档...");
            System.out.println("扫描目录: " + baseDir);
            importDocuments(baseDir);
            // 导入完成后退出应用
            System.exit(0);
        }
    }

    /**
     * 导入文档主方法
     */
    public void importDocuments(String baseDir) {
        Path basePath = Paths.get(baseDir);
        if (!Files.exists(basePath) || !Files.isDirectory(basePath)) {
            System.err.println("错误: 目录不存在或不是目录: " + baseDir);
            return;
        }

        // 统计信息
        int successCount = 0;
        int failCount = 0;
        int skipCount = 0;
        List<String> unmatchedDirs = new ArrayList<>();
        List<String> errorMessages = new ArrayList<>();

        try {
            // 遍历所有子目录
            try (Stream<Path> dirs = Files.list(basePath)) {
                List<Path> dirList = dirs.filter(Files::isDirectory).collect(Collectors.toList());
                
                System.out.println("找到 " + dirList.size() + " 个子目录");
                
                for (Path dir : dirList) {
                    String dirName = dir.getFileName().toString();
                    System.out.println("\n处理目录: " + dirName);
                    
                    // 查找对应的channel
                    Long channelId = findChannelByDirName(dirName);
                    if (channelId == null) {
                        System.out.println("  ⚠️  未找到匹配的channel，跳过目录: " + dirName);
                        unmatchedDirs.add(dirName);
                        skipCount++;
                        continue;
                    }
                    
                    // 处理目录下的所有文件
                    try (Stream<Path> files = Files.list(dir)) {
                        List<Path> fileList = files.filter(Files::isRegularFile)
                            .filter(p -> !p.getFileName().toString().startsWith("."))
                            .collect(Collectors.toList());
                        
                        System.out.println("  找到 " + fileList.size() + " 个文件");
                        
                        for (Path file : fileList) {
                            try {
                                boolean success = processFile(file, channelId, dirName);
                                if (success) {
                                    successCount++;
                                } else {
                                    failCount++;
                                }
                            } catch (Exception e) {
                                String errorMsg = String.format("处理文件失败: %s - %s", 
                                    file.getFileName(), e.getMessage());
                                System.err.println("  ❌ " + errorMsg);
                                errorMessages.add(errorMsg);
                                failCount++;
                            }
                        }
                    }
                }
            }
            
            // 输出统计信息
            System.out.println("\n" + "=".repeat(60));
            System.out.println("导入完成！");
            System.out.println("成功: " + successCount);
            System.out.println("失败: " + failCount);
            System.out.println("跳过: " + skipCount);
            
            if (!unmatchedDirs.isEmpty()) {
                System.out.println("\n未找到匹配channel的目录 (" + unmatchedDirs.size() + " 个):");
                unmatchedDirs.forEach(dir -> System.out.println("  - " + dir));
            }
            
            if (!errorMessages.isEmpty()) {
                System.out.println("\n错误信息:");
                errorMessages.forEach(msg -> System.out.println("  - " + msg));
            }
            
        } catch (IOException e) {
            System.err.println("扫描目录失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * 根据目录名查找channel
     */
    private Long findChannelByDirName(String dirName) {
        try {
            // 构建搜索模式：目录名可能包含在channel_name中
            String searchPattern = "%" + dirName + "%";
            
            String sql = "SELECT id, channel_name FROM ads.channel WHERE channel_name LIKE ? AND status = 1 LIMIT 1";
            List<Map<String, Object>> results = adsJdbcTemplate.queryForList(sql, searchPattern);
            
            if (!results.isEmpty()) {
                Map<String, Object> channel = results.get(0);
                Long id = ((Number) channel.get("id")).longValue();
                String channelName = (String) channel.get("channel_name");
                System.out.println("  ✓ 找到匹配channel: " + channelName + " (ID: " + id + ")");
                return id;
            }
            
            // 如果直接匹配失败，尝试一些常见的映射规则
            return tryAlternativeMapping(dirName);
            
        } catch (Exception e) {
            System.err.println("查询channel失败: " + e.getMessage());
            return null;
        }
    }

    /**
     * 尝试替代映射规则
     */
    private Long tryAlternativeMapping(String dirName) {
        Map<String, String> mappings = new HashMap<>();
        mappings.put("360", "360");
        mappings.put("aiqiyi", "爱奇艺");
        mappings.put("baidu_channel", "百度");
        mappings.put("baidu_ad", "百度");
        mappings.put("Bilibili", "B站");
        mappings.put("eleme", "饿了么");
        mappings.put("meituan", "美团");
        mappings.put("oppo", "OPPO");
        mappings.put("vivo", "vivo");
        mappings.put("xiaomi", "小米");
        mappings.put("huawei", "华为");
        mappings.put("honor", "荣耀");
        mappings.put("qq", "腾讯");
        mappings.put("weibo", "微博");
        mappings.put("youku", "优酷");
        mappings.put("youdao", "有道");
        mappings.put("zhihu", "知乎");
        mappings.put("gaode", "高德");
        mappings.put("gaotu", "高途");
        mappings.put("juliang", "巨量");
        mappings.put("kwai", "快手");
        mappings.put("mixiao", "米消");
        mappings.put("qutoutiao", "趣头条");
        mappings.put("wangyixinwen", "网易新闻");
        mappings.put("wangyiyunyinyue", "网易云音乐");
        mappings.put("ximalaya", "喜马拉雅");
        mappings.put("yangcong", "洋葱");
        mappings.put("yitao", "一淘");
        
        String searchName = mappings.getOrDefault(dirName, dirName);
        
        try {
            String sql = "SELECT id, channel_name FROM ads.channel WHERE channel_name LIKE ? AND status = 1 LIMIT 1";
            List<Map<String, Object>> results = adsJdbcTemplate.queryForList(sql, "%" + searchName + "%");
            
            if (!results.isEmpty()) {
                Map<String, Object> channel = results.get(0);
                Long id = ((Number) channel.get("id")).longValue();
                String channelName = (String) channel.get("channel_name");
                System.out.println("  ✓ 通过映射找到channel: " + channelName + " (ID: " + id + ")");
                return id;
            }
        } catch (Exception e) {
            // 忽略异常
        }
        
        return null;
    }

    /**
     * 处理单个文件
     */
    private boolean processFile(Path file, Long channelId, String dirName) throws IOException {
        String fileName = file.getFileName().toString();
        System.out.println("  处理文件: " + fileName);
        
        // 检查文件大小
        long fileSize = Files.size(file);
        if (fileSize > MAX_FILE_SIZE) {
            System.out.println("    ⚠️  文件过大，跳过: " + fileSize + " bytes");
            return false;
        }
        
        // 获取文件扩展名
        String fileExt = getFileExtension(fileName);
        String title = fileName; // 使用文件名作为标题
        
        // 判断是否为txt文件且包含URL
        if ("txt".equalsIgnoreCase(fileExt)) {
            String content = new String(Files.readAllBytes(file), "UTF-8");
            String url = extractUrl(content);
            
            if (url != null) {
                // 作为URL类型文档导入
                return insertUrlDocument(title, url, fileExt, channelId);
            }
        }
        
        // 作为FILE类型文档导入
        return insertFileDocument(file, title, fileExt, channelId);
    }

    /**
     * 从文本内容中提取URL
     */
    private String extractUrl(String content) {
        Matcher matcher = URL_PATTERN.matcher(content);
        if (matcher.find()) {
            return matcher.group();
        }
        return null;
    }

    /**
     * 插入URL类型文档
     */
    private boolean insertUrlDocument(String title, String url, String fileType, Long channelId) {
        try {
            // 检查是否已存在
            if (documentExists(title, channelId)) {
                System.out.println("    ⚠️  文档已存在，跳过: " + title);
                return false;
            }
            
            String sql = "INSERT INTO documents " +
                    "(title, description, document_type, url, file_name, file_type, " +
                    "entity_type, entity_id, creator, editor, status) " +
                    "VALUES (?, ?, 'URL', ?, ?, ?, 'channel', ?, 'system', 'system', 1)";
            
            int rows = adsJdbcTemplate.update(sql,
                    title,
                    "", // description
                    url,
                    title,
                    fileType,
                    channelId
            );
            
            if (rows > 0) {
                System.out.println("    ✓ URL文档导入成功: " + title);
                return true;
            } else {
                System.out.println("    ❌ URL文档导入失败: " + title);
                return false;
            }
        } catch (Exception e) {
            System.err.println("    ❌ 插入URL文档异常: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 插入FILE类型文档
     */
    private boolean insertFileDocument(Path file, String title, String fileExt, Long channelId) throws IOException {
        try {
            // 检查是否已存在
            if (documentExists(title, channelId)) {
                System.out.println("    ⚠️  文档已存在，跳过: " + title);
                return false;
            }
            
            byte[] fileContent = Files.readAllBytes(file);
            long fileSize = fileContent.length;
            String mimeType = getMimeType(fileExt);
            
            String sql = "INSERT INTO documents " +
                    "(title, description, document_type, file_name, file_content, file_size, file_type, mime_type, " +
                    "entity_type, entity_id, creator, editor, status) " +
                    "VALUES (?, ?, 'FILE', ?, ?, ?, ?, ?, 'channel', ?, 'system', 'system', 1)";
            
            int rows = adsJdbcTemplate.update(sql,
                    title,
                    "", // description
                    title,
                    fileContent,
                    fileSize,
                    fileExt,
                    mimeType,
                    channelId
            );
            
            if (rows > 0) {
                System.out.println("    ✓ 文件文档导入成功: " + title + " (" + formatFileSize(fileSize) + ")");
                return true;
            } else {
                System.out.println("    ❌ 文件文档导入失败: " + title);
                return false;
            }
        } catch (Exception e) {
            System.err.println("    ❌ 插入文件文档异常: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 检查文档是否已存在
     */
    private boolean documentExists(String title, Long channelId) {
        try {
            String sql = "SELECT COUNT(*) FROM documents WHERE title = ? AND entity_type = 'channel' AND entity_id = ? AND status = 1";
            Integer count = adsJdbcTemplate.queryForObject(sql, Integer.class, title, channelId);
            return count != null && count > 0;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 获取文件扩展名
     */
    private String getFileExtension(String fileName) {
        int lastDot = fileName.lastIndexOf('.');
        if (lastDot > 0 && lastDot < fileName.length() - 1) {
            return fileName.substring(lastDot + 1).toLowerCase();
        }
        return "";
    }

    /**
     * 获取MIME类型
     */
    private String getMimeType(String fileExt) {
        return MIME_TYPES.getOrDefault(fileExt.toLowerCase(), "application/octet-stream");
    }

    /**
     * 格式化文件大小
     */
    private String formatFileSize(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        } else if (bytes < 1024 * 1024) {
            return String.format("%.2f KB", bytes / 1024.0);
        } else {
            return String.format("%.2f MB", bytes / (1024.0 * 1024.0));
        }
    }
}
