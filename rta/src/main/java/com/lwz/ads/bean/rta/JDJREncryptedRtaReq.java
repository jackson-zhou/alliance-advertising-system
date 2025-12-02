package com.lwz.ads.bean.rta;

import lombok.Data;

/**
 * 京东科技加密RTA请求
 * 根据京东科技通用RTA接口-加密版本实现
 * @author liweizhou 2025/2/23
 */
@Data
public class JDJREncryptedRtaReq {
    
    /**
     * 请求id，调用方生成一个唯一id
     */
    private String requestId;
    
    /**
     * 媒体编码，联系京东科技分配
     */
    private String mediaCode;
    
    /**
     * 时间戳 毫秒
     */
    private String timestamp;
    
    /**
     * rta参数JSON格式化后的字符串，需要加密
     * 具体字段见RequestData类
     */
    private String requestData;
    
    /**
     * 对入参报文的签名值
     */
    private String sign;
    
    /**
     * requestData内部参数结构
     */
    @Data
    public static class RequestData {
        
        /**
         * 设备ID类型
         * imei: 手机imei
         * oaid_orgnl: 安卓oaid
         * idfa: 苹果idfa
         * mobile: 手机号
         */
        private String idType;
        
        /**
         * 设备id的md5值
         */
        private String idMd5Value;
        
        /**
         * 设备id明文
         * md5值和明文二选一必传
         */
        private String idValue;
        
        /**
         * rta策略列表，非必填
         */
        private java.util.List<String> rtaIds;
        
        /**
         * 扩展字段，按业务需求传
         * json格式的字符串
         */
        private String ext;
    }
}
