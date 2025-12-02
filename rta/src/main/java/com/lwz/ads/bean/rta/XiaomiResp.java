package com.lwz.ads.bean.rta;

import lombok.Data;

/**
 * @author liweizhou 2024/8/11
 */
@Data
public class XiaomiResp {
    
    private int errno;
    
    private String msg = "success";
    
    private XiaomiRtaResp bidResp;
    
    public XiaomiResp(XiaomiRtaResp bidResp) {
        this.bidResp = bidResp;
    }
    
    public XiaomiResp(int errno, String msg) {
        this.errno = errno;
        this.msg = msg;
    }
}
