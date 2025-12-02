package com.lwz.ads.bean.rta;

import lombok.Data;

import java.util.List;

/**
 * @author liweizhou 2024/12/21
 */
@Data
public class YoukuRtaReq {

    private String reqId;

    private long reqTime;

    private DeviceInfo deviceInfo;

    private List<RtaIdInfo> rtaIdList;

    @Data
    public static class DeviceInfo {
        private String os;
        private String androidIdMd5;
        private String imeiMd5;
        private String oaid;
    }

    @Data
    public static class RtaIdInfo {
        private long advertiserId;
        private String rtaId;
    }

}
