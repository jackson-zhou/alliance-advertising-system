package com.lwz.ads.bean.admin;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * @author liweizhou 2024/8/29
 */
@Data
@AllArgsConstructor
public class TopLimitAd {
    
    private Long adId;
    
    private String adName;
    
    private Long limitCount;
    
}
