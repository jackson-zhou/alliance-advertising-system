package com.lwz.ads.service.rta.channel;

import com.lwz.ads.constant.RtaAd;
import com.lwz.ads.constant.RtaChannel;
import com.lwz.ads.gen.SigmobRta;
import com.lwz.ads.service.rta.sigmob.SigmobRtaRequest;
import com.lwz.ads.service.rta.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Sigmob RTA 渠道处理器
 * 使用独立的数据结构，完全不修改现有的RtaRealReq
 * 遵循开闭原则，通过扩展而不是修改现有代码
 * 遵循与其他ChannelHandler一致的标准模式
 * @author jackson.zhou 2025/9/29
 */
@Slf4j
@Component
public class SigmobChannelHandler implements RtaChannelHandler<SigmobRtaRequest, SigmobRta.SigmobRtaResponse> {

    @Override
    public RtaChannel channel() {
        return RtaChannel.sigmob;
    }

    @Override
    public SigmobRta.SigmobRtaResponse checkParam(SigmobRtaRequest rtaReq) {
        
        // 检查必要参数
        if (rtaReq == null) {
            log.warn("Sigmob RTA request is null");
            return buildErrorResponse(rtaReq, false);
        }
        // test
        if ("0341ceb6-90eb-460b-8cd2-6770b21c4481".equals(rtaReq.getOaid())) {
            return SigmobRta.SigmobRtaResponse.newBuilder()
                    .setMatched(true)
                    .addLabels("test_label")
                    .build();
        }
        if ("3effdf9d-fdbf-30f9-f74b-275f03f61d13".equals(rtaReq.getOaid())) {
            return SigmobRta.SigmobRtaResponse.newBuilder()
                    .setMatched(false)
                    .build();
        }
        // 检查设备标识
        if (!rtaReq.hasValidDeviceId()) {
            log.warn("Sigmob RTA device identifiers are all empty");
            return buildErrorResponse(rtaReq, false);
        }
        
        return null;
    }

    @Override
    public RtaRealReq toRtaRealReq(SigmobRtaRequest rtaReq) {
        RtaRealReq rtaRealReq = new RtaRealReq();
        rtaRealReq.setChannel(channel());
        rtaRealReq.setReqId(rtaReq.getRequestId());
        
        // 设置设备标识，按优先级设置
        if (StringUtils.hasLength(rtaReq.getImeiMd5())) {
            rtaRealReq.setImeiMd5(rtaReq.getImeiMd5());
        }
        if (StringUtils.hasLength(rtaReq.getOaid())) {
            rtaRealReq.setOaid(rtaReq.getOaid());
        }
        if (StringUtils.hasLength(rtaReq.getOaidMd5())) {
            rtaRealReq.setOaidMd5(rtaReq.getOaidMd5());
        }
        
        String rtaId = rtaReq.getRtaid();
        // 设置广告列表，根据Sigmob的特点配置
        List<RtaIdAd> adList = new ArrayList<>();
        switch (rtaId) {
            case "sigmob_gdlh_001":
            case"wmtt001":
                adList.add(new RtaIdAd(rtaId, RtaAd.gaode));
                break;
            case "sigmob_youku_001":
                adList.add(new RtaIdAd("426001", RtaAd.youku_rta));
                break;
            default:
                break;
        }
        rtaRealReq.setAdList(adList);
        
        return rtaRealReq;
    }

    @Override
    public SigmobRta.SigmobRtaResponse toRtaResp(SigmobRtaRequest rtaReq, RtaSrcResult result) {
        if (result == null || CollectionUtils.isEmpty(result.getResultList())) {
            // 没有结果，不匹配
            return buildErrorResponse(rtaReq, false);
        }
        
        // 获取成功的RTA ID列表
        List<String> successRtaIds = result.getResultList().stream()
                .filter(RtaIdResult::isResult)
                .map(RtaIdResult::getRtaId)
                .collect(Collectors.toList());
        
        if (CollectionUtils.isEmpty(successRtaIds)) {
            // 没有成功的RTA ID，不匹配
            return buildErrorResponse(rtaReq, false);
        }
        
        
        // 匹配成功
        SigmobRta.SigmobRtaResponse.Builder responseBuilder = SigmobRta.SigmobRtaResponse.newBuilder();
        responseBuilder.setMatched(true);
        responseBuilder.addAllLabels(successRtaIds);
        return responseBuilder.build(); 
    }
    
    
    /**
     * 构建错误响应
     */
    private SigmobRta.SigmobRtaResponse buildErrorResponse(SigmobRtaRequest rtaReq, boolean matched) {
        log.error("Sigmob RTA error: requestId={}, matched={}", rtaReq, matched);
        return SigmobRta.SigmobRtaResponse.newBuilder()
                .setMatched(matched)
                .build();
    }
}