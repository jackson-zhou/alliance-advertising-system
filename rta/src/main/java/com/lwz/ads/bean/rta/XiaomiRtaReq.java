package com.lwz.ads.bean.rta;

import lombok.Data;

import java.util.List;

/**
 * @author liweizhou 2024/8/11
 */
@Data
public class XiaomiRtaReq {
    
    private String id;
    
    private String v;
    
    private String did;
    
    /**
     * 0:imei_md5 1:oaid
     */
    private int didType;
    
    private String imei2;
    
    /**
     * 1代表测试
     */
    private int test;
    
    private List<AdReq> adReqs;
    
    @Data
    public static class AdReq {
        private String token;
    }
    
}
