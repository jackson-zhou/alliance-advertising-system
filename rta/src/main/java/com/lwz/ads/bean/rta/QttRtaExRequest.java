package com.lwz.ads.bean.rta;

import com.lwz.ads.gen.QttRta;
import lombok.Getter;

/**
 * 趣头条 RTA 请求扩展包装类
 * 用于在不修改 protobuf 定义的前提下，添加业务层需要的额外信息
 * 
 * @author jackson.zhou 2025/10/15
 */
@Getter
public class QttRtaExRequest {
    
    /**
     * 原始的 protobuf 请求对象
     */
    private final QttRta.RTARequest request;
    
    /**
     * 从 URL 路径中获取的业务 rtaId（字符串类型）
     * 用于标识不同的广告主，如 "tatata", "xmly", "baidu", "gaode", "shan_gou"
     */
    private final String rtaId;
    
    public QttRtaExRequest(QttRta.RTARequest request, String rtaId) {
        this.request = request;
        this.rtaId = rtaId;
    }
    
    /**
     * 便捷方法：获取请求 ID
     */
    public String getReqId() {
        return request.getReqId();
    }
    
    /**
     * 便捷方法：获取 slot ID
     */
    public String getSlotId() {
        return request.getSlotId();
    }
    
    /**
     * 便捷方法：获取设备信息
     */
    public QttRta.Device getDevice() {
        return request.getDevice();
    }
    
    /**
     * 便捷方法：获取原始请求体中的 rtaId（long 类型）
     * 这是趣头条平台内部的 RTA 标识符
     */
    public long getOriginalRtaId() {
        return request.getRtaId();
    }
}


