package com.lwz.ads.bean.rta;

import lombok.Data;

import java.util.List;

/**
 * @author liweizhou 2024/12/1
 */
@Data
public class JDJRRtaResp {

    private String requestId;

    private int code;

    private String msg;

    private int status;

    private List<RtaIdResult> rtaIdResults;

    @Data
    public static class RtaIdResult {
        private String rtaId;

        private int status;
    }

}
