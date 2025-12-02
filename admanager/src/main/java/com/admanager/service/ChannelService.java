package com.admanager.service;

import com.admanager.entity.Channel;
import com.admanager.repository.ChannelRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * 渠道服务层
 */
@Service
public class ChannelService {
    
    @Autowired
    private ChannelRepository channelRepository;
    
    @Autowired
    @Qualifier("adsJdbcTemplate")
    private JdbcTemplate adsJdbcTemplate;
    
    /**
     * 根据ID获取渠道
     * 从 ads 数据库查询
     */
    public Channel getById(Long id) {
        try {
            // 使用 ads 数据源查询
            String sql = "SELECT id, channel_id, channel_name, channel_type, status, description, json_data, created_at, updated_at FROM channel WHERE id = ?";
            return adsJdbcTemplate.queryForObject(sql, this::mapRowToChannel, id);
        } catch (Exception e) {
            System.err.println("从 ads 数据库查询 channel 失败: " + e.getMessage());
            return null;
        }
    }
    
    /**
     * 根据渠道ID获取渠道
     */
    public Channel findByChannelId(String channelId) {
        return channelRepository.findByChannelId(channelId);
    }
    
    /**
     * 保存渠道
     */
    public Channel save(Channel channel) {
        return channelRepository.save(channel);
    }
    
    /**
     * 将 ResultSet 映射为 Channel 对象
     */
    private Channel mapRowToChannel(ResultSet rs, int rowNum) throws SQLException {
        Channel channel = new Channel();
        channel.setId(rs.getLong("id"));
        channel.setChannelId(rs.getString("channel_id"));
        channel.setChannelName(rs.getString("channel_name"));
        channel.setChannelType(rs.getString("channel_type"));
        channel.setStatus(rs.getString("status"));
        channel.setDescription(rs.getString("description"));
        channel.setJsonData(rs.getString("json_data"));
        if (rs.getTimestamp("created_at") != null) {
            channel.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        }
        if (rs.getTimestamp("updated_at") != null) {
            channel.setUpdatedAt(rs.getTimestamp("updated_at").toLocalDateTime());
        }
        return channel;
    }
}

