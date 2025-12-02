package com.lwz.ads.bean.rta;

import lombok.Data;

/**
 * @author liweizhou 2024/12/15
 */
@Data
public class AliRtaReq {

    private String rtaId;

    private String request_id;

    private String channel_id;

    private String platform_type;

    private String oaid;

    private String oaid_md5;

    private String imei_md5;

    private String idfa_md5;

    private String caid;

    private String aaid;

}
