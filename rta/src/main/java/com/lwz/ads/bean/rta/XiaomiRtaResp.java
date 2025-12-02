package com.lwz.ads.bean.rta;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * @author liweizhou 2024/8/11
 */
@Data
public class XiaomiRtaResp {
    
    private String id;
    
    private String bidId;
    
    private int resType;
    
    private List<AdResp> adResps = new ArrayList<>();
    
    @Data
    public static class AdResp {
        
        public AdResp(String token, String ac) {
            this.token = token;
            this.ac = ac;
        }
        
        private String token;
        
        private String ac;
        
        private int cacheTime = 30;
        
    }
    
    public void addResp(String token, boolean success) {
        adResps.add(new AdResp(token, success ? "y" : "n"));
    }
    
}
