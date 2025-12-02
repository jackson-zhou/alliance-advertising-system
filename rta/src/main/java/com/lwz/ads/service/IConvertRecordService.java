package com.lwz.ads.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.lwz.ads.mapper.entity.Advertisement;
import com.lwz.ads.mapper.entity.ClickRecord;
import com.lwz.ads.mapper.entity.ConvertRecord;
import com.lwz.ads.mapper.entity.PromoteRecord;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * <p>
 * 转化记录 服务类
 * </p>
 *
 * @author lwz
 * @since 2020-01-30
 */
public interface IConvertRecordService extends IService<ConvertRecord> {

    /**
     * 保存转化回调
     */
    ConvertRecord saveConvert(ClickRecord clickRecord, PromoteRecord promoteRecord, Advertisement ad, String date, Map<String, Object> request);

    /**
     * 异步通知渠道转化
     */
    void asyncNotifyConvert(ConvertRecord convertRecord);
    
    /**
     * 重试转化
     */
    void retryConvert(LocalDateTime start, LocalDateTime end);
}
