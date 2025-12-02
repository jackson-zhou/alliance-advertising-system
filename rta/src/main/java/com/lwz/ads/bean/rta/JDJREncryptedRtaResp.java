package com.lwz.ads.bean.rta;

import lombok.Data;

import java.util.List;

/**
 * 京东科技加密RTA响应
 * 根据京东科技通用RTA接口-加密版本实现
 * @author liweizhou 2025/2/23
 */
@Data
public class JDJREncryptedRtaResp {
    
    /**
     * 入参的请求id，调用方生成一个唯一ID
     */
    private String requestId;
    
    /**
     * 0 代表请求正常，其他代表异常
     */
    private String code;
    
    /**
     * 异常信息
     */
    private String msg;
    
    /**
     * 是否参竞，根据这个值进行判断
     * 0 不参竞
     * 1 参竞
     */
    private Integer status;
    
    /**
     * rtaid参竞结果，无需关注
     */
    private List<RtaIdResult> rtaIdResults;
    
    /**
     * RTA ID结果
     */
    @Data
    public static class RtaIdResult {
        
        /**
         * rtaid
         */
        private String rtaId;
        
        /**
         * 是否参竞
         * 0 不参竞
         * 1 参竞
         */
        private Integer status;
    }
}
