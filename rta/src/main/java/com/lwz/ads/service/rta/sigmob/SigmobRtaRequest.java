package com.lwz.ads.service.rta.sigmob;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * Sigmob RTA 请求类
 * 不依赖protobuf生成，使用简单的Java类
 * @author jackson.zhou 2025/1/23
 */
@Data
public class SigmobRtaRequest {
    
    // 请求ID
    private String requestId;
    
    // iOS的原文IDFA，明文
    private String idfa;
    
    // Android的IMEI原文MD5值
    private String imeiMd5;
    
    // Android的原文OAID明文
    private String oaid;
    
    // Android的OAID原文MD5值
    private String oaidMd5;
    
    // caid原文URLencode
    private String caid;
    
    // 自定义参数rtaid
    private String rtaid;
    
    // 其他自定义参数
    private java.util.Map<String, String> customParams = new java.util.HashMap<>();
    
    /**
     * 设置自定义参数
     */
    public void setCustomParam(String key, String value) {
        if (customParams == null) {
            customParams = new java.util.HashMap<>();
        }
        customParams.put(key, value);
    }
    
    /**
     * 获取自定义参数
     */
    public String getCustomParam(String key) {
        return customParams != null ? customParams.get(key) : null;
    }
    
    /**
     * 检查是否有有效的设备标识
     */
    public boolean hasValidDeviceId() {
        return (idfa != null && !idfa.trim().isEmpty()) ||
               (imeiMd5 != null && !imeiMd5.trim().isEmpty()) ||
               (oaid != null && !oaid.trim().isEmpty()) ||
               (oaidMd5 != null && !oaidMd5.trim().isEmpty()) ||
               (caid != null && !caid.trim().isEmpty());
    }
}
