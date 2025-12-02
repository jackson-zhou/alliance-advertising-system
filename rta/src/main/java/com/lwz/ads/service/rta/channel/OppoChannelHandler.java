package com.lwz.ads.service.rta.channel;

import com.lwz.ads.bean.rta.OppoRtaReq;
import com.lwz.ads.bean.rta.OppoRtaResp;
import com.lwz.ads.constant.RtaAd;
import com.lwz.ads.constant.RtaChannel;
import com.lwz.ads.service.rta.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * OPPO RTA 渠道处理器
 * 依据 pdf 提取的规范：
 * - 请求：JSON，字段 request_id, request_time, imei_md5, oaid, ad_type_list(List<Long>)
 * - 响应：{ret, msg, data{id, cache_time, agree_ad_list}}
 */
@Slf4j
@Component
public class OppoChannelHandler implements RtaChannelHandler<OppoRtaReq, OppoRtaResp> {

    @Override
    public RtaChannel channel() {
        return RtaChannel.oppo;
    }

    @Override
    public OppoRtaResp checkParam(OppoRtaReq rtaReq) {
        if (rtaReq == null) {
            return OppoRtaResp.error(null, "empty request");
        }
        if (CollectionUtils.isEmpty(rtaReq.getAd_type_list())) {
            return OppoRtaResp.error(rtaReq.getRequest_id(), "ad_type_list is empty");
        }
        if (!StringUtils.hasLength(rtaReq.getImei_md5()) && !StringUtils.hasLength(rtaReq.getOaid())) {
            return OppoRtaResp.error(rtaReq.getRequest_id(), "device id missing");
        }
        return null;
    }

    @Override
    public RtaRealReq toRtaRealReq(OppoRtaReq rtaReq) {
        RtaRealReq r = new RtaRealReq();
        r.setChannel(channel());
        r.setReqId(rtaReq.getRequest_id());
        r.setImeiMd5(rtaReq.getImei_md5());
        r.setOaid(rtaReq.getOaid());

        // 将 ad_type_list 数值映射为我们内部 RtaAd
        // 需要你提供正式映射；这里先做占位：
        // 假设：101028001 -> ks，101025821 -> ks_lite，101056841 -> aiqiyi
        List<RtaIdAd> adList = new ArrayList<>();
        for (Long adType : rtaReq.getAd_type_list()) {
            if (adType == null) continue;
            String rtaId = String.valueOf(adType);
            RtaAd ad = mapAdType(adType);
            if (ad != null) {
                adList.add(new RtaIdAd(rtaId, ad));
            } else {
                log.warn("toRtaRealReq {} skip ad_type:{}", channel(), adType);
            }
        }
        r.setAdList(adList);
        return r;
    }

    private RtaAd mapAdType(Long v) {
        if (v == null) return null;
        if (v == 101028001L) return RtaAd.ks;          // 占位映射
        if (v == 101025821L) return RtaAd.ks_lite;     // 占位映射
        if (v == 101056841L) return RtaAd.aiqiyi;      // 占位映射
        return null;
    }

    @Override
    public OppoRtaResp toRtaResp(OppoRtaReq rtaReq, RtaSrcResult result) {
        if (result == null || CollectionUtils.isEmpty(result.getResultList())) {
            // 无命中则返回空列表，但 ret=0；或按文档需要可以 ret=0 且空 agree_ad_list
            return OppoRtaResp.ok(rtaReq.getRequest_id(), new ArrayList<>(), 3600L);
        }
        List<Long> agreeList = result.getResultList().stream()
                .filter(Objects::nonNull)
                .filter(RtaIdResult::isResult)
                .map(RtaIdResult::getRtaId)
                .filter(StringUtils::hasLength)
                .map(s -> {
                    try { return Long.valueOf(s); } catch (Exception e) { return null; }
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        return OppoRtaResp.ok(rtaReq.getRequest_id(), agreeList, 3600L);
    }
}

