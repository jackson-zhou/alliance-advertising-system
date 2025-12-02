-- 文档表迁移脚本：支持URL链接类型
-- 执行此脚本前请备份数据库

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

