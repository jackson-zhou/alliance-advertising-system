-- 文档表迁移脚本：扩展 entity_type 字段长度以支持广告外投类型
-- 执行此脚本前请备份数据库

USE almonds;

-- 修改 entity_type 字段长度，从 VARCHAR(20) 扩展到 VARCHAR(50)
-- 这样可以支持 'ad-promotion-external' (19个字符) 以及其他可能的实体类型
ALTER TABLE documents 
MODIFY COLUMN entity_type VARCHAR(50) NOT NULL COMMENT '关联类型: company(广告主), channel(媒体), ad-promotion-external(广告外投)';

-- 显示修改后的表结构
DESC documents;

