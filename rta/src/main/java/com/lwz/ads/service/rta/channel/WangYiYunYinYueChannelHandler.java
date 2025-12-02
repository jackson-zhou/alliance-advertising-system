package com.lwz.ads.service.rta.channel;

import com.lwz.ads.bean.rta.WangYiYunYinYueRtaReq;
import com.lwz.ads.bean.rta.WangYiYunYinYueRtaResp;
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
 * 网易云音乐渠道处理器
 */
@Slf4j
@Component
public class WangYiYunYinYueChannelHandler implements RtaChannelHandler<WangYiYunYinYueRtaReq, WangYiYunYinYueRtaResp> {

    @Override
    public RtaChannel channel() {
        return RtaChannel.wangyiyunyinyue;
    }

    @Override
    public WangYiYunYinYueRtaResp checkParam(WangYiYunYinYueRtaReq rtaReq) {
        if (rtaReq == null
                || !StringUtils.hasLength(rtaReq.getReq_id())
                || CollectionUtils.isEmpty(rtaReq.getRta_plan_ids())
                || rtaReq.getDevice() == null) {
            String id = rtaReq == null ? "" : rtaReq.getReq_id();
            return WangYiYunYinYueRtaResp.error(id, 1, "invalid param");
        }

        // 检查设备信息，至少需要有一个设备标识
        WangYiYunYinYueRtaReq.Device device = rtaReq.getDevice();
        if (!StringUtils.hasLength(device.getImei_md5())
                && !StringUtils.hasLength(device.getOaid_md5())
                && !StringUtils.hasLength(device.getIdfa_md5())
                && !StringUtils.hasLength(device.getCaid())
                && !StringUtils.hasLength(device.getOaid())
                && !StringUtils.hasLength(device.getIdfa())) {
            return WangYiYunYinYueRtaResp.error(rtaReq.getReq_id(), 1, "device info is required");
        }
        // test
        if ("0341ceb6-90eb-460b-8cd2-6770b21c4481".equals(device.getOaid())) {
            List<WangYiYunYinYueRtaResp.PlanResult> planResults = new ArrayList<>();
            for (String planId : rtaReq.getRta_plan_ids()) {
                WangYiYunYinYueRtaResp.PlanResult planResult = new WangYiYunYinYueRtaResp.PlanResult();
                planResult.setRta_plan_id(planId);
                planResult.setIs_bidding(1);// 投放
                planResults.add(planResult);
            }
            return WangYiYunYinYueRtaResp.ok(rtaReq.getReq_id(), planResults);
        }
        if ("3effdf9d-fdbf-30f9-f74b-275f03f61d13".equals(device.getOaid())) {
            List<WangYiYunYinYueRtaResp.PlanResult> planResults = new ArrayList<>();
            for (String planId : rtaReq.getRta_plan_ids()) {
                WangYiYunYinYueRtaResp.PlanResult planResult = new WangYiYunYinYueRtaResp.PlanResult();
                planResult.setRta_plan_id(planId);
                planResult.setIs_bidding(0);// 不投放
                planResults.add(planResult);
            }
            return WangYiYunYinYueRtaResp.ok(rtaReq.getReq_id(), planResults);
        }
        return null;
    }

    @Override
    public RtaRealReq toRtaRealReq(WangYiYunYinYueRtaReq rtaReq) {
        RtaRealReq rtaRealReq = new RtaRealReq();
        rtaRealReq.setChannel(channel());
        rtaRealReq.setReqId(rtaReq.getReq_id());
        
        // 设置设备信息
        WangYiYunYinYueRtaReq.Device device = rtaReq.getDevice();
        rtaRealReq.setImeiMd5(device.getImei_md5());
        rtaRealReq.setOaid(device.getOaid());
        rtaRealReq.setOaidMd5(device.getOaid_md5());

        // 将rta_plan_ids映射为RtaIdAd列表
        List<RtaIdAd> adList = rtaReq.getRta_plan_ids().stream().map(rtaId -> {
            // 这里按业务需要将对方的计划ID映射到我们内部广告源
            // 可以根据实际业务需求进行映射，这里先映射为默认的广告源
            switch (rtaId) {
                case "13962":
                    return new RtaIdAd(rtaId, RtaAd.shan_gou_1083);
                case "13863":
                    return new RtaIdAd(rtaId, RtaAd.shan_gou);
                case "13979":
                    return new RtaIdAd(rtaId, RtaAd.eleme_1082);
                default:
                    break;
            }
            log.warn("toRtaRealReq {} skip rtaId:{}", channel(), rtaId);
            return null;
        }).filter(Objects::nonNull).collect(Collectors.toList());

        rtaRealReq.setAdList(adList);
        return rtaRealReq;
    }

    @Override
    public WangYiYunYinYueRtaResp toRtaResp(WangYiYunYinYueRtaReq rtaReq, RtaSrcResult result) {
        List<WangYiYunYinYueRtaResp.PlanResult> planResults = new ArrayList<>();
        
        if (result != null && !CollectionUtils.isEmpty(result.getResultList())) {
            // 根据RtaSrcResult构建PlanResult列表
            for (RtaIdResult r : result.getResultList()) {
                WangYiYunYinYueRtaResp.PlanResult planResult = new WangYiYunYinYueRtaResp.PlanResult();
                planResult.setRta_plan_id(r.getRtaId());
                planResult.setIs_bidding(r.isResult() ? 1 : 0);
                planResults.add(planResult);
            }
        } else {
            // 如果没有结果，为所有请求的计划ID返回不投放
            for (String planId : rtaReq.getRta_plan_ids()) {
                WangYiYunYinYueRtaResp.PlanResult planResult = new WangYiYunYinYueRtaResp.PlanResult();
                planResult.setRta_plan_id(planId);
                planResult.setIs_bidding(0);
                planResults.add(planResult);
            }
        }

        return WangYiYunYinYueRtaResp.ok(rtaReq.getReq_id(), planResults);
    }
}
