package com.lwz.ads.bean.rta;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/**
 * @author liweizhou 2024/12/21
 */
@Data
public class YoukuRtaResp {

    private int code;

    private String errMsg;

    private String accept;

    private String reqId;

    private List<RtaIdRetInfo> rtaRetList;

    private String bidId;

    public static YoukuRtaResp fail(String reqId) {
        YoukuRtaResp resp = new YoukuRtaResp();
        resp.setReqId(reqId);
        resp.setAccept("N");
        return resp;
    }

    public static YoukuRtaResp ok(String reqId, List<RtaIdRetInfo> rtaRetList) {
        YoukuRtaResp resp = new YoukuRtaResp();
        resp.setReqId(reqId);
        resp.setAccept("PART");
        resp.setRtaRetList(rtaRetList);
        return resp;
    }

    @Data
    @AllArgsConstructor
    public static class RtaIdRetInfo {
        private long advertiserId;
        private String rtaId;
        private String accept;
    }

}
