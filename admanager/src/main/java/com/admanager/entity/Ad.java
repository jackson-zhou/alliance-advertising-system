package com.admanager.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * 广告实体类
 */
@Entity
@Table(name = "ads")
public class Ad {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    // 使用现有的字段名，如果字段名不同，请根据实际数据库调整
    @Column(name = "ad_name")
    private String adName;
    
    @Column(name = "ad_id")
    private String adId;
    
    @Column(name = "company_id")
    private String companyId;
    
    @Column(name = "company_name")
    private String companyName;
    
    @Column(name = "channel_id")
    private String channelId;
    
    @Column(name = "channel_name")
    private String channelName;
    
    @Column(name = "status")
    private String status;
    
    @Column(name = "budget")
    private Double budget;
    
    @Column(name = "created_at")
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
    
    // 构造函数
    public Ad() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }
    
    public Ad(String adName, String adId) {
        this();
        this.adName = adName;
        this.adId = adId;
    }
    
    // Getter和Setter方法
    public Long getId() {
        return id;
    }
    
    public void setId(Long id) {
        this.id = id;
    }
    
    public String getAdName() {
        return adName;
    }
    
    public void setAdName(String adName) {
        this.adName = adName;
    }
    
    public String getAdId() {
        return adId;
    }
    
    public void setAdId(String adId) {
        this.adId = adId;
    }
    
    public String getCompanyId() {
        return companyId;
    }
    
    public void setCompanyId(String companyId) {
        this.companyId = companyId;
    }
    
    public String getCompanyName() {
        return companyName;
    }
    
    public void setCompanyName(String companyName) {
        this.companyName = companyName;
    }
    
    public String getChannelId() {
        return channelId;
    }
    
    public void setChannelId(String channelId) {
        this.channelId = channelId;
    }
    
    public String getChannelName() {
        return channelName;
    }
    
    public void setChannelName(String channelName) {
        this.channelName = channelName;
    }
    
    public String getStatus() {
        return status;
    }
    
    public void setStatus(String status) {
        this.status = status;
    }
    
    public Double getBudget() {
        return budget;
    }
    
    public void setBudget(Double budget) {
        this.budget = budget;
    }
    
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
    
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
    
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
    
    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
    
    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
