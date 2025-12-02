package com.lwz.ads.bean.rta;

import lombok.Data;

import java.util.List;

/**
 * @author liweizhou 2024/11/4
 */
@Data
public class HonorRtaReq {

    private String requestId;
    
    // private Long requestTime;
    
    private List<String> rtaIdList;
    
    private Device device;
    
    @Data
    public static class Device {
    
        // private String ua;
        
        // private String ip;
        
        private String oaid;
        
        // private String oaidMd5;
    
    }

}
