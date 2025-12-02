package com.admanager.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * 点击记录实体类
 * 注意：实际数据库表是按日分表的 click_record_${date}
 */
@Entity
@Table(name = "click_record")
public class ClickRecord {
    
    @Id
    @Column(name = "id", length = 255)
    private String id;
    
    @Column(name = "ad_id")
    private Long adId;
    
    @Column(name = "channel_id")
    private Long channelId;
    
    @Column(name = "mac", length = 50)
    private String mac;
    
    @Column(name = "ip", length = 50)
    private String ip;
    
    @Column(name = "click_status", length = 20)
    private String status;
    
    @Column(name = "param_json", columnDefinition = "TEXT")
    private String param;
    
    @Column(name = "click_url", columnDefinition = "TEXT")
    private String clickUrl;
    
    @Column(name = "json_data", columnDefinition = "TEXT")
    private String jsonData;
    
    @Column(name = "click_resp", columnDefinition = "TEXT")
    private String clickResp;
    
    @Column(name = "create_time")
    private LocalDateTime createTime;
    
    @Column(name = "update_time")
    private LocalDateTime updateTime;
    
    // 关联字段（非数据库字段）
    @Transient
    private String adName;
    
    @Transient
    private String channelName;
    
    // 构造函数
    public ClickRecord() {
        this.createTime = LocalDateTime.now();
        this.updateTime = LocalDateTime.now();
    }
    
    public ClickRecord(String id, Long adId, Long channelId) {
        this();
        this.id = id;
        this.adId = adId;
        this.channelId = channelId;
    }
    
    // Getter和Setter方法
    public String getId() {
        return id;
    }
    
    public void setId(String id) {
        this.id = id;
    }
    
    public Long getAdId() {
        return adId;
    }
    
    public void setAdId(Long adId) {
        this.adId = adId;
    }
    
    public Long getChannelId() {
        return channelId;
    }
    
    public void setChannelId(Long channelId) {
        this.channelId = channelId;
    }
    
    public String getMac() {
        return mac;
    }
    
    public void setMac(String mac) {
        this.mac = mac;
    }
    
    public String getIp() {
        return ip;
    }
    
    public void setIp(String ip) {
        this.ip = ip;
    }
    
    public String getStatus() {
        return status;
    }
    
    public void setStatus(String status) {
        this.status = status;
    }
    
    public String getParam() {
        return param;
    }
    
    public void setParam(String param) {
        this.param = param;
    }
    
    public String getClickUrl() {
        return clickUrl;
    }
    
    public void setClickUrl(String clickUrl) {
        this.clickUrl = clickUrl;
    }
    
    public LocalDateTime getCreateTime() {
        return createTime;
    }
    
    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }
    
    public LocalDateTime getUpdateTime() {
        return updateTime;
    }
    
    public void setUpdateTime(LocalDateTime updateTime) {
        this.updateTime = updateTime;
    }
    
    public String getAdName() {
        return adName;
    }
    
    public void setAdName(String adName) {
        this.adName = adName;
    }
    
    public String getChannelName() {
        return channelName;
    }
    
    public void setChannelName(String channelName) {
        this.channelName = channelName;
    }
    
    public String getJsonData() {
        return jsonData;
    }
    
    public void setJsonData(String jsonData) {
        this.jsonData = jsonData;
    }
    
    public String getClickResp() {
        return clickResp;
    }
    
    public void setClickResp(String clickResp) {
        this.clickResp = clickResp;
    }
    
    @PreUpdate
    public void preUpdate() {
        this.updateTime = LocalDateTime.now();
    }
}
