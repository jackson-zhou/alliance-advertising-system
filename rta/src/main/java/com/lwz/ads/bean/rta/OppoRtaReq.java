package com.lwz.ads.bean.rta;

import lombok.Data;

import java.util.List;

/**
 * OPPO RTA 请求
 * 文档字段：
 * - request_id: 请求ID
 * - request_time: 毫秒时间戳
 * - imei_md5: IMEI 的 MD5（可选，与 oaid 至少一者存在）
 * - oaid: OAID 原文（可选，与 imei_md5 至少一者存在）
 * - ad_type_list: 策略ID列表（整数）
 */
@Data
public class OppoRtaReq {

    private String request_id;

    private Long request_time;

    private String imei_md5;

    private String oaid;

    private List<Long> ad_type_list;
}

