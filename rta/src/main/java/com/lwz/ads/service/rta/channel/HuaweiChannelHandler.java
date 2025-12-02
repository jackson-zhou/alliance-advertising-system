package com.lwz.ads.service.rta.channel;

import com.lwz.ads.bean.rta.HwRtaReq;
import com.lwz.ads.bean.rta.HwRtaResp;
import com.lwz.ads.constant.RtaAd;
import com.lwz.ads.constant.RtaChannel;
import com.lwz.ads.service.rta.*;
import com.lwz.ads.util.YoukuSignUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * @author liweizhou 2025/1/1
 */
@Slf4j
@Component
public class HuaweiChannelHandler implements RtaChannelHandler<HwRtaReq, HwRtaResp> {

    @Override
    public RtaChannel channel() {
        return RtaChannel.huawei;
    }

    @Override
    public HwRtaResp checkParam(HwRtaReq rtaReq) {
        String content = StringUtils.hasLength(rtaReq.getOaid())
                ? rtaReq.getRequestId() + rtaReq.getRequestTime() + rtaReq.getOaid().toUpperCase()
                : rtaReq.getRequestId() + rtaReq.getRequestTime();
        String secret = Objects.equals(rtaReq.getHwId(), "ks") ? "Zor3+nLgYyNLflkUGY99EqcT3dbd8wIJ/xFgVKEgOlQ="
                : "oAWBRaTK2zHPBNGnbTIKVR7agNJYYOfDydDkWThTLFg=";
        String sign = YoukuSignUtil.encrypt(content, secret, "HmacSha256");
        if (!Objects.equals(sign, rtaReq.getSign())) {
            HwRtaResp resp = new HwRtaResp();
            resp.setRetCode(1);
            resp.setErrorMsg("auth failed");
            return resp;
        }

        // test
        if ("0341ceb6-90eb-460b-8cd2-6770b21c4481".equals(rtaReq.getOaid())) {
            HwRtaResp hwRtaResp = new HwRtaResp();
            hwRtaResp.setResult("yes");
            if (rtaReq.getRtaIdList() != null) {
                rtaReq.getRtaIdList().forEach(hwRtaResp::addRtaId);
            }
            return hwRtaResp;
        }
        if ("3effdf9d-fdbf-30f9-f74b-275f03f61d13".equals(rtaReq.getOaid())) {
            return HwRtaResp.result(false);
        }
        if (CollectionUtils.isEmpty(rtaReq.getRtaIdList())) {
            log.warn("executeRtaHw rtaIdEmpty oaid:{} rtaReq:{}", rtaReq.getOaid(), rtaReq);
            return HwRtaResp.result(false);
        }
        return null;
    }

    @Override
    public RtaRealReq toRtaRealReq(HwRtaReq rtaReq) {
        RtaRealReq rtaRealReq = new RtaRealReq();
        rtaRealReq.setChannel(channel());
        rtaRealReq.setReqId(rtaReq.getRequestId());
        rtaRealReq.setOaid(rtaReq.getOaid());
        List<RtaIdAd> ads = rtaReq.getRtaIdList().stream().map(rtaId -> {
            switch (rtaId) {
                case "quankuks":
                case "kslh29":
                case "kslh07":
                    return new RtaIdAd(rtaId, RtaAd.ks);
                case "quankuksjs":
                case "ksjslh11":
                    return new RtaIdAd(rtaId, RtaAd.ks_lite);
                case "14kslx14":
                    return new RtaIdAd(rtaId, RtaAd.ks_new);
                case "13kslx13":
                    return new RtaIdAd(rtaId, RtaAd.ks_new_v2);
                case "13ksljsx29":
                    return new RtaIdAd(rtaId, RtaAd.ks_lite_new_v2);
                case "aqylh001":
                    return new RtaIdAd(rtaId, RtaAd.aiqiyi);
                case "426000":
                case "426001":
                case "426002":
                    return new RtaIdAd(rtaId, RtaAd.youku_rta);
                case "youkulh001":
                    return new RtaIdAd("426002", RtaAd.youku_rta);
                case "gdlhhw":
                    return new RtaIdAd(rtaId, RtaAd.gaode);
                case "sglhg001":
                    return new RtaIdAd(rtaId, RtaAd.shan_gou_1083);
                case "elmelhg1073":
                    return new RtaIdAd(rtaId, RtaAd.eleme);
                default:
                    log.warn("toRtaRealReq {} skip rtaId:{}", channel(), rtaId);
                    return null;
            }
        }).filter(Objects::nonNull).collect(Collectors.toList());
        rtaRealReq.setAdList(ads);
        return rtaRealReq;
    }

    @Override
    public HwRtaResp toRtaResp(HwRtaReq rtaReq, RtaSrcResult result) {
        if (result == null || CollectionUtils.isEmpty(result.getResultList())) {
            return HwRtaResp.result(false);
        }
        if (result.getResultList().stream().noneMatch(RtaIdResult::isResult)) {
            return HwRtaResp.result(false);
        }
        HwRtaResp resp = HwRtaResp.result(true);
        for (RtaIdResult rtaIdResult : result.getResultList()) {
            if (rtaIdResult.isResult()) {
                // 找到原始请求中映射到当前rtaId的所有originalRtaId
                if (rtaReq.getRtaIdList() != null) {
                    for (String originalRtaId : rtaReq.getRtaIdList()) {
                        // 获取原始rtaId映射后的值
                        String mappedRtaId = getMappedRtaId(originalRtaId);
                        // 如果映射后的值等于RTA返回的rtaId，则添加原始rtaId
                        if (mappedRtaId != null && mappedRtaId.equals(rtaIdResult.getRtaId())) {
                            resp.addRtaId(originalRtaId);
                        }
                    }
                }
            }
        }
        return resp;
    }

    /**
     * 获取原始rtaId映射后的值，与toRtaRealReq中的映射逻辑保持一致
     */
    private String getMappedRtaId(String rtaId) {
        switch (rtaId) {
            case "quankuks":
            case "kslh29":
            case "kslh07":
            case "quankuksjs":
            case "ksjslh11":
            case "14kslx14":
            case "13kslx13":
            case "13ksljsx29":
            case "aqylh001":
            case "426000":
            case "426001":
            case "426002":
            case "gdlhhw":
            case "sglhg001":
                return rtaId; // 这些保持原样
            case "youkulh001":
                return "426002"; // youkulh001映射到426002
            default:
                return null;
        }
    }
}
