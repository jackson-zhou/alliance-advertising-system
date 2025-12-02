package com.admanager.repository;

import com.admanager.entity.Channel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 渠道数据访问接口
 */
@Repository
public interface ChannelRepository extends JpaRepository<Channel, Long> {
    
    /**
     * 根据渠道ID查找渠道
     */
    Channel findByChannelId(String channelId);
    
    /**
     * 根据渠道类型查找渠道列表
     */
    List<Channel> findByChannelType(String channelType);
    
    /**
     * 根据状态查找渠道列表
     */
    List<Channel> findByStatus(String status);
    
    /**
     * 根据用户代码查找渠道列表（模拟原系统接口）
     */
    @Query("SELECT c FROM Channel c WHERE c.channelId = :userCode")
    List<Channel> findByUserCode(@Param("userCode") String userCode);
    
    /**
     * 根据渠道名称模糊查询
     */
    List<Channel> findByChannelNameContaining(String channelName);
    
    /**
     * 根据描述模糊查询
     */
    List<Channel> findByDescriptionContaining(String description);
}
