-- 创建注意事项表
-- 用于存储各种实体的注意事项，支持Markdown格式

CREATE TABLE IF NOT EXISTS ads.notes (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    entity_type VARCHAR(50) NOT NULL COMMENT '实体类型: company, channel, advertisement, promotion',
    entity_id BIGINT NOT NULL COMMENT '实体ID',
    title VARCHAR(255) COMMENT '注意事项标题',
    content TEXT COMMENT '注意事项内容(Markdown格式)',
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_entity (entity_type, entity_id),
    INDEX idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='注意事项表';

-- 插入一些示例数据（可选）
-- INSERT INTO ads.notes (entity_type, entity_id, title, content) VALUES
-- ('company', 1, '注意事项', '# 重要提醒\n\n- 请定期检查广告投放效果\n- 注意预算控制\n- 及时调整策略'),
-- ('company', 2, '注意事项', '## 投放注意事项\n\n1. **预算管理**: 每日预算不超过1000元\n2. **时段控制**: 避开高峰期投放\n3. **关键词**: 定期更新关键词列表');
