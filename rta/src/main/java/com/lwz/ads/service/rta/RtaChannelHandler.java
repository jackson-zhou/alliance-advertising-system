package com.lwz.ads.service.rta;

import com.lwz.ads.constant.RtaChannel;

/**
 * @author liweizhou 2024/12/22
 */
public interface RtaChannelHandler<T, R> {

    RtaChannel channel();

    R checkParam(T rtaReq);

    RtaRealReq toRtaRealReq(T rtaReq);

    R toRtaResp(T rtaReq, RtaSrcResult result);

}
