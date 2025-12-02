-- ============================================
-- ADS 数据库初始化脚本
-- 数据库名: ads
-- 用途: 广告系统主数据库
-- ============================================

-- 创建数据库
CREATE DATABASE IF NOT EXISTS ads CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE ads;

-- ============================================
-- 1. 渠道表 (channel)
-- ============================================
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

-- ============================================
-- 2. 广告主表 (companies)
-- ============================================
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

-- ============================================
-- 3. 广告表 (ads)
-- ============================================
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

-- ============================================
-- 4. 点击记录表 (click_record)
-- 注意：实际使用中按日分表，格式为 click_record_YYYYMMDD
-- 这里创建基础表结构作为模板
-- ============================================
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

-- ============================================
-- 5. 转化记录表 (convert_record)
-- ============================================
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

-- ============================================
-- 6. 注意事项表 (notes)
-- ============================================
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

-- ============================================
-- 7. 用户广告授权关联表 (auth_user_ad)
-- ============================================
CREATE TABLE IF NOT EXISTS auth_user_ad (
    id INT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    user_code VARCHAR(50) NOT NULL COMMENT '用户代码（如：xinmeijinfeng, dingyouyuansu等）',
    ad_id INT NOT NULL COMMENT '广告ID（关联ads.id）',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_user_ad (user_code, ad_id) COMMENT '用户和广告的唯一约束',
    INDEX idx_user_code (user_code) COMMENT '用户代码索引',
    INDEX idx_ad_id (ad_id) COMMENT '广告ID索引',
    INDEX idx_create_time (create_time) COMMENT '创建时间索引'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='授权用户广告关联表';

-- ============================================
-- 插入测试数据（可选）
-- ============================================

-- 插入测试渠道数据
INSERT INTO channel (channel_id, channel_name, channel_type, status, description) VALUES
('CH001', '微博', 'SOCIAL_MEDIA', 'ACTIVE', '微博广告投放渠道'),
('CH002', '抖音', 'VIDEO', 'ACTIVE', '抖音短视频广告渠道'),
('CH003', '百度', 'SEARCH', 'ACTIVE', '百度搜索广告渠道')
ON DUPLICATE KEY UPDATE channel_name=VALUES(channel_name);

-- 插入测试广告主数据
INSERT INTO companies (company_id, company_name, status, contact_person, contact_phone, contact_email) VALUES
('001', '测试广告公司', 'ACTIVE', '张三', '13800138001', 'zhangsan@test.com'),
('002', '示例媒体公司', 'ACTIVE', '李四', '13800138002', 'lisi@example.com')
ON DUPLICATE KEY UPDATE company_name=VALUES(company_name);

-- 插入测试广告数据
INSERT INTO ads (ad_name, ad_id, company_id, company_name, channel_id, channel_name, status, budget) VALUES
('测试广告1', 'AD001', '001', '测试广告公司', 'CH001', '微博', 'ACTIVE', 10000.00),
('测试广告2', 'AD002', '001', '测试广告公司', 'CH002', '抖音', 'ACTIVE', 15000.00),
('示例广告', 'AD003', '002', '示例媒体公司', 'CH003', '百度', 'ACTIVE', 8000.00),
('品牌推广', 'AD004', '002', '示例媒体公司', 'CH001', '微博', 'ACTIVE', 20000.00)
ON DUPLICATE KEY UPDATE ad_name=VALUES(ad_name);

-- ============================================
-- 显示创建的表
-- ============================================
SHOW TABLES;

-- ============================================
-- 显示各表的数据量
-- ============================================
SELECT 'channel' as table_name, COUNT(*) as count FROM channel
UNION ALL
SELECT 'companies', COUNT(*) FROM companies
UNION ALL
SELECT 'ads', COUNT(*) FROM ads
UNION ALL
SELECT 'click_record', COUNT(*) FROM click_record
UNION ALL
SELECT 'convert_record', COUNT(*) FROM convert_record
UNION ALL
SELECT 'notes', COUNT(*) FROM notes
UNION ALL
SELECT 'auth_user_ad', COUNT(*) FROM auth_user_ad;

