package com.lwz.ads.service.rta;

import com.lwz.ads.constant.RtaAd;
import lombok.Data;

/**
 * @author liweizhou 2024/12/22
 */
@Data
public class RtaIdAd {

    private String rtaId;

    private RtaAd ad;

    public RtaIdAd(String rtaId, RtaAd ad) {
        this.rtaId = rtaId;
        this.ad = ad;
    }
}
