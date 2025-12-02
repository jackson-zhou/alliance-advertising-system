package com.lwz.ads.service.rta.channel;

import com.lwz.ads.bean.rta.YoukuRtaReq;
import com.lwz.ads.bean.rta.YoukuRtaResp;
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

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * @author liweizhou 2024/12/22
 */
@Slf4j
@Component
public class YoukuChannelHandler implements RtaChannelHandler<YoukuRtaReq, YoukuRtaResp> {

    @Override
    public RtaChannel channel() {
        return RtaChannel.youku;
    }

    @Override
    public YoukuRtaResp checkParam(YoukuRtaReq rtaReq) {
        if (rtaReq.getDeviceInfo() == null
                || CollectionUtils.isEmpty(rtaReq.getRtaIdList())
                || StringUtils.isEmpty(rtaReq.getDeviceInfo().getOaid()) && StringUtils.isEmpty(rtaReq.getDeviceInfo().getImeiMd5())) {
            return YoukuRtaResp.fail(rtaReq.getReqId());
        }
        return null;
    }

    @Override
    public RtaRealReq toRtaRealReq(YoukuRtaReq rtaReq) {
        RtaRealReq rtaRealReq = new RtaRealReq();
        rtaRealReq.setChannel(channel());
        rtaRealReq.setReqId(rtaReq.getReqId());
        rtaRealReq.setOaid(rtaReq.getDeviceInfo().getOaid());
        rtaRealReq.setImeiMd5(rtaReq.getDeviceInfo().getImeiMd5());
        List<RtaIdAd> adList = rtaReq.getRtaIdList().stream().map(item -> {
            if ("kslh_youku_001".equals(item.getRtaId())) {
                return new RtaIdAd(item.getRtaId(), RtaAd.ks);
            }
            if ("ksjslh_youku_001".equals(item.getRtaId())) {
                return new RtaIdAd(item.getRtaId(), RtaAd.ks_lite);
            }

            if ("shangou_lh_001".equals(item.getRtaId())) {
                return new RtaIdAd(item.getRtaId(), RtaAd.shan_gou_1083);
            }
            log.warn("toRtaRealReq {} skip rtaId:{}", channel(), item.getRtaId());
            return null;
        }).filter(Objects::nonNull).collect(Collectors.toList());
        rtaRealReq.setAdList(adList);
        return rtaRealReq;
    }

    @Override
    public YoukuRtaResp toRtaResp(YoukuRtaReq rtaReq, RtaSrcResult result) {
        if (result == null || CollectionUtils.isEmpty(result.getResultList())) {
            return YoukuRtaResp.fail(rtaReq.getReqId());
        }
        List<YoukuRtaResp.RtaIdRetInfo> retList = rtaReq.getRtaIdList().stream().map(item -> {
            String accept = result.getResultList().stream()
                    .anyMatch(r -> Objects.equals(r.getRtaId(), item.getRtaId()) && r.isResult())
                    ? "Y" : "N";
            return new YoukuRtaResp.RtaIdRetInfo(item.getAdvertiserId(), item.getRtaId(), accept);
        }).collect(Collectors.toList());
        return YoukuRtaResp.ok(rtaReq.getReqId(), retList);
    }
}
