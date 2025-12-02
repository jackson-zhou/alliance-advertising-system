package com.lwz.ads.bean.rta;

import lombok.Data;

import java.util.List;

/**
 * @author liweizhou 2024/10/16
 */
@Data
public class HwRtaReq {

    private String requestId;
    
    private long requestTime;
    
    private String sign;
    
    private List<String> rtaIdList;
    
    private String oaid;

    private String hwId;
    
}
