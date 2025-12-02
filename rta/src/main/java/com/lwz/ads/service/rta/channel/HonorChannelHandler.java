package com.lwz.ads.service.rta.channel;

import com.lwz.ads.bean.rta.HonorRtaReq;
import com.lwz.ads.bean.rta.HonorRtaResp;
import com.lwz.ads.constant.RtaAd;
import com.lwz.ads.constant.RtaChannel;
import com.lwz.ads.service.rta.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * @author liweizhou 2024/12/31
 */
@Slf4j
@Component
public class HonorChannelHandler implements RtaChannelHandler<HonorRtaReq, HonorRtaResp> {

    @Override
    public RtaChannel channel() {
        return RtaChannel.honor;
    }

    @Override
    public HonorRtaResp checkParam(HonorRtaReq rtaReq) {
        if (CollectionUtils.isEmpty(rtaReq.getRtaIdList()) || rtaReq.getDevice() == null) {
            return HonorRtaResp.result(false);
        }
        if ("00000000000000000000000000000000".equals(rtaReq.getDevice().getOaid())) {
            return HonorRtaResp.result(false);
        }
        if ("0341ceb6-90eb-460b-8cd2-6770b21c4481".equals(rtaReq.getDevice().getOaid()) || "3effdf9d-fdbf-30f9-f74b-275f03f61d13".equals(rtaReq.getDevice().getOaid())) {
            HonorRtaResp resp = HonorRtaResp.result(true);
            resp.addRtaId(rtaReq.getRtaIdList().get(0));
            return resp;
        }
        return null;
    }

    @Override
    public RtaRealReq toRtaRealReq(HonorRtaReq rtaReq) {
        RtaRealReq rtaRealReq = new RtaRealReq();
        rtaRealReq.setChannel(channel());
        rtaRealReq.setReqId(rtaReq.getRequestId());
        rtaRealReq.setOaid(rtaReq.getDevice().getOaid());
        List<RtaIdAd> ads = rtaReq.getRtaIdList().stream().map(rtaId -> {
            if ("1104kslh001".equals(rtaId) || "1107kslh002".equals(rtaId)) {
                return new RtaIdAd(rtaId, RtaAd.ks);
            } else if ("1112ksjslh001".equals(rtaId) || "0207ksjslh001".equals(rtaId)) {
                return new RtaIdAd(rtaId, RtaAd.ks_lite);
            } else if ("001kslx01".equals(rtaId) || "99kslx13".equals(rtaId)) {
                return new RtaIdAd(rtaId, RtaAd.ks_new);
            } else if ("001ksjslx02".equals(rtaId) || "66ksjslx01".equals(rtaId)) {
                return new RtaIdAd(rtaId, RtaAd.ks_lite_new);
            } else if ("19kslxos19".equals(rtaId) || "88kslx01".equals(rtaId)) {
                return new RtaIdAd(rtaId, RtaAd.ks_lite_new_v2);
            } else if ("12tmlh31".equals(rtaId) || "11tmlh29".equals(rtaId)) {
                return new RtaIdAd(rtaId, RtaAd.tmall);
            } else if ("aqy315".equals(rtaId) || "50028408971".equals(rtaId) || "50022886177".equals(rtaId)) {
                return new RtaIdAd(rtaId, RtaAd.aiqiyi);
            } else if ("gdlh001".equals(rtaId)) {
                return new RtaIdAd(rtaId, RtaAd.gaode);
            } else if ("elmelhg1073".equals(rtaId)) {
                return new RtaIdAd(rtaId, RtaAd.eleme);
            } else if ("shangoulhg".equals(rtaId)) {
                return new RtaIdAd(rtaId, RtaAd.shan_gou);
            } else if ("xmlylh".equals(rtaId)) {
                return new RtaIdAd(rtaId, RtaAd.ximalaya);
            }

            log.warn("toRtaRealReq {} skip rtaId:{}", channel(), rtaId);
            return null;
        }).filter(Objects::nonNull).collect(Collectors.toList());
        rtaRealReq.setAdList(ads);
        return rtaRealReq;
    }

    @Override
    public HonorRtaResp toRtaResp(HonorRtaReq rtaReq, RtaSrcResult result) {
        if (result == null || CollectionUtils.isEmpty(result.getResultList())) {
            return HonorRtaResp.result(false);
        }
        if (result.getResultList().stream().noneMatch(RtaIdResult::isResult)) {
            return HonorRtaResp.result(false);
        }
        HonorRtaResp resp = HonorRtaResp.result(true);
        for (RtaIdResult rtaIdResult : result.getResultList()) {
            if (rtaIdResult.isResult()) {
                resp.addRtaId(rtaIdResult.getRtaId());
            }
        }
        return resp;
    }
}
