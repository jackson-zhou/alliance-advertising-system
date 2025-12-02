package com.admanager.repository;

import com.admanager.entity.Ad;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 广告数据访问接口
 */
@Repository
public interface AdRepository extends JpaRepository<Ad, Long> {
    
    /**
     * 根据广告ID查找广告
     */
    Ad findByAdId(String adId);
    
    /**
     * 根据公司ID查找广告列表
     */
    List<Ad> findByCompanyId(String companyId);
    
    /**
     * 根据渠道ID查找广告列表
     */
    List<Ad> findByChannelId(String channelId);
    
    /**
     * 根据状态查找广告列表
     */
    List<Ad> findByStatus(String status);
    
    /**
     * 根据用户代码查找广告列表（模拟原系统接口）
     */
    @Query("SELECT a FROM Ad a WHERE a.companyId = :userCode OR a.channelId = :userCode")
    List<Ad> findByUserCode(@Param("userCode") String userCode);
    
    /**
     * 根据广告名称模糊查询
     */
    List<Ad> findByAdNameContaining(String adName);
    
    /**
     * 根据公司名称模糊查询
     */
    List<Ad> findByCompanyNameContaining(String companyName);
}
