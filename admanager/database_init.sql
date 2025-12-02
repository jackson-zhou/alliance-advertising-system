-- 创建数据库
CREATE DATABASE IF NOT EXISTS almonds CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE almonds;

-- 创建公司表
CREATE TABLE IF NOT EXISTS companies (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    company_id VARCHAR(50) UNIQUE NOT NULL,
    company_name VARCHAR(255) NOT NULL,
    status VARCHAR(20) DEFAULT 'ACTIVE',
    contact_person VARCHAR(100),
    contact_phone VARCHAR(20),
    contact_email VARCHAR(100),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- 创建渠道表
CREATE TABLE IF NOT EXISTS channels (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    channel_id VARCHAR(50) UNIQUE NOT NULL,
    channel_name VARCHAR(255) NOT NULL,
    channel_type VARCHAR(50),
    status VARCHAR(20) DEFAULT 'ACTIVE',
    description TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- 创建广告表
CREATE TABLE IF NOT EXISTS ads (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    ad_name VARCHAR(255) NOT NULL,
    ad_id VARCHAR(50) UNIQUE NOT NULL,
    company_id VARCHAR(50),
    company_name VARCHAR(255),
    channel_id VARCHAR(50),
    channel_name VARCHAR(255),
    status VARCHAR(20) DEFAULT 'ACTIVE',
    budget DECIMAL(10,2),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_company_id (company_id),
    INDEX idx_channel_id (channel_id),
    INDEX idx_status (status)
);

-- 创建点击记录表
CREATE TABLE IF NOT EXISTS click_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    ad_id VARCHAR(50),
    channel_id VARCHAR(50),
    company_id VARCHAR(50),
    click_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    ip_address VARCHAR(45),
    user_agent TEXT,
    referer TEXT,
    conversion BOOLEAN DEFAULT FALSE,
    conversion_time TIMESTAMP NULL,
    INDEX idx_ad_id (ad_id),
    INDEX idx_click_time (click_time),
    INDEX idx_conversion (conversion)
);

-- 创建财务数据表
CREATE TABLE IF NOT EXISTS finance_data (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    company_id VARCHAR(50),
    ad_id VARCHAR(50),
    channel_id VARCHAR(50),
    date DATE,
    spend DECIMAL(10,2) DEFAULT 0.00,
    revenue DECIMAL(10,2) DEFAULT 0.00,
    profit DECIMAL(10,2) DEFAULT 0.00,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_company_id (company_id),
    INDEX idx_date (date)
);

-- 创建用户表
CREATE TABLE IF NOT EXISTS t_s_base_user (
    ID VARCHAR(32) PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(100),
    realname VARCHAR(50),
    status SMALLINT DEFAULT 1,
    departid VARCHAR(32),
    delete_flag SMALLINT DEFAULT 0,
    browser VARCHAR(20),
    userkey VARCHAR(200),
    activitisync SMALLINT DEFAULT 0,
    signature LONGBLOB,
    INDEX idx_username (username),
    INDEX idx_status (status)
);

-- 插入测试数据
INSERT INTO companies (company_id, company_name, status, contact_person, contact_phone, contact_email) VALUES
('001', '测试广告公司', 'ACTIVE', '张三', '13800138001', 'zhangsan@test.com'),
('002', '示例媒体公司', 'ACTIVE', '李四', '13800138002', 'lisi@example.com');

-- 插入测试用户数据
INSERT INTO t_s_base_user (ID, username, password, realname, status) VALUES
('1', 'admin', 'c44a471bd78cc6c2fea32b9fe028d30a', '系统管理员', 1),
('2', 'boss', 'c44a471bd78cc6c2fea32b9fe028d30a', '老板', 1),
('3', 'user', 'c44a471bd78cc6c2fea32b9fe028d30a', '普通用户', 1);

INSERT INTO channels (channel_id, channel_name, channel_type, status, description) VALUES
('CH001', '微博', 'SOCIAL_MEDIA', 'ACTIVE', '微博广告投放渠道'),
('CH002', '抖音', 'VIDEO', 'ACTIVE', '抖音短视频广告渠道'),
('CH003', '百度', 'SEARCH', 'ACTIVE', '百度搜索广告渠道');

INSERT INTO ads (ad_name, ad_id, company_id, company_name, channel_id, channel_name, status, budget) VALUES
('测试广告1', 'AD001', '001', '测试广告公司', 'CH001', '微博', 'ACTIVE', 10000.00),
('测试广告2', 'AD002', '001', '测试广告公司', 'CH002', '抖音', 'ACTIVE', 15000.00),
('示例广告', 'AD003', '002', '示例媒体公司', 'CH003', '百度', 'ACTIVE', 8000.00),
('品牌推广', 'AD004', '002', '示例媒体公司', 'CH001', '微博', 'ACTIVE', 20000.00);

-- 插入一些点击记录示例
INSERT INTO click_records (ad_id, channel_id, company_id, click_time, ip_address, conversion) VALUES
('AD001', 'CH001', '001', NOW() - INTERVAL 1 DAY, '192.168.1.100', FALSE),
('AD001', 'CH001', '001', NOW() - INTERVAL 2 DAY, '192.168.1.101', TRUE),
('AD002', 'CH002', '001', NOW() - INTERVAL 3 DAY, '192.168.1.102', FALSE),
('AD003', 'CH003', '002', NOW() - INTERVAL 4 DAY, '192.168.1.103', TRUE);

-- 插入财务数据示例
INSERT INTO finance_data (company_id, ad_id, channel_id, date, spend, revenue, profit) VALUES
('001', 'AD001', 'CH001', CURDATE() - INTERVAL 1 DAY, 500.00, 800.00, 300.00),
('001', 'AD002', 'CH002', CURDATE() - INTERVAL 1 DAY, 750.00, 1200.00, 450.00),
('002', 'AD003', 'CH003', CURDATE() - INTERVAL 1 DAY, 400.00, 600.00, 200.00),
('002', 'AD004', 'CH001', CURDATE() - INTERVAL 1 DAY, 1000.00, 1500.00, 500.00);

-- 显示创建的表
SHOW TABLES;

-- 显示各表的数据量
SELECT 'companies' as table_name, COUNT(*) as count FROM companies
UNION ALL
SELECT 'channels', COUNT(*) FROM channels
UNION ALL
SELECT 'ads', COUNT(*) FROM ads
UNION ALL
SELECT 'click_records', COUNT(*) FROM click_records
UNION ALL
SELECT 'finance_data', COUNT(*) FROM finance_data;
