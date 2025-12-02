package com.lwz.ads.service.rta.channel;

import com.lwz.ads.bean.rta.*;
import com.lwz.ads.constant.RtaAd;
import com.lwz.ads.constant.RtaChannel;
import com.lwz.ads.service.rta.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * @author liweizhou 2024/12/31
 */
@Slf4j
@Component
public class XiaomiChannelHandler implements RtaChannelHandler<XiaomiRtaReq, XiaomiResp> {

    @Override
    public RtaChannel channel() {
        return RtaChannel.xiaomi;
    }

    @Override
    public XiaomiResp checkParam(XiaomiRtaReq rtaReq) {
        if (CollectionUtils.isEmpty(rtaReq.getAdReqs())) {
            return new XiaomiResp(400, "adReqs为空");
        }
        if (rtaReq.getTest() == 1) {
            XiaomiRtaResp rtaResp = new XiaomiRtaResp();
            rtaResp.setId(rtaReq.getId());
            rtaResp.setBidId(rtaReq.getId());
            rtaReq.getAdReqs().forEach(adReq -> {
                rtaResp.addResp(adReq.getToken(), true);
            });
            return new XiaomiResp(rtaResp);
        }
        return null;
    }

    @Override
    public RtaRealReq toRtaRealReq(XiaomiRtaReq rtaReq) {
        RtaRealReq rtaRealReq = new RtaRealReq();
        rtaRealReq.setChannel(channel());
        rtaRealReq.setReqId(rtaReq.getId());
        if (rtaReq.getDidType() == 0) {
            rtaRealReq.setImeiMd5(rtaReq.getDid());
        } else if (rtaReq.getDidType() == 1) {
            rtaRealReq.setOaid(rtaReq.getDid());
        }
        List<RtaIdAd> ads = rtaReq.getAdReqs().stream().map(XiaomiRtaReq.AdReq::getToken).map(rtaId -> {
            if ("leyuan_kslh_view".equals(rtaId) || "yjxd_kslh_view".equals(rtaId) || "klk_kslh_view".equals(rtaId) || "klk_ksnlh_view".equals(rtaId) || "YX_ksnlh_view".equals(rtaId)) {
                return new RtaIdAd(rtaId, RtaAd.ks);
            } else if ("leyuan_kslitelh_view".equals(rtaId) || "yjxd_kslitelh_view".equals(rtaId) || "klk_ksjsnlh_view".equals(rtaId) || "YX_ksjsnlh_view".equals(rtaId)) {
                return new RtaIdAd(rtaId, RtaAd.ks_lite);
            } else if ("maocheng_ks_activate".equals(rtaId) || "yjxd_kslx_laxin".equals(rtaId)) {
                return new RtaIdAd(rtaId, RtaAd.ks_new);
            } else if ("maocheng_kslite_activate".equals(rtaId) || "yjxd_kslitelx_laxin".equals(rtaId)) {
                return new RtaIdAd(rtaId, RtaAd.ks_lite_new);
            } else if ("maocheng_ximalaya_activate".equals(rtaId)) {
                return new RtaIdAd(rtaId, RtaAd.xima);
            } else if ("klk_wyyyy_view".equals(rtaId)) {
                return new RtaIdAd(rtaId, RtaAd.wyyyy);
            } else if ("426000".equals(rtaId)) {
                return new RtaIdAd(rtaId, RtaAd.youku_rta);
            }  else if ("426001".equals(rtaId)) {
                return new RtaIdAd(rtaId, RtaAd.youku_rta);
            } else if ("klk_gdlh_view".equals(rtaId)) {
                return new RtaIdAd(rtaId, RtaAd.gaode);
            }
            log.warn("toRtaRealReq {} skip rtaId:{}", channel(), rtaId);
            return null;
        }).filter(Objects::nonNull).collect(Collectors.toList());
        rtaRealReq.setAdList(ads);
        return rtaRealReq;
    }

    @Override
    public XiaomiResp toRtaResp(XiaomiRtaReq rtaReq, RtaSrcResult result) {
        XiaomiRtaResp rtaResp = new XiaomiRtaResp();
        rtaResp.setId(rtaReq.getId());
        rtaResp.setBidId(rtaReq.getId());

        Map<String, Boolean> map = result == null || CollectionUtils.isEmpty(result.getResultList())
                ? Collections.emptyMap()
                : result.getResultList().stream().collect(Collectors.toMap(RtaIdResult::getRtaId, RtaIdResult::isResult));
        rtaReq.getAdReqs().forEach(adReq -> {
            rtaResp.addResp(adReq.getToken(), map.containsKey(adReq.getToken()) && map.get(adReq.getToken()));
        });
        return new XiaomiResp(rtaResp);
    }
}
