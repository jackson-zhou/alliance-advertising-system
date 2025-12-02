package com.lwz.ads.service.rta.channel;

import com.lwz.ads.bean.rta.QttRtaExRequest;
import com.lwz.ads.constant.RtaAd;
import com.lwz.ads.constant.RtaChannel;
import com.lwz.ads.gen.QttRta;
import com.lwz.ads.service.rta.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 趣头条 RTA 渠道处理器
 * 使用 QttRtaExRequest 包装类来传递业务层的 rtaId 信息
 * 
 * @author liweizhou 2025/3/7
 */
@Slf4j
@Component
public class QuttChannelHandler implements RtaChannelHandler<QttRtaExRequest, QttRta.RTAResponse> {
    
    @Override
    public RtaChannel channel() {
        return RtaChannel.qtt;
    }

    @Override
    public QttRta.RTAResponse checkParam(QttRtaExRequest extReq) {
        QttRta.RTARequest rtaReq = extReq.getRequest();
        
        if (rtaReq.getDevice().getDevIdList().isEmpty()) {
            return QttRta.RTAResponse.newBuilder().setSuccess(true).setStatusCode(QttRta.StatusCode.BID_ABANDON).build();
        }
        if (rtaReq.getDevice().getDevId(0).getId().equals("0f46a5447c5e07fb06fd53f236622e09")) {
            return QttRta.RTAResponse.newBuilder().setSuccess(true).setStatusCode(QttRta.StatusCode.BID_ALL).build();
        }
        if (rtaReq.getDevice().getDevId(0).getId().equals("3da61efe1372e245bf477ab682496323")) {
            return QttRta.RTAResponse.newBuilder().setSuccess(true).setStatusCode(QttRta.StatusCode.BID_ABANDON).build();
        }
        if (rtaReq.getDevice().getDevId(0).getId().equals("cf08de071c143c737a6c5ce26ca37435")) {
            return QttRta.RTAResponse.newBuilder().setSuccess(true).setStatusCode(QttRta.StatusCode.BID_EXCLUDE_PART).build();
        }
        return null;
    }

    @Override
    public RtaRealReq toRtaRealReq(QttRtaExRequest extReq) {
        QttRta.RTARequest rtaReq = extReq.getRequest();
        
        RtaRealReq rtaRealReq = new RtaRealReq();
        rtaRealReq.setChannel(channel());
        rtaRealReq.setReqId(rtaReq.getReqId());
        
        // 解析设备 ID
        for (QttRta.DeviceId deviceId : rtaReq.getDevice().getDevIdList()) {
            if (deviceId.getType() == QttRta.DeviceIdType.OAID) {
                if (deviceId.getIsMd5()) {
                    rtaRealReq.setOaidMd5(deviceId.getId());
                } else {
                    rtaRealReq.setOaid(deviceId.getId());
                }
            }
            else if (deviceId.getType() == QttRta.DeviceIdType.IMEI) {
                if (deviceId.getIsMd5()) {
                    rtaRealReq.setImeiMd5(deviceId.getId());
                }
            }
        }

        // 根据 ExtRTARequest 中的 rtaId 查询指定的广告主
        List<RtaIdAd> adList = new ArrayList<>();
        String rtaId = extReq.getRtaId();

        switch (rtaId) {
            case "tatata":
                adList.add(new RtaIdAd("tatata_qtt_001", RtaAd.tatata));
                break;
            case "xmly":
            case "ximalaya":
                adList.add(new RtaIdAd("xmlylh_qtt_001", RtaAd.ximalaya));
                break;
            case "baidu":
                adList.add(new RtaIdAd("sblh_qtt_001", RtaAd.baidu));
                break;
            case "gaode":
                adList.add(new RtaIdAd("gdlh_qtt_001", RtaAd.gaode));
                break;
            case "shan_gou":
            case "shangou":
                adList.add(new RtaIdAd("shan_gou", RtaAd.shan_gou));
                break;
            case "eleme":
                adList.add(new RtaIdAd("eleme_qtt_001", RtaAd.eleme));
                break;
            case "eleme_yx":
                adList.add(new RtaIdAd("eleme_yx", RtaAd.eleme_yx));
                break;
            case "youkulh001":
                adList.add(new RtaIdAd("426002", RtaAd.youku_rta));
                break;
            case "shangou_lh_002":
                adList.add(new RtaIdAd("shangou_lh_002", RtaAd.shan_gou_1083));
                break;
            default:
                log.warn("toRtaRealReq {} invalid rtaId:{}", channel(), rtaId);
                break;
        }
        
        log.debug("查询广告主: rtaId={}, adList={}", rtaId, adList);
        
        rtaRealReq.setAdList(adList);
        return rtaRealReq;
    }

    @Override
    public QttRta.RTAResponse toRtaResp(QttRtaExRequest extReq, RtaSrcResult result) {
        List<String> strategyIds = result == null || CollectionUtils.isEmpty(result.getResultList()) ? Collections.emptyList()
                : result.getResultList().stream()
                .filter(RtaIdResult::isResult)
                .map(RtaIdResult::getRtaId)
                .collect(Collectors.toList());
        return QttRta.RTAResponse.newBuilder()
                .setStatusCode(QttRta.StatusCode.BID_EXCLUDE_PART)
                .setExcludeType(QttRta.ExcludeType.STRATEGYID)
                .addAllStrategyId(strategyIds)
                .setSuccess(true)
                .setCacheTime(3600)
                .build();
    }
}
