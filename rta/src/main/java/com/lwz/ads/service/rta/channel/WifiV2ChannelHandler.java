package com.lwz.ads.service.rta.channel;

import com.lwz.ads.bean.rta.WifiV2RtaResp;
import com.lwz.ads.bean.rta.WifiV2RtaReq;
import com.lwz.ads.constant.RtaAd;
import com.lwz.ads.constant.RtaChannel;
import com.lwz.ads.service.rta.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @author liweizhou 2025/2/18
 */
@Slf4j
@Component
public class WifiV2ChannelHandler implements RtaChannelHandler<WifiV2RtaReq, WifiV2RtaResp> {
    @Override
    public RtaChannel channel() {
        return RtaChannel.wifi;
    }

    @Override
    public WifiV2RtaResp checkParam(WifiV2RtaReq rtaReq) {
        if (StringUtils.isEmpty(rtaReq.getOaid()) && StringUtils.isEmpty(rtaReq.getOaid_md5()) && StringUtils.isEmpty(rtaReq.getImei_md5())) {
            return WifiV2RtaResp.error(400, "设备号为空");
        }
        if (CollectionUtils.isEmpty(rtaReq.getRtaId())) {
            return WifiV2RtaResp.error(400,"rtaId is empty");
        }
        return null;
    }

    @Override
    public RtaRealReq toRtaRealReq(WifiV2RtaReq rtaReq) {
        RtaRealReq rtaRealReq = new RtaRealReq();
        rtaRealReq.setChannel(channel());
        rtaRealReq.setReqId(rtaReq.getSid());
        rtaRealReq.setOaid(rtaReq.getOaid());
        rtaRealReq.setOaidMd5(rtaReq.getOaid_md5());
        rtaRealReq.setImeiMd5(rtaReq.getImei_md5());
        List<RtaIdAd> adList = new ArrayList<>(1);
        for (String rtaId : rtaReq.getRtaId()) {
            if ("kslh".equals(rtaId)) {
                adList.add(new RtaIdAd(rtaId, RtaAd.ks));
            } else if ("ksjslh".equals(rtaId)) {
                adList.add(new RtaIdAd(rtaId, RtaAd.ks_lite));
            } else if ("kslx".equals(rtaId)) {
                adList.add(new RtaIdAd(rtaId, RtaAd.ks_new));
            } else if ("ksjslx".equals(rtaId)) {
                adList.add(new RtaIdAd(rtaId, RtaAd.ks_lite_new));
            } else if ("youku".equals(rtaId)) {
                adList.add(new RtaIdAd(rtaId, RtaAd.youku));
            } else if ("jdjr".equals(rtaId)) {
                adList.add(new RtaIdAd(rtaId, RtaAd.jdjr));
            } else if ("426000".equals(rtaId)) {
                adList.add(new RtaIdAd(rtaId, RtaAd.youku_rta));
            } else if ("426001".equals(rtaId)) {
                adList.add(new RtaIdAd(rtaId, RtaAd.youku_rta));
            } else if ("gdlhwifi".equals(rtaId)) {
                adList.add(new RtaIdAd(rtaId, RtaAd.gaode));
            } else if ("ximalaya_lh@".equals(rtaId)) {
                adList.add(new RtaIdAd(rtaId, RtaAd.ximalaya));
            } else {
                log.warn("toRtaRealReq {} skip rtaId:{}", channel(), rtaId);
            }
        }
        rtaRealReq.setAdList(adList);
        return rtaRealReq;
    }

    @Override
    public WifiV2RtaResp toRtaResp(WifiV2RtaReq rtaReq, RtaSrcResult result) {
        WifiV2RtaResp resp = new WifiV2RtaResp();
        if (result == null || CollectionUtils.isEmpty(result.getResultList()) || result.getResultList().stream().noneMatch(RtaIdResult::isResult)) {
            return resp;
        }
        resp.setResult(true);
        resp.setRta_id_list(result.getResultList().stream().filter(RtaIdResult::isResult).map(RtaIdResult::getRtaId).collect(Collectors.toList()));
        return resp;
    }
}
