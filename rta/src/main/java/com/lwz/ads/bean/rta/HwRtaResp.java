package com.lwz.ads.bean.rta;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * @author liweizhou 2024/10/16
 */
@Data
public class HwRtaResp {
    private int retCode;
    private String errorMsg;
    private String result;
    private List<String> rtaIdList;

    public static HwRtaResp result(String result) {
        HwRtaResp hwRtaResp = new HwRtaResp();
        hwRtaResp.setResult(result);
        return hwRtaResp;
    }

    public static HwRtaResp result(boolean result) {
        HwRtaResp hwRtaResp = new HwRtaResp();
        hwRtaResp.setResult(result ? "yes" : "no");
        return hwRtaResp;
    }
    
    public void addRtaId(String rtaId) {
        if (rtaIdList == null) {
            rtaIdList = new ArrayList<>();
        }
        rtaIdList.add(rtaId);
    }
}
