package com.lwz.ads.service.rta.channel;

import com.lwz.ads.constant.RtaAd;
import com.lwz.ads.constant.RtaChannel;
import com.lwz.ads.gen.BaiduRta;
import com.lwz.ads.service.rta.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * @author liweizhou 2025/4/6
 */
@Slf4j
@Component
public class BaiduChannelHandler implements RtaChannelHandler<BaiduRta.RtaApiRequest, BaiduRta.RtaApiResponse> {

    @Override
    public RtaChannel channel() {
        return RtaChannel.baidu;
    }

    @Override
    public BaiduRta.RtaApiResponse checkParam(BaiduRta.RtaApiRequest rtaReq) {
        return null;
    }

    @Override
    public RtaRealReq toRtaRealReq(BaiduRta.RtaApiRequest rtaReq) {
        RtaRealReq rtaRealReq = new RtaRealReq();
        rtaRealReq.setChannel(channel());
        rtaRealReq.setReqId(String.valueOf(rtaReq.getQid()));
        rtaRealReq.setOaid(rtaReq.getDeviceInfo().getOaid().toStringUtf8());
        rtaRealReq.setOaidMd5(rtaReq.getDeviceInfo().getOaidMd5().toStringUtf8());
        rtaRealReq.setImeiMd5(rtaReq.getDeviceInfo().getImeiMd5().toStringUtf8());
        List<RtaIdAd> adList = new ArrayList<>(1);
        // 在BaiduRta.RtaApiResponse executeRtaBaidu(String rtaId, BaiduRta.RtaApiRequest rtaReq) 方法里, 利用废弃的字段来保存rtaId
        String rtaId = rtaReq.getDeviceIdMd5();
        switch (rtaId) {
            //对应快手的主站拉回kwai lahui
            case "kuaishou_lh_001":
            case "kslh":
                adList.add(new RtaIdAd(rtaId, RtaAd.ks));
                break;
            case "ksjslh":
                adList.add(new RtaIdAd(rtaId, RtaAd.ks_lite));
                break;
            case "kslx":
                adList.add(new RtaIdAd(rtaId, RtaAd.ks_new));
                break;
            case "ksjslx":
                adList.add(new RtaIdAd(rtaId, RtaAd.ks_lite_new));
                break;
            case "youku":
                adList.add(new RtaIdAd(rtaId, RtaAd.youku));
                break;
            case "eleme":
                adList.add(new RtaIdAd(rtaId, RtaAd.eleme));
                break;
            default:
                log.warn("toRtaRealReq {} skip rtaId:{}", channel(), rtaId);
                break;
        }
        rtaRealReq.setAdList(adList);
        return rtaRealReq;
    }

    @Override
    public BaiduRta.RtaApiResponse toRtaResp(BaiduRta.RtaApiRequest rtaReq, RtaSrcResult result) {

        boolean accept = result != null
                && result.getResultList() != null
                && result.getResultList().stream().anyMatch(RtaIdResult::isResult);

        return BaiduRta.RtaApiResponse.newBuilder()
                .setQid(rtaReq.getQid())
                .setRes(accept ? BaiduRta.ResType.ALL : BaiduRta.ResType.NONE)
                .setUserScore(100)
                .build();
    }
}
