package com.lwz.ads.service.rta.channel;

import com.lwz.ads.constant.RtaAd;
import com.lwz.ads.constant.RtaChannel;
import com.lwz.ads.gen.KsRta;
import com.lwz.ads.service.rta.*;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @author liweizhou 2025/4/6
 */
@Component
public class KwaiChannelHandler implements RtaChannelHandler<KsRta.Req, KsRta.Resp> {

    @Override
    public RtaChannel channel() {
        return RtaChannel.kwai;
    }

    @Override
    public KsRta.Resp checkParam(KsRta.Req rtaReq) {
        if (rtaReq.getDidMd5().isEmpty() && rtaReq.getOaidMd5().isEmpty() && rtaReq.getOaid().isEmpty()) {
            return KsRta.Resp.newBuilder()
                    .setId(rtaReq.getId())
                    .setResultType(KsRta.Resp.ResultType.NONE)
                    .build();
        }
        return null;
    }

    @Override
    public RtaRealReq toRtaRealReq(KsRta.Req rtaReq) {
        RtaRealReq rtaRealReq = new RtaRealReq();
        rtaRealReq.setChannel(channel());
        rtaRealReq.setReqId(rtaReq.getId());
        rtaRealReq.setImeiMd5(rtaReq.getDidMd5());
        rtaRealReq.setOaidMd5(rtaReq.getOaidMd5());
        rtaRealReq.setOaid(rtaReq.getOaid());
        List<RtaIdAd> adList = Arrays.asList(
                new RtaIdAd("777888", RtaAd.aiqiyi)
        );
        rtaRealReq.setAdList(adList);
        return rtaRealReq;
    }

    @Override
    public KsRta.Resp toRtaResp(KsRta.Req rtaReq, RtaSrcResult result) {
        if (result == null || CollectionUtils.isEmpty(result.getResultList())) {
            return KsRta.Resp.newBuilder()
                    .setId(rtaReq.getId())
                    .setResultType(KsRta.Resp.ResultType.NONE)
                    .build();
        }
        List<Long> strategyIds = result.getResultList().stream()
                .filter(RtaIdResult::isResult)
                .map(RtaIdResult::getRtaId)
                .filter(StringUtils::hasLength)
                .map(Long::valueOf)
                .collect(Collectors.toList());
        KsRta.Resp.Builder builder = KsRta.Resp.newBuilder()
                .setId(rtaReq.getId())
                .setResultType(KsRta.Resp.ResultType.PART);
        strategyIds.forEach(id -> {
            builder.addResult(KsRta.RtaResult.newBuilder().setStrategyId(id).build());
        });
        return builder.build();
    }
}
