-- ============================================
-- ALMONDS 数据库初始化脚本
-- 数据库名: almonds
-- 用途: 用户认证和文档管理数据库
-- ============================================

-- 创建数据库
CREATE DATABASE IF NOT EXISTS almonds CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE almonds;

-- ============================================
-- 1. 用户表 (t_s_base_user)
-- ============================================
CREATE TABLE IF NOT EXISTS t_s_base_user (
    ID VARCHAR(32) PRIMARY KEY COMMENT '主键ID',
    username VARCHAR(50) NOT NULL UNIQUE COMMENT '用户名',
    password VARCHAR(100) COMMENT '密码（加密）',
    realname VARCHAR(50) COMMENT '真实姓名',
    status SMALLINT DEFAULT 1 COMMENT '状态: 1-启用, 0-禁用',
    departid VARCHAR(32) COMMENT '部门ID',
    delete_flag SMALLINT DEFAULT 0 COMMENT '删除标志: 0-未删除, 1-已删除',
    browser VARCHAR(20) COMMENT '浏览器',
    userkey VARCHAR(200) COMMENT '用户密钥',
    activitisync SMALLINT DEFAULT 0 COMMENT 'Activiti同步标志',
    signature LONGBLOB COMMENT '签名',
    INDEX idx_username (username),
    INDEX idx_status (status),
    INDEX idx_delete_flag (delete_flag)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';

-- ============================================
-- 2. 文档管理表 (documents)
-- ============================================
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
    INDEX idx_create_time (create_time),
    INDEX idx_document_type (document_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='文档管理表';

-- ============================================
-- 插入测试用户数据
-- 密码: c44a471bd78cc6c2fea32b9fe028d30a (默认密码，实际使用时请修改)
-- ============================================
INSERT INTO t_s_base_user (ID, username, password, realname, status) VALUES
('1', 'admin', 'c44a471bd78cc6c2fea32b9fe028d30a', '系统管理员', 1),
('2', 'boss', 'c44a471bd78cc6c2fea32b9fe028d30a', '老板', 1),
('3', 'user', 'c44a471bd78cc6c2fea32b9fe028d30a', '普通用户', 1)
ON DUPLICATE KEY UPDATE username=VALUES(username);

-- ============================================
-- 显示创建的表
-- ============================================
SHOW TABLES;

-- ============================================
-- 显示各表的数据量
-- ============================================
SELECT 't_s_base_user' as table_name, COUNT(*) as count FROM t_s_base_user
UNION ALL
SELECT 'documents', COUNT(*) FROM documents;

