package com.lwz.ads.bean.rta;

import lombok.Data;

/**
 * @author liweizhou 2024/11/22
 */
@Data
public class WifiRtaReq {

    private String rtaId;

    private String sid;

    private String oaid;

    private String oaid_md5;

    private String imei_md5;

}
