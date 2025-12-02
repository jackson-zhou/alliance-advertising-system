package com.lwz.ads.bean.rta;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Collections;
import java.util.List;

/**
 * 网易云音乐RTA响应
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class WangYiYunYinYueRtaResp {

    /**
     * 请求接口的唯一id
     */
    private String req_id;

    /**
     * 响应码，0表示正常，其余均表示异常
     */
    private int code;

    /**
     * 对接计划的响应结果集合
     */
    private List<PlanResult> plan_results;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PlanResult {
        /**
         * Rta对接计划id
         */
        private String rta_plan_id;

        /**
         * 是否投放，0-否，1-是
         */
        private int is_bidding;
    }

    public static WangYiYunYinYueRtaResp ok(String reqId, List<PlanResult> planResults) {
        WangYiYunYinYueRtaResp resp = new WangYiYunYinYueRtaResp();
        resp.setReq_id(reqId);
        resp.setCode(0);
        resp.setPlan_results(planResults == null ? Collections.emptyList() : planResults);
        return resp;
    }

    public static WangYiYunYinYueRtaResp error(String reqId, int code, String message) {
        WangYiYunYinYueRtaResp resp = new WangYiYunYinYueRtaResp();
        resp.setReq_id(reqId);
        resp.setCode(code);
        resp.setPlan_results(Collections.emptyList());
        return resp;
    }
}
