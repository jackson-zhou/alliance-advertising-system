package com.lwz.ads.bean.rta;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * @author liweizhou 2024/11/4
 */
@Data
public class HonorRtaResp {

    private int code;
    
    private String message;
    
    private String interested;
    
    private UserInfo userInfo;
    
    public static HonorRtaResp result(boolean result) {
        HonorRtaResp resp = new HonorRtaResp();
        resp.setInterested(result ? "Y" : "N");
        return resp;
    }
    
    public void addRtaId(String rtaId) {
        if (userInfo == null) {
            userInfo = new UserInfo();
        }
        if (userInfo.rtaIdList == null) {
            userInfo.rtaIdList = new ArrayList<>();
        }
        userInfo.rtaIdList.add(rtaId);
    }
    
    @Data
    public static class UserInfo {
        private List<String> rtaIdList;
        private List<RtaInfo> rtaInfoList;
    }
    
    @Data
    public static class RtaInfo {
        private String rtaId;
    }

}
