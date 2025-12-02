package com.lwz.ads.bean.rta;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * OPPO RTA 响应
 * 文档字段：
 * ret: int 返回码，0 正常，其他异常
 * msg: 错误信息，ret != 0 时有值
 * data: 业务数据
 *   - id: request_id
 *   - cache_time: 可选，单位秒，默认3600
 *   - agree_ad_list: 命中策略ID列表（Long）
 */
@Data
public class OppoRtaResp {

    private int ret;
    private String msg;
    private DataNode data;

    @lombok.Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class DataNode {
        private String id;
        private Long cache_time;
        private List<Long> agree_ad_list;
    }

    public static OppoRtaResp error(String id, String msg) {
        OppoRtaResp r = new OppoRtaResp();
        r.setRet(1);
        r.setMsg(msg);
        r.setData(new DataNode(id, null, null));
        return r;
    }

    public static OppoRtaResp ok(String id, List<Long> agreeList, Long cacheSeconds) {
        OppoRtaResp r = new OppoRtaResp();
        r.setRet(0);
        r.setMsg("");
        r.setData(new DataNode(id, cacheSeconds, agreeList));
        return r;
    }
}

