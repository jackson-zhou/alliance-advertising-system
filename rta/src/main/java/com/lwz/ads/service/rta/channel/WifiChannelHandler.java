package com.lwz.ads.service.rta.channel;

import com.lwz.ads.bean.rta.WifiRtaReq;
import com.lwz.ads.constant.RtaAd;
import com.lwz.ads.constant.RtaChannel;
import com.lwz.ads.service.rta.RtaChannelHandler;
import com.lwz.ads.service.rta.RtaIdAd;
import com.lwz.ads.service.rta.RtaRealReq;
import com.lwz.ads.service.rta.RtaSrcResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * @author liweizhou 2025/2/18
 */
@Slf4j
@Component
public class WifiChannelHandler implements RtaChannelHandler<WifiRtaReq, Integer> {
    @Override
    public RtaChannel channel() {
        return RtaChannel.wifi;
    }

    @Override
    public Integer checkParam(WifiRtaReq rtaReq) {
        if (StringUtils.isEmpty(rtaReq.getOaid()) && StringUtils.isEmpty(rtaReq.getOaid_md5()) && StringUtils.isEmpty(rtaReq.getImei_md5())) {
            return 0;
        }
        return null;
    }

    @Override
    public RtaRealReq toRtaRealReq(WifiRtaReq rtaReq) {
        RtaRealReq rtaRealReq = new RtaRealReq();
        rtaRealReq.setChannel(channel());
        rtaRealReq.setReqId(rtaReq.getSid());
        rtaRealReq.setOaid(rtaReq.getOaid());
        rtaRealReq.setOaidMd5(rtaReq.getOaid_md5());
        rtaRealReq.setImeiMd5(rtaReq.getImei_md5());
        List<RtaIdAd> adList = new ArrayList<>(1);
        if ("kslh".equals(rtaReq.getRtaId())) {
            adList.add(new RtaIdAd(rtaReq.getRtaId(), RtaAd.ks));
        } else if ("ksjslh".equals(rtaReq.getRtaId())) {
            adList.add(new RtaIdAd(rtaReq.getRtaId(), RtaAd.ks_lite));
        } else if ("kslx".equals(rtaReq.getRtaId())) {
            adList.add(new RtaIdAd(rtaReq.getRtaId(), RtaAd.ks_new));
        } else if ("ksjslx".equals(rtaReq.getRtaId())) {
            adList.add(new RtaIdAd(rtaReq.getRtaId(), RtaAd.ks_lite_new));
        } else if ("youku".equals(rtaReq.getRtaId())) {
            adList.add(new RtaIdAd(rtaReq.getRtaId(), RtaAd.youku));
        } else if ("jdjr".equals(rtaReq.getRtaId())) {
            adList.add(new RtaIdAd(rtaReq.getRtaId(), RtaAd.jdjr));
        } else if ("426000".equals(rtaReq.getRtaId())) {
            adList.add(new RtaIdAd(rtaReq.getRtaId(), RtaAd.youku_rta));
        } else if ("gdlhwifi".equals(rtaReq.getRtaId())) {
            adList.add(new RtaIdAd(rtaReq.getRtaId(), RtaAd.gaode));
        } else {
            log.warn("toRtaRealReq {} skip rtaId:{}", channel(), rtaReq.getRtaId());
        }
        rtaRealReq.setAdList(adList);
        return rtaRealReq;
    }

    @Override
    public Integer toRtaResp(WifiRtaReq rtaReq, RtaSrcResult result) {
        if (result == null || CollectionUtils.isEmpty(result.getResultList())) {
            return 0;
        }
        return result.getResultList().get(0).isResult() ? 1 : 0;
    }
}
