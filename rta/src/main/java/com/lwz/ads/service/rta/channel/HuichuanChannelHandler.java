package com.lwz.ads.service.rta.channel;

import com.lwz.ads.bean.rta.HuichuanRtaReq;
import com.lwz.ads.bean.rta.HuichuanRtaResp;
import com.lwz.ads.constant.RtaAd;
import com.lwz.ads.constant.RtaChannel;
import com.lwz.ads.service.rta.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 超级汇川信息流RTA渠道处理器
 * 
 * 文档要求：
 * - 无缓存下RTA请求需要40ms内返回结果
 * - 60分钟缓存需要100ms内返回结果
 * 
 * @author jackson.zhou 2025/10/10
 */
@Slf4j
@Component
public class HuichuanChannelHandler implements RtaChannelHandler<HuichuanRtaReq, HuichuanRtaResp> {

    @Override
    public RtaChannel channel() {
        return RtaChannel.huichuan;
    }

    @Override
    public HuichuanRtaResp checkParam(HuichuanRtaReq rtaReq) {
        // 检查必要参数
        if (rtaReq == null) {
            log.warn("checkParam {} rtaReq is null", channel());
            return HuichuanRtaResp.notBidding();
        }
        
        if (!StringUtils.hasText(rtaReq.getRequestId())) {
            log.warn("checkParam {} requestId is empty", channel());
            return HuichuanRtaResp.notBidding();
        }
        
        // 检查设备ID，至少要有一个设备标识
        if (!StringUtils.hasText(rtaReq.getOaid()) 
                && !StringUtils.hasText(rtaReq.getOaidMd5())
                && !StringUtils.hasText(rtaReq.getImeiMd5())
                && !StringUtils.hasText(rtaReq.getIdfaMd5())) {
            log.warn("checkParam {} all device id is empty, requestId:{}", channel(), rtaReq.getRequestId());
            return HuichuanRtaResp.notBidding();
        }
        
        // 检查无效的设备ID
        if ("00000000000000000000000000000000".equals(rtaReq.getOaid())) {
            log.warn("checkParam {} invalid oaid, requestId:{}", channel(), rtaReq.getRequestId());
            return HuichuanRtaResp.notBidding();
        }
        
        return null;
    }

    @Override
    public RtaRealReq toRtaRealReq(HuichuanRtaReq rtaReq) {
        RtaRealReq rtaRealReq = new RtaRealReq();
        rtaRealReq.setChannel(channel());
        rtaRealReq.setReqId(rtaReq.getRequestId());
        
        // 设置设备ID（RtaRealReq主要用于Android设备）
        rtaRealReq.setOaid(rtaReq.getOaid());
        rtaRealReq.setOaidMd5(rtaReq.getOaidMd5());
        rtaRealReq.setImeiMd5(rtaReq.getImeiMd5());
        // 注：RtaRealReq不支持idfa_md5字段，iOS设备的idfa信息暂不处理
        
        // 配置需要查询的广告列表
        // 这里根据实际需要配置支持的广告类型
        List<RtaIdAd> adList = new ArrayList<>();
        String rtaId = rtaReq.getRtaid();
        switch (rtaId) {
            // 快手主站拉回
            case "kuaishou_lh_001":
                adList.add(new RtaIdAd(rtaId, RtaAd.ks));
                break;
        
            default:
                log.warn("toRtaRealReq {} skip rtaId:{}", channel(), rtaId);
                break;
        }

        
        rtaRealReq.setAdList(adList);
        return rtaRealReq;
    }

    @Override
    public HuichuanRtaResp toRtaResp(HuichuanRtaReq rtaReq, RtaSrcResult result) {
        // 检查结果
        if (result == null || CollectionUtils.isEmpty(result.getResultList())) {
            log.info("toRtaResp {} no result, requestId:{}", channel(), rtaReq.getRequestId());
            return HuichuanRtaResp.notBidding();
        }
        
        // 检查是否有参竞的广告
        List<RtaIdResult> biddingResults = result.getResultList().stream()
                .filter(RtaIdResult::isResult)
                .collect(Collectors.toList());
        
        if (biddingResults.isEmpty()) {
            log.info("toRtaResp {} no bidding result, requestId:{}", channel(), rtaReq.getRequestId());
            return HuichuanRtaResp.notBidding();
        }
        
        // 全部账号都参竞的情况，可以不传ads
        log.info("toRtaResp {} success, requestId:{}, biddingCount:{}", 
                channel(), rtaReq.getRequestId(), biddingResults.size());
        
        // 这里返回所有账户都参竞
        // 如果需要指定特定账户或策略参竞，可以在ads中添加具体信息
        return HuichuanRtaResp.success();
        
        // 如果需要指定特定账户参竞，可以使用如下方式：
        // HuichuanRtaResp resp = HuichuanRtaResp.success();
        // for (RtaIdResult rtaIdResult : biddingResults) {
        //     // 根据实际业务逻辑，添加对应的广告信息
        //     // resp.addAd(HuichuanRtaResp.Ad.ofAdvertisingType(advertisingType));
        // }
        // return resp;
    }

}

