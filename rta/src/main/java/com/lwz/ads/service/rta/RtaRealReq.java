package com.lwz.ads.service.rta;

import com.lwz.ads.constant.RtaChannel;
import lombok.Data;

import java.util.List;

/**
 * @author liweizhou 2024/12/22
 */
@Data
public class RtaRealReq {

    private RtaChannel channel;

    private String reqId;

    private String oaid;

    private String oaidMd5;

    private String imeiMd5;

    private List<RtaIdAd> adList;

}
