-- 创建授权用户广告关联表
-- 该表用于存储用户和广告的授权关系
-- 数据库: ads

USE ads;

CREATE TABLE IF NOT EXISTS auth_user_ad (
    id INT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    user_code VARCHAR(50) NOT NULL COMMENT '用户代码（如：xinmeijinfeng, dingyouyuansu等）',
    ad_id INT NOT NULL COMMENT '广告ID（关联advertisement.id）',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_user_ad (user_code, ad_id) COMMENT '用户和广告的唯一约束',
    INDEX idx_user_code (user_code) COMMENT '用户代码索引',
    INDEX idx_ad_id (ad_id) COMMENT '广告ID索引',
    INDEX idx_create_time (create_time) COMMENT '创建时间索引'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='授权用户广告关联表';

