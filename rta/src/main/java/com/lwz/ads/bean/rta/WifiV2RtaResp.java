package com.lwz.ads.bean.rta;

import lombok.Data;

import java.util.List;

/**
 * @author liweizhou 2024/12/15
 */
@Data
public class WifiV2RtaResp {

    private int errcode;

    private String errinfo;

    private boolean result;

    private List<String> rta_id_list;

    public static WifiV2RtaResp error(int errcode, String errinfo) {
        WifiV2RtaResp resp = new WifiV2RtaResp();
        resp.setErrcode(errcode);
        resp.setErrinfo(errinfo);
        return resp;
    }

}
