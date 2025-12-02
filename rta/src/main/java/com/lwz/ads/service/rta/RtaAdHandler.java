package com.lwz.ads.service.rta;

import org.springframework.web.client.RestTemplate;

/**
 * @author liweizhou 2024/12/22
 */
public interface RtaAdHandler {

    boolean supports(RtaRealReq rtaRealReq);

    RtaSrcResult requestRtaResult(RtaRealReq rtaRealReq, RestTemplate restTemplate);

}
