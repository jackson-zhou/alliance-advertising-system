-- 文档管理表（将文件内容存储在数据库中）
-- 用于广告主和媒体的对接文档管理

USE almonds;

CREATE TABLE IF NOT EXISTS documents (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    title VARCHAR(255) NOT NULL COMMENT '文档标题',
    description TEXT COMMENT '文档描述',
    
    -- 文档类型
    document_type VARCHAR(10) DEFAULT 'FILE' COMMENT '文档类型: FILE-文件, URL-链接',
    url VARCHAR(500) COMMENT '文档URL（当document_type为URL时使用）',
    
    -- 文件信息（当document_type为FILE时使用）
    file_name VARCHAR(255) COMMENT '原始文件名',
    file_content LONGBLOB COMMENT '文件内容（存储在数据库中）',
    file_size BIGINT COMMENT '文件大小(字节)',
    file_type VARCHAR(50) COMMENT '文件类型(pdf, doc, xlsx等)',
    mime_type VARCHAR(100) COMMENT 'MIME类型',
    
    -- 关联信息
    entity_type VARCHAR(50) NOT NULL COMMENT '关联类型: company(广告主), channel(媒体), ad-promotion-external(广告外投)',
    entity_id BIGINT NOT NULL COMMENT '关联实体ID(对应广告主或媒体的ID)',
    
    -- 统计信息
    download_count INT DEFAULT 0 COMMENT '下载次数',
    
    -- 审计字段
    creator VARCHAR(50) COMMENT '创建人',
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    editor VARCHAR(50) COMMENT '最后编辑人',
    edit_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '编辑时间',
    status SMALLINT DEFAULT 1 COMMENT '状态: 1-正常, 0-已删除',
    
    INDEX idx_entity (entity_type, entity_id, status),
    INDEX idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='文档管理表';

-- 显示表结构
DESC documents;

-- 显示创建的表
SHOW TABLES LIKE 'documents';

