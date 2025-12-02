package com.admanager.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * 转化记录实体类
 * 对应数据库表：convert_record
 */
@Entity
@Table(name = "convert_record")
public class ConvertRecord {
    
    @Id
    @Column(name = "click_id", length = 255)
    private String clickId;
    
    @Column(name = "click_time")
    private LocalDateTime clickTime;
    
    @Column(name = "create_time")
    private LocalDateTime createTime;
    
    @Column(name = "channel_id")
    private Long channelId;
    
    @Column(name = "ad_id")
    private Long adId;
    
    @Column(name = "channel_creator", length = 100)
    private String channelCreator;
    
    @Column(name = "ad_creator", length = 100)
    private String adCreator;
    
    @Column(name = "callback", columnDefinition = "TEXT")
    private String callback;
    
    @Column(name = "convert_status")
    private Integer convertStatus;
    
    @Column(name = "retry_times")
    private Integer retryTimes;
    
    @Column(name = "edit_time")
    private LocalDateTime editTime;
    
    @Column(name = "editor", length = 100)
    private String editor;
    
    @Column(name = "status")
    private Boolean status;
    
    @Column(name = "json_data", columnDefinition = "TEXT")
    private String jsonData;
    
    @Column(name = "convert_type")
    private Integer convertType;
    
    // 关联字段（非数据库字段）
    @Transient
    private String adName;
    
    @Transient
    private String channelName;
    
    @Transient
    private String companyName;
    
    // 构造函数
    public ConvertRecord() {
        this.createTime = LocalDateTime.now();
        this.convertStatus = 0; // 默认状态：收到
        this.retryTimes = 0;
        this.status = true;
    }
    
    public ConvertRecord(String clickId, Long adId, Long channelId) {
        this();
        this.clickId = clickId;
        this.adId = adId;
        this.channelId = channelId;
    }
    
    // Getter和Setter方法
    public String getClickId() {
        return clickId;
    }
    
    public void setClickId(String clickId) {
        this.clickId = clickId;
    }
    
    public LocalDateTime getClickTime() {
        return clickTime;
    }
    
    public void setClickTime(LocalDateTime clickTime) {
        this.clickTime = clickTime;
    }
    
    public LocalDateTime getCreateTime() {
        return createTime;
    }
    
    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }
    
    public Long getChannelId() {
        return channelId;
    }
    
    public void setChannelId(Long channelId) {
        this.channelId = channelId;
    }
    
    public Long getAdId() {
        return adId;
    }
    
    public void setAdId(Long adId) {
        this.adId = adId;
    }
    
    public String getChannelCreator() {
        return channelCreator;
    }
    
    public void setChannelCreator(String channelCreator) {
        this.channelCreator = channelCreator;
    }
    
    public String getAdCreator() {
        return adCreator;
    }
    
    public void setAdCreator(String adCreator) {
        this.adCreator = adCreator;
    }
    
    public String getCallback() {
        return callback;
    }
    
    public void setCallback(String callback) {
        this.callback = callback;
    }
    
    public Integer getConvertStatus() {
        return convertStatus;
    }
    
    public void setConvertStatus(Integer convertStatus) {
        this.convertStatus = convertStatus;
    }
    
    public Integer getRetryTimes() {
        return retryTimes;
    }
    
    public void setRetryTimes(Integer retryTimes) {
        this.retryTimes = retryTimes;
    }
    
    public LocalDateTime getEditTime() {
        return editTime;
    }
    
    public void setEditTime(LocalDateTime editTime) {
        this.editTime = editTime;
    }
    
    public String getEditor() {
        return editor;
    }
    
    public void setEditor(String editor) {
        this.editor = editor;
    }
    
    public Boolean getStatus() {
        return status;
    }
    
    public void setStatus(Boolean status) {
        this.status = status;
    }
    
    public String getJsonData() {
        return jsonData;
    }
    
    public void setJsonData(String jsonData) {
        this.jsonData = jsonData;
    }
    
    public Integer getConvertType() {
        return convertType;
    }
    
    public void setConvertType(Integer convertType) {
        this.convertType = convertType;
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
    
    public String getCompanyName() {
        return companyName;
    }
    
    public void setCompanyName(String companyName) {
        this.companyName = companyName;
    }
    
    @PreUpdate
    public void preUpdate() {
        this.editTime = LocalDateTime.now();
    }
}
