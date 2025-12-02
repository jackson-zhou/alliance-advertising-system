# 文档管理功能使用说明

## 功能概述

为广告主和媒体页面新增了对接文档管理功能，支持文档的上传、下载、查看和删除。文档内容直接存储在数据库中，无需额外的文件系统管理。

## 实现说明

### 1. 数据库表结构

执行以下SQL脚本创建文档管理表：

```bash
mysql -u root -p < database_documents_table.sql
```

或手动执行：
```sql
USE almonds;

CREATE TABLE IF NOT EXISTS documents (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(255) NOT NULL COMMENT '文档标题',
    description TEXT COMMENT '文档描述',
    file_name VARCHAR(255) NOT NULL COMMENT '原始文件名',
    file_content LONGBLOB NOT NULL COMMENT '文件内容',
    file_size BIGINT COMMENT '文件大小(字节)',
    file_type VARCHAR(50) COMMENT '文件类型(pdf, doc, xlsx等)',
    mime_type VARCHAR(100) COMMENT 'MIME类型',
    entity_type VARCHAR(20) NOT NULL COMMENT '关联类型: company 或 channel',
    entity_id BIGINT NOT NULL COMMENT '关联实体ID',
    download_count INT DEFAULT 0 COMMENT '下载次数',
    creator VARCHAR(50) COMMENT '创建人',
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    editor VARCHAR(50) COMMENT '最后编辑人',
    edit_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    status SMALLINT DEFAULT 1 COMMENT '状态: 1-正常, 0-已删除',
    INDEX idx_entity (entity_type, entity_id, status),
    INDEX idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

### 2. 后端实现

新增了以下文件和修改：

#### 文件列表
- `src/main/java/com/admanager/controller/DocumentController.java` - 文档管理控制器
- `src/main/java/com/admanager/config/WebConfig.java` - 添加API白名单
- `src/main/resources/templates/cgauto/company_list.html` - 广告主页面添加文档管理
- `src/main/resources/templates/cgauto/channel_list.html` - 媒体页面添加文档管理

#### API接口

**文档上传**
```
POST /api/documents/upload
参数：
  - file: MultipartFile (文件)
  - entityType: String (company/channel)
  - entityId: Long (实体ID)
  - title: String (文档标题)
  - description: String (可选，文档描述)
限制：文件大小最大10MB
```

**文档列表**
```
GET /api/documents/list
参数：
  - entityType: String (company/channel)
  - entityId: Long (实体ID)
返回：文档列表（不包含文件内容）
```

**文档下载**
```
GET /api/documents/download/{id}
返回：文件流
```

**文档删除**
```
POST /api/documents/delete/{id}
说明：软删除，将status设为0
```

### 3. 前端功能

#### 广告主页面（company_list.html）

在查看/编辑广告主时，模态框中新增"对接文档"标签页：
- **基本信息**：原有的广告主信息
- **对接文档**：文档管理功能
  - 上传文档按钮
  - 文档列表展示（文件名、大小、上传时间、下载次数）
  - 下载/删除操作

#### 媒体页面（channel_list.html）

在查看/编辑媒体时，功能与广告主页面相同。

## 使用方式

### 1. 上传文档

1. 打开广告主或媒体的查看/编辑页面
2. 点击"对接文档"标签
3. 点击"📤 上传文档"按钮
4. 选择文件（支持PDF、Word、Excel等格式，最大10MB）
5. 输入文档标题
6. 系统自动上传并刷新文档列表

### 2. 下载文档

在文档列表中点击"下载"按钮即可下载文件。

### 3. 删除文档

在文档列表中点击"删除"按钮，确认后删除文档（软删除）。

## 技术特点

### 优点
1. ✅ **无文件系统依赖**：文档存储在数据库中，部署简单
2. ✅ **数据完整性**：数据库备份时文档也一起备份
3. ✅ **事务一致性**：删除记录时文档也会一起处理
4. ✅ **无需额外配置**：不需要配置文件存储目录和权限
5. ✅ **集成度高**：直接集成在现有页面中，用户体验良好

### 限制
1. ⚠️ **文件大小限制**：单个文件最大10MB（可调整）
2. ⚠️ **数据库体积**：大量文档会增加数据库体积（建议定期清理）

## 配置说明

### 修改文件大小限制

在 `DocumentController.java` 中修改：
```java
long maxSize = 10 * 1024 * 1024; // 改为你需要的大小
```

同时在前端页面中同步修改提示文本。

### 修改允许的文件类型

目前支持所有文件类型，如需限制，可在 `DocumentController.java` 的 `uploadDocument` 方法中添加文件类型验证。

## 测试建议

1. 上传各种格式的文档（PDF、Word、Excel等）
2. 测试大文件上传（接近10MB）
3. 测试下载功能，确认文件完整性
4. 测试删除功能
5. 测试在不同广告主/媒体之间切换查看文档

## 故障排查

### 上传失败
1. 检查文件大小是否超过10MB
2. 检查数据库连接是否正常
3. 查看浏览器控制台错误信息

### 下载失败
1. 检查文档ID是否存在
2. 检查文档状态是否为正常（status=1）
3. 查看服务器日志

### 文档列表为空
1. 确认已切换到"对接文档"标签
2. 检查entityType和entityId参数是否正确
3. 查看浏览器网络请求

## 后续优化建议

1. 添加文档分类功能
2. 添加文档版本管理
3. 添加文档权限控制（公开/私有）
4. 添加文档预览功能
5. 添加批量上传功能
6. 添加文档搜索功能
7. 考虑使用对象存储（如OSS）存储大文件

## 技术栈

- 后端：Spring Boot 3.5.0 + JDBC
- 前端：原生JavaScript + HTML5
- 数据库：MySQL 8.0+
- 文件处理：Spring MultipartFile

## 联系方式

如有问题请联系开发团队。

