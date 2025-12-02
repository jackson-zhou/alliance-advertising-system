# 文档URL支持功能说明

## 功能概述

为广告主文档管理功能新增了URL链接支持，现在可以支持两种文档类型：
1. **FILE（文件类型）**：上传文件到数据库存储
2. **URL（链接类型）**：添加外部链接，点击后在浏览器中打开

## 数据库迁移

### 1. 修改现有表结构

如果已经部署了系统，需要执行以下SQL脚本：

```bash
mysql -u root -p almonds < database_documents_table_migration.sql
```

或者手动执行：

```sql
USE almonds;

-- 1. 添加文档类型字段
ALTER TABLE documents 
ADD COLUMN document_type VARCHAR(10) DEFAULT 'FILE' COMMENT '文档类型: FILE-文件, URL-链接' AFTER description,
ADD COLUMN url VARCHAR(500) COMMENT '文档URL（当document_type为URL时使用）' AFTER document_type;

-- 2. 修改现有字段，使文件相关字段可为空
ALTER TABLE documents 
MODIFY COLUMN file_name VARCHAR(255) COMMENT '原始文件名',
MODIFY COLUMN file_content LONGBLOB COMMENT '文件内容（存储在数据库中）';

-- 3. 为现有数据设置默认文档类型
UPDATE documents SET document_type = 'FILE' WHERE document_type IS NULL;

-- 显示修改后的表结构
DESC documents;
```

### 2. 新部署环境

如果是新部署，直接使用更新后的建表脚本：

```bash
mysql -u root -p almonds < database_documents_table.sql
```

## 后端变更

### 1. DocumentController.java

- 修改了 `uploadDocument()` 方法，支持两种文档类型
- 修改了 `listDocuments()` 方法，返回文档类型和URL字段
- 修改了 `downloadDocument()` 方法，URL类型直接重定向

### 新增参数
- `documentType`：文档类型（FILE或URL）
- `url`：当documentType为URL时的链接地址
- `file`：当documentType为FILE时的文件（可选）

## 前端变更

### 1. company_detail.html

- 新增了文档类型切换按钮（上传文件 / URL链接）
- 根据选择的类型显示不同的输入框
- URL类型文档显示🔗图标和"链接"标识
- 操作按钮：URL类型显示"打开"按钮，文件类型显示"预览"和"下载"按钮

### 新增JavaScript函数
- `switchDocType(type)`：切换文档类型
- `openUrlDocument(url)`：在新窗口打开URL
- `generateDocumentActions(doc, isUrl)`：根据文档类型生成操作按钮

## 使用方法

### 1. 添加文件类型文档
1. 点击"添加文档"
2. 选择"📁 上传文件"（默认）
3. 输入文档标题
4. 选择文件
5. 点击"提交"

### 2. 添加URL链接文档
1. 点击"添加文档"
2. 选择"🔗 URL链接"
3. 输入文档标题
4. 输入完整的URL地址（如：https://example.com/document.pdf）
5. 点击"提交"

## 文档列表显示

- **文件类型**：
  - 显示文件图标
  - 显示文件大小
  - 操作：预览、下载、删除

- **URL类型**：
  - 显示🔗图标
  - 显示"链接"标识
  - 操作：打开、删除

## 注意事项

1. **数据库备份**：执行迁移前请务必备份数据库
2. **现有数据**：现有文档将自动设置为FILE类型，不受影响
3. **URL验证**：前端和后端都会验证URL格式
4. **文件大小限制**：文件上传仍然限制在10MB以内
5. **URL长度**：URL字段限制在500字符以内

## 兼容性

- ✅ 向后兼容：现有FILE类型文档功能完全保留
- ✅ 新增功能：支持URL类型文档
- ✅ 查询兼容：列表查询返回新增字段
- ✅ 下载兼容：URL类型使用302重定向

## 测试建议

1. 测试添加文件类型文档
2. 测试添加URL类型文档
3. 测试文档列表显示
4. 测试URL链接打开功能
5. 测试文件预览和下载功能
6. 测试删除功能

## 相关文件

- `database_documents_table_migration.sql` - 数据库迁移脚本
- `database_documents_table.sql` - 更新的建表脚本
- `src/main/java/com/admanager/controller/DocumentController.java` - 后端控制器
- `src/main/resources/templates/cgauto/company_detail.html` - 前端页面


