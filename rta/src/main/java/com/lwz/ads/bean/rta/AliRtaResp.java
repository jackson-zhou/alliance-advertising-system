package com.lwz.ads.bean.rta;

import lombok.Data;

import java.util.List;

/**
 * @author liweizhou 2024/12/15
 */
@Data
public class AliRtaResp {

    private int code;

    private int bidding;

    private List<Ad> ads;

    @Data
    public static class Ad {

        private Integer advertising_type;

        private Integer accountid;

        private Integer campaignid;

        private Integer creativeid;

        private String pdtag;

        private String pdid;

        private Double bidding_ratio;

    }

}
