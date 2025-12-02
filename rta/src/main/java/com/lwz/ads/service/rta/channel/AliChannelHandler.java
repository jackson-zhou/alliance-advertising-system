package com.lwz.ads.service.rta.channel;

import com.lwz.ads.bean.rta.AliRtaReq;
import com.lwz.ads.bean.rta.AliRtaResp;
import com.lwz.ads.constant.RtaAd;
import com.lwz.ads.constant.RtaChannel;
import com.lwz.ads.service.rta.*;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * @author liweizhou 2025/4/6
 */
@Component
public class AliChannelHandler implements RtaChannelHandler<AliRtaReq, AliRtaResp> {

    @Override
    public RtaChannel channel() {
        return RtaChannel.ali;
    }

    @Override
    public AliRtaResp checkParam(AliRtaReq rtaReq) {
        if (StringUtils.isEmpty(rtaReq.getOaid())
                && StringUtils.isEmpty(rtaReq.getOaid_md5())
                && StringUtils.isEmpty(rtaReq.getImei_md5())) {
            return new AliRtaResp();
        }
        if ("0341ceb6-90eb-460b-8cd2-6770b21c4481".equals(rtaReq.getOaid_md5())) {
            AliRtaResp resp = new AliRtaResp();
            resp.setBidding(1);
            return resp;
        }
        if ("3effdf9d-fdbf-30f9-f74b-275f03f61d13".equals(rtaReq.getOaid_md5())) {
            AliRtaResp resp = new AliRtaResp();
            resp.setBidding(0);
            return resp;
        }
        return null;
    }

    @Override
    public RtaRealReq toRtaRealReq(AliRtaReq rtaReq) {
        RtaRealReq rtaRealReq = new RtaRealReq();
        rtaRealReq.setChannel(channel());
        rtaRealReq.setReqId(rtaReq.getRequest_id());
        rtaRealReq.setOaid(rtaReq.getOaid());
        rtaRealReq.setOaidMd5(rtaReq.getOaid_md5());
        rtaRealReq.setImeiMd5(rtaReq.getImei_md5());
        List<RtaIdAd> adList = new ArrayList<>();
        String rtaId = rtaReq.getRtaId();
        if ("kslx_ali".equals(rtaId)) {
            adList.add(new RtaIdAd(rtaId, RtaAd.ks_new));
        } else if ("ksjslx_ali".equals(rtaId)) {
            adList.add(new RtaIdAd(rtaId, RtaAd.ks_lite_new));
        } else if ("kslh_ali".equals(rtaId)) {
            adList.add(new RtaIdAd(rtaId, RtaAd.ks));
        } else if ("ksjslh_ali".equals(rtaId)) {
            adList.add(new RtaIdAd(rtaId, RtaAd.ks_lite));
        } else if ("aqy_ali".equals(rtaId)) {
            adList.add(new RtaIdAd(rtaId, RtaAd.aiqiyi));
        }
        rtaRealReq.setAdList(adList);
        return rtaRealReq;
    }

    @Override
    public AliRtaResp toRtaResp(AliRtaReq rtaReq, RtaSrcResult result) {
        AliRtaResp resp = new AliRtaResp();
        boolean bidding = result != null
                && !CollectionUtils.isEmpty(result.getResultList())
                && result.getResultList().stream().anyMatch(RtaIdResult::isResult);
        resp.setBidding(bidding ? 1 : 0);
        return resp;
    }
}
