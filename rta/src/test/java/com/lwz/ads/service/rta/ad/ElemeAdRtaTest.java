package com.lwz.ads.service.rta.ad;

import com.lwz.ads.service.rta.RtaIdAd;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestTemplate;

import java.util.UUID;
import java.util.stream.Collectors;

/**
 * @author liweizhou 2025/9/16
 */
public class ElemeAdRtaTest {

    @Test
    public void testReq() throws Exception {

        ElemeAdHandler elemeAdHandler = new ElemeAdHandler();

        RestTemplate restTemplate = new RestTemplate();
        String reqId = UUID.randomUUID().toString();
        String oaid = "0341ceb6-90eb-460b-8cd2-6770b21c4481";

        elemeAdHandler.doRequestRta(restTemplate, reqId, oaid, null, null, 
                ElemeAdHandler.SUPPORT_ADS.stream().map(ad -> new RtaIdAd("test", ad)).collect(Collectors.toList()));
    }

}
