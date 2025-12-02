package com.lwz.ads.bean.rta;

import lombok.Data;

import java.util.List;

/**
 * @author liweizhou 2024/12/15
 */
@Data
public class WifiV2RtaReq {

    private String sid;

    private List<String> rtaId;

    private String oaid;

    private String oaid_md5;

    private String imei_md5;

    private String ip;

    private String ua;

}
