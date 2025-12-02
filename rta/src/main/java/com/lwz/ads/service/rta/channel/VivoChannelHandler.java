package com.lwz.ads.service.rta.channel;

import com.lwz.ads.constant.RtaAd;
import com.lwz.ads.constant.RtaChannel;
import com.lwz.ads.gen.VivoRta;
import com.lwz.ads.service.rta.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Vivo RTA 渠道处理器
 * 使用生成的 protobuf 类 com.lwz.ads.gen.VivoRta
 */
@Slf4j
@Component
public class VivoChannelHandler implements RtaChannelHandler<VivoRta.Request, VivoRta.Response> {

    @Override
    public RtaChannel channel() {
        return RtaChannel.vivo;
    }

    @Override
    public VivoRta.Response checkParam(VivoRta.Request rtaReq) {
        if (rtaReq == null) {
            return VivoRta.Response.newBuilder().setCode(0).setIsPutin(false).build();
        }
        if (StringUtils.isEmpty(rtaReq.getDid())) {
            return VivoRta.Response.newBuilder().setCode(0).setIsPutin(false).build();
        }
        return null;
    }

    @Override
    public RtaRealReq toRtaRealReq(VivoRta.Request rtaReq) {
        RtaRealReq r = new RtaRealReq();
        r.setChannel(channel());
        r.setReqId(rtaReq.getRequestId());

        // did_type: 0 => imei_md5, 1 => oaid （参考本项目其他渠道的用法）
        if (rtaReq.getDidType() == 0) {
            r.setImeiMd5(rtaReq.getDid());
        } else if (rtaReq.getDidType() == 1) {
            r.setOaid(rtaReq.getDid());
        }

        // 参照 QuttChannelHandler，静态配置需要问询的广告
        List<RtaIdAd> adList = Arrays.asList(
                new RtaIdAd("kslh_vivo_001", RtaAd.ks),
                new RtaIdAd("ksjslh_vivo_001", RtaAd.ks_lite),
                new RtaIdAd("aqy_vivo_001", RtaAd.aiqiyi)
        );
        r.setAdList(adList);
        return r;
    }

    @Override
    public VivoRta.Response toRtaResp(VivoRta.Request rtaReq, RtaSrcResult result) {
        boolean any = result != null && !CollectionUtils.isEmpty(result.getResultList())
                && result.getResultList().stream().anyMatch(RtaIdResult::isResult);

        List<Integer> typeIds = result == null || CollectionUtils.isEmpty(result.getResultList()) ?
                java.util.Collections.emptyList() :
                result.getResultList().stream()
                        .filter(RtaIdResult::isResult)
                        .map(RtaIdResult::getRtaId)
                        .filter(StringUtils::hasLength)
                        .map(s -> {
                            try { return Integer.valueOf(s); } catch (Exception e) { return null; }
                        })
                        .filter(Objects::nonNull)
                        .collect(Collectors.toList());

        VivoRta.Response.Builder b = VivoRta.Response.newBuilder()
                .setCode(0)
                .setIsPutin(any)
                .setCacheTime(3600);
        if (!typeIds.isEmpty()) {
            b.addAllType(typeIds);
        }
        return b.build();
    }
}

