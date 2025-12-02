package com.lwz.ads.service.rta.channel;

import com.lwz.ads.constant.RtaAd;
import com.lwz.ads.constant.RtaChannel;
import com.lwz.ads.gen.XiMaRtaApi;
import com.lwz.ads.service.rta.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 喜马拉雅 RTA 渠道处理器
 * 根据喜马拉雅RTA接口协议文档实现
 * 
 * 文档要求：
 * - 响应时效：150ms内返回结果，包括网络传输时间+内部处理时间
 * - 请求格式：protobuf3，POST方法
 * - 响应格式：protobuf3
 * 
 * @author jackson.zhou 2025/01/22
 */
@Slf4j
@Component
public class XimalayaChannelHandler implements RtaChannelHandler<XiMaRtaApi.Request, XiMaRtaApi.Response> {

    @Override
    public RtaChannel channel() {
        return RtaChannel.ximalaya;
    }

    @Override
    public XiMaRtaApi.Response checkParam(XiMaRtaApi.Request rtaReq) {
        // 检查必要参数
        if (!StringUtils.hasText(rtaReq.getReqId())) {
            log.warn("Ximalaya RTA req_id is empty");
            return buildErrorResponse(rtaReq.getReqId(), "req_id is empty");
        }
        
        if (CollectionUtils.isEmpty(rtaReq.getRtaIdsList())) {
            log.warn("Ximalaya RTA rta_ids is empty");
            return buildErrorResponse(rtaReq.getReqId(), "rta_ids is empty");
        }
        
        if (rtaReq.getDevice() == null) {
            log.warn("Ximalaya RTA device is null");
            return buildErrorResponse(rtaReq.getReqId(), "device is null");
        }
        
        // 检查设备标识，至少需要有一个有效的设备标识
        XiMaRtaApi.Device device = rtaReq.getDevice();
        if (!StringUtils.hasText(device.getImeiMd5()) 
            && !StringUtils.hasText(device.getOaid()) 
            && !StringUtils.hasText(device.getAndroidId())
            && !StringUtils.hasText(device.getIdfa())) {
            log.warn("Ximalaya RTA device identifiers are all empty");
            return buildErrorResponse(rtaReq.getReqId(), "device identifiers are empty");
        }
        
        return null;
    }

    @Override
    public RtaRealReq toRtaRealReq(XiMaRtaApi.Request rtaReq) {
        RtaRealReq rtaRealReq = new RtaRealReq();
        rtaRealReq.setChannel(channel());
        rtaRealReq.setReqId(rtaReq.getReqId());
        
        // 设置设备标识，优先使用 oaid，然后是 imei_md5
        XiMaRtaApi.Device device = rtaReq.getDevice();
        if (device != null) {
            if (StringUtils.hasLength(device.getOaid())) {
                rtaRealReq.setOaid(device.getOaid());
            }
            if (StringUtils.hasLength(device.getImeiMd5())) {
                rtaRealReq.setImeiMd5(device.getImeiMd5());
            }
        }
        
        // 设置广告列表，根据 rta_ids 映射到对应的 RtaAd
        List<RtaIdAd> ads = rtaReq.getRtaIdsList().stream()
                .map(rtaId -> {
                    String rtaIdStr = String.valueOf(rtaId);
                    // 根据业务需求映射 rta_id 到对应的 RtaAd
                    // 这里需要根据实际业务逻辑进行配置
                    if (rtaId == 0L) {
                        return new RtaIdAd(rtaIdStr, RtaAd.ximalaya);
                    } else if (rtaId == 1L) {
                        return new RtaIdAd(rtaIdStr, RtaAd.ks);
                    } else if (rtaId == 2L) {
                        return new RtaIdAd(rtaIdStr, RtaAd.ks_lite);
                    }
                    // 默认映射到 ximalaya
                    log.debug("toRtaRealReq {} mapping rtaId:{} to ximalaya", channel(), rtaId);
                    return new RtaIdAd(rtaIdStr, RtaAd.ximalaya);
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        
        rtaRealReq.setAdList(ads);
        return rtaRealReq;
    }

    @Override
    public XiMaRtaApi.Response toRtaResp(XiMaRtaApi.Request rtaReq, RtaSrcResult result) {
        if (result == null || CollectionUtils.isEmpty(result.getResultList())) {
            // 没有结果，全部不参与竞价
            return XiMaRtaApi.Response.newBuilder()
                    .setReqId(rtaReq.getReqId())
                    .setStatusCode(1) // 非0表示错误或不参与
                    .build();
        }
        
        // 获取成功的RTA ID列表
        List<Long> successRtaIds = result.getResultList().stream()
                .filter(RtaIdResult::isResult)
                .map(rtaIdResult -> {
                    try {
                        return Long.parseLong(rtaIdResult.getRtaId());
                    } catch (NumberFormatException e) {
                        log.warn("Failed to parse rtaId to long: {}", rtaIdResult.getRtaId());
                        return null;
                    }
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        
        if (CollectionUtils.isEmpty(successRtaIds)) {
            // 全部不参与竞价
            return XiMaRtaApi.Response.newBuilder()
                    .setReqId(rtaReq.getReqId())
                    .setStatusCode(1) // 非0表示不参与
                    .build();
        }
        
        // 返回允许参竞的 rta_id 列表
        return XiMaRtaApi.Response.newBuilder()
                .setReqId(rtaReq.getReqId())
                .setStatusCode(0) // 0表示成功
                .addAllRtaIds(successRtaIds)
                .build();
    }
    
    /**
     * 构建错误响应
     */
    private XiMaRtaApi.Response buildErrorResponse(String reqId, String errorMsg) {
        log.error("Ximalaya RTA error: {}", errorMsg);
        String finalReqId = StringUtils.hasLength(reqId) ? reqId : "";
        return XiMaRtaApi.Response.newBuilder()
                .setReqId(finalReqId)
                .setStatusCode(1) // 非0表示错误
                .build();
    }
}

