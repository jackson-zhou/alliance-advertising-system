-- ============================================
-- 完整数据库初始化脚本
-- 用途: 一键初始化所有数据库
-- 说明: 本脚本会初始化 ads 和 almonds 两个数据库
-- 使用方法: mysql -u root -p < database_init_all.sql
-- ============================================

-- ============================================
-- ADS 数据库初始化
-- ============================================

-- 创建数据库
CREATE DATABASE IF NOT EXISTS ads CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE ads;

-- 1. 渠道表 (channel)
CREATE TABLE IF NOT EXISTS channel (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    channel_id VARCHAR(50) UNIQUE NOT NULL COMMENT '渠道ID',
    channel_name VARCHAR(255) NOT NULL COMMENT '渠道名称',
    channel_type VARCHAR(50) COMMENT '渠道类型',
    status VARCHAR(20) DEFAULT 'ACTIVE' COMMENT '状态',
    description VARCHAR(500) COMMENT '描述',
    json_data TEXT COMMENT 'JSON配置数据（用于存储回调模板配置等）',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_channel_id (channel_id),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='渠道表';

-- 2. 广告主表 (companies)
CREATE TABLE IF NOT EXISTS companies (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    company_id VARCHAR(50) UNIQUE NOT NULL COMMENT '广告主ID',
    company_name VARCHAR(255) NOT NULL COMMENT '广告主名称',
    status VARCHAR(20) DEFAULT 'ACTIVE' COMMENT '状态',
    contact_person VARCHAR(100) COMMENT '联系人',
    contact_phone VARCHAR(20) COMMENT '联系电话',
    contact_email VARCHAR(100) COMMENT '联系邮箱',
    json_data TEXT COMMENT 'JSON扩展数据',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_company_id (company_id),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='广告主表';

-- 3. 广告表 (ads)
CREATE TABLE IF NOT EXISTS ads (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    ad_name VARCHAR(255) NOT NULL COMMENT '广告名称',
    ad_id VARCHAR(50) UNIQUE NOT NULL COMMENT '广告ID',
    company_id VARCHAR(50) COMMENT '广告主ID',
    company_name VARCHAR(255) COMMENT '广告主名称',
    channel_id VARCHAR(50) COMMENT '渠道ID',
    channel_name VARCHAR(255) COMMENT '渠道名称',
    status VARCHAR(20) DEFAULT 'ACTIVE' COMMENT '状态',
    budget DECIMAL(10,2) COMMENT '预算',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_company_id (company_id),
    INDEX idx_channel_id (channel_id),
    INDEX idx_status (status),
    INDEX idx_ad_id (ad_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='广告表';

-- 4. 点击记录表 (click_record)
CREATE TABLE IF NOT EXISTS click_record (
    id VARCHAR(255) PRIMARY KEY COMMENT '点击ID（主键）',
    ad_id BIGINT COMMENT '广告ID',
    channel_id BIGINT COMMENT '渠道ID',
    channel_creator VARCHAR(100) COMMENT '渠道创建者',
    ad_creator VARCHAR(100) COMMENT '广告创建者',
    trace_type VARCHAR(20) COMMENT '追踪方式: ASYNC-异步, REDIRECT-302跳转',
    ip VARCHAR(50) COMMENT 'IP地址',
    mac VARCHAR(50) COMMENT '设备ID (iOS:IDFA, Android:IMEI)',
    param_json TEXT COMMENT '参数JSON',
    click_status INT DEFAULT 0 COMMENT '点击状态: 0-收到, 1-未转化, 2-已转化, 3-已核减',
    retry_times INT DEFAULT 0 COMMENT '重试次数',
    edit_time TIMESTAMP NULL COMMENT '编辑时间',
    editor VARCHAR(100) COMMENT '编辑人',
    status BOOLEAN DEFAULT TRUE COMMENT '状态',
    json_data TEXT COMMENT 'JSON扩展数据',
    click_url TEXT COMMENT '点击URL',
    click_resp TEXT COMMENT '点击响应',
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX idx_ad_id (ad_id),
    INDEX idx_channel_id (channel_id),
    INDEX idx_create_time (create_time),
    INDEX idx_click_status (click_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='点击记录表（按日分表模板）';

-- 5. 转化记录表 (convert_record)
CREATE TABLE IF NOT EXISTS convert_record (
    click_id VARCHAR(255) PRIMARY KEY COMMENT '点击ID（主键）',
    click_time TIMESTAMP NULL COMMENT '点击时间',
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    channel_id BIGINT COMMENT '渠道ID',
    ad_id BIGINT COMMENT '广告ID',
    channel_creator VARCHAR(100) COMMENT '渠道创建者',
    ad_creator VARCHAR(100) COMMENT '广告创建者',
    callback TEXT COMMENT '回调URL',
    convert_status INT DEFAULT 0 COMMENT '转化状态: 0-收到, 1-已转化, 2-已通知渠道, 3-已核减',
    retry_times INT DEFAULT 0 COMMENT '重试次数',
    edit_time TIMESTAMP NULL COMMENT '编辑时间',
    editor VARCHAR(100) COMMENT '编辑人',
    status BOOLEAN DEFAULT TRUE COMMENT '状态',
    json_data TEXT COMMENT 'JSON扩展数据',
    convert_type INT COMMENT '转化类型',
    INDEX idx_channel_id (channel_id),
    INDEX idx_ad_id (ad_id),
    INDEX idx_create_time (create_time),
    INDEX idx_convert_status (convert_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='转化记录表';

-- 6. 注意事项表 (notes)
CREATE TABLE IF NOT EXISTS notes (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    entity_type VARCHAR(50) NOT NULL COMMENT '实体类型: company, channel, advertisement, promotion',
    entity_id BIGINT NOT NULL COMMENT '实体ID',
    title VARCHAR(255) COMMENT '注意事项标题',
    content TEXT COMMENT '注意事项内容(Markdown格式)',
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_entity (entity_type, entity_id),
    INDEX idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='注意事项表';

-- 7. 用户广告授权关联表 (auth_user_ad)
CREATE TABLE IF NOT EXISTS auth_user_ad (
    id INT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    user_code VARCHAR(50) NOT NULL COMMENT '用户代码',
    ad_id INT NOT NULL COMMENT '广告ID（关联ads.id）',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_user_ad (user_code, ad_id),
    INDEX idx_user_code (user_code),
    INDEX idx_ad_id (ad_id),
    INDEX idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='授权用户广告关联表';

-- 插入测试数据
INSERT INTO channel (channel_id, channel_name, channel_type, status, description) VALUES
('CH001', '微博', 'SOCIAL_MEDIA', 'ACTIVE', '微博广告投放渠道'),
('CH002', '抖音', 'VIDEO', 'ACTIVE', '抖音短视频广告渠道'),
('CH003', '百度', 'SEARCH', 'ACTIVE', '百度搜索广告渠道')
ON DUPLICATE KEY UPDATE channel_name=VALUES(channel_name);

INSERT INTO companies (company_id, company_name, status, contact_person, contact_phone, contact_email) VALUES
('001', '测试广告公司', 'ACTIVE', '张三', '13800138001', 'zhangsan@test.com'),
('002', '示例媒体公司', 'ACTIVE', '李四', '13800138002', 'lisi@example.com')
ON DUPLICATE KEY UPDATE company_name=VALUES(company_name);

INSERT INTO ads (ad_name, ad_id, company_id, company_name, channel_id, channel_name, status, budget) VALUES
('测试广告1', 'AD001', '001', '测试广告公司', 'CH001', '微博', 'ACTIVE', 10000.00),
('测试广告2', 'AD002', '001', '测试广告公司', 'CH002', '抖音', 'ACTIVE', 15000.00),
('示例广告', 'AD003', '002', '示例媒体公司', 'CH003', '百度', 'ACTIVE', 8000.00),
('品牌推广', 'AD004', '002', '示例媒体公司', 'CH001', '微博', 'ACTIVE', 20000.00)
ON DUPLICATE KEY UPDATE ad_name=VALUES(ad_name);

-- ============================================
-- ALMONDS 数据库初始化
-- ============================================

-- 创建数据库
CREATE DATABASE IF NOT EXISTS almonds CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE almonds;

-- 1. 用户表 (t_s_base_user)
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

-- 2. 文档管理表 (documents)
CREATE TABLE IF NOT EXISTS documents (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    title VARCHAR(255) NOT NULL COMMENT '文档标题',
    description TEXT COMMENT '文档描述',
    document_type VARCHAR(10) DEFAULT 'FILE' COMMENT '文档类型: FILE-文件, URL-链接',
    url VARCHAR(500) COMMENT '文档URL（当document_type为URL时使用）',
    file_name VARCHAR(255) COMMENT '原始文件名',
    file_content LONGBLOB COMMENT '文件内容（存储在数据库中）',
    file_size BIGINT COMMENT '文件大小(字节)',
    file_type VARCHAR(50) COMMENT '文件类型(pdf, doc, xlsx等)',
    mime_type VARCHAR(100) COMMENT 'MIME类型',
    entity_type VARCHAR(50) NOT NULL COMMENT '关联类型: company(广告主), channel(媒体), ad-promotion-external(广告外投)',
    entity_id BIGINT NOT NULL COMMENT '关联实体ID(对应广告主或媒体的ID)',
    download_count INT DEFAULT 0 COMMENT '下载次数',
    creator VARCHAR(50) COMMENT '创建人',
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    editor VARCHAR(50) COMMENT '最后编辑人',
    edit_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '编辑时间',
    status SMALLINT DEFAULT 1 COMMENT '状态: 1-正常, 0-已删除',
    INDEX idx_entity (entity_type, entity_id, status),
    INDEX idx_create_time (create_time),
    INDEX idx_document_type (document_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='文档管理表';

-- 插入测试用户数据
INSERT INTO t_s_base_user (ID, username, password, realname, status) VALUES
('1', 'admin', 'c44a471bd78cc6c2fea32b9fe028d30a', '系统管理员', 1),
('2', 'boss', 'c44a471bd78cc6c2fea32b9fe028d30a', '老板', 1),
('3', 'user', 'c44a471bd78cc6c2fea32b9fe028d30a', '普通用户', 1)
ON DUPLICATE KEY UPDATE username=VALUES(username);

-- ============================================
-- 初始化完成提示
-- ============================================
SELECT 'Database initialization completed!' as message;
SELECT 'ads database tables:' as info;
SHOW TABLES FROM ads;
SELECT 'almonds database tables:' as info;
SHOW TABLES FROM almonds;

