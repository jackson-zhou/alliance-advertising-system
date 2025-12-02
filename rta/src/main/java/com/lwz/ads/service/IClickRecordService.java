package com.lwz.ads.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.lwz.ads.mapper.entity.Advertisement;
import com.lwz.ads.mapper.entity.ClickRecord;
import com.lwz.ads.mapper.entity.PromoteRecord;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * <p>
 * 点击记录, 按日分表 服务类
 * </p>
 *
 * @author lwz
 * @since 2020-01-30
 */
public interface IClickRecordService extends IService<ClickRecord> {

    /**
     * 保存广告点击
     */
    ClickRecord saveClick(LocalDateTime clickTime, Map<String, Object> request, String type, PromoteRecord promoteRecord, Advertisement ad);

    /**
     * 异步通知广告点击
     */
    Object asyncHandleClick(ClickRecord clickRecord, Advertisement ad, PromoteRecord promoteRecord);
    
    /**
     * 重试点击
     */
    void retryClick(String date);
    
    /**
     * 建表
     */
    void createTable();

    /**
     * 删表
     */
    void deleteClickTable();
}
