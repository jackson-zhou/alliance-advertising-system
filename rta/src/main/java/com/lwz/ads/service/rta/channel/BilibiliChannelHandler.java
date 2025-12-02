package com.lwz.ads.service.rta.channel;

import com.lwz.ads.constant.RtaAd;
import com.lwz.ads.constant.RtaChannel;
import com.lwz.ads.gen.BilibiliRta;
import com.lwz.ads.service.rta.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Bilibili RTA 渠道处理器
 * 使用生成的protobuf类
 * @author jackson.zhou 2025/8/28
 */
@Slf4j
@Component
public class BilibiliChannelHandler implements RtaChannelHandler<BilibiliRta.BilibiliRtaRequest, BilibiliRta.BilibiliRtaResponse> {

    @Override
    public RtaChannel channel() {
        return RtaChannel.bilibili;
    }

    @Override
    public BilibiliRta.BilibiliRtaResponse checkParam(BilibiliRta.BilibiliRtaRequest rtaReq) {
        // 检查必要参数
        if (StringUtils.isEmpty(rtaReq.getRequestId())) {
            log.warn("Bilibili RTA request_id is empty");
            return buildErrorResponse(rtaReq.getRequestId(), "request_id is empty");
        }
        
        if (CollectionUtils.isEmpty(rtaReq.getAccountIdsList())) {
            log.warn("Bilibili RTA account_ids is empty");
            return buildErrorResponse(rtaReq.getRequestId(), "account_ids is empty");
        }
        
        if (rtaReq.getDevice() == null) {
            log.warn("Bilibili RTA device is null");
            return buildErrorResponse(rtaReq.getRequestId(), "device is null");
        }
        
        // 检查设备标识，至少需要有一个有效的设备标识
        if (StringUtils.isEmpty(rtaReq.getDevice().getOaidMd5()) 
            && StringUtils.isEmpty(rtaReq.getDevice().getImeiMd5()) 
            && StringUtils.isEmpty(rtaReq.getDevice().getIdfaMd5())) {
            log.warn("Bilibili RTA device identifiers are all empty");
            return buildErrorResponse(rtaReq.getRequestId(), "device identifiers are empty");
        }
        
        if (CollectionUtils.isEmpty(rtaReq.getAccountInfosList())) {
            log.warn("Bilibili RTA account_infos is empty");
            return buildErrorResponse(rtaReq.getRequestId(), "account_infos is empty");
        }
        
        return null;
    }

    @Override
    public RtaRealReq toRtaRealReq(BilibiliRta.BilibiliRtaRequest rtaReq) {
        RtaRealReq rtaRealReq = new RtaRealReq();
        rtaRealReq.setChannel(channel());
        rtaRealReq.setReqId(rtaReq.getRequestId());
        
        // 设置设备标识
        if (StringUtils.hasLength(rtaReq.getDevice().getOaidMd5())) {
            rtaRealReq.setOaidMd5(rtaReq.getDevice().getOaidMd5());
        }
        if (StringUtils.hasLength(rtaReq.getDevice().getImeiMd5())) {
            rtaRealReq.setImeiMd5(rtaReq.getDevice().getImeiMd5());
        }
        
        // 设置广告列表，根据Bilibili的特点配置
        List<RtaIdAd> adList = new ArrayList<>();
        adList.add(new RtaIdAd("bilibili_ks_001", RtaAd.ks));
        adList.add(new RtaIdAd("bilibili_ks_lite_001", RtaAd.ks_lite));
        adList.add(new RtaIdAd("bilibili_aiqiyi_001", RtaAd.aiqiyi));
        adList.add(new RtaIdAd("bilibili_youku_001", RtaAd.youku_rta));
        

        List<RtaIdAd> ads = rtaReq.getAccountIdsList().stream().map(accountId -> {
            String accountIdStr = String.valueOf(accountId);
             if (1234L==accountId) {
                return new RtaIdAd(accountIdStr, RtaAd.eleme);
            }
            log.warn("toRtaRealReq {} skip accountId:{}", channel(), accountId);
            return null;
        }).filter(ad -> ad != null).collect(Collectors.toList());
        rtaRealReq.setAdList(ads);
        
        return rtaRealReq;
    }

    @Override
    public BilibiliRta.BilibiliRtaResponse toRtaResp(BilibiliRta.BilibiliRtaRequest rtaReq, RtaSrcResult result) {
        if (result == null || CollectionUtils.isEmpty(result.getResultList())) {
            // 没有结果，全部不参与竞价
            return BilibiliRta.BilibiliRtaResponse.newBuilder()
                    .setRequestId(rtaReq.getRequestId())
                    .setStatusCode(BilibiliRta.StatusCode.ALL_NO)
                    .build();
        }
        
        // 获取成功的RTA ID列表
        List<String> successRtaIds = result.getResultList().stream()
                .filter(RtaIdResult::isResult)
                .map(RtaIdResult::getRtaId)
                .collect(Collectors.toList());
        
        if (CollectionUtils.isEmpty(successRtaIds)) {
            // 全部不参与竞价
            return BilibiliRta.BilibiliRtaResponse.newBuilder()
                    .setRequestId(rtaReq.getRequestId())
                    .setStatusCode(BilibiliRta.StatusCode.ALL_NO)
                    .build();
        }
        
        // 检查是否所有账号都参与竞价
        List<Long> allAccountIds = rtaReq.getAccountIdsList();
        List<Long> successAccountIds = new ArrayList<>();
        
        // 根据成功的RTA ID，确定哪些账号参与竞价
        for (Long accountId : allAccountIds) {
            // 这里可以根据业务逻辑判断账号是否参与竞价
            // 暂时简单处理：如果有成功的RTA ID，则账号参与竞价
            if (!CollectionUtils.isEmpty(successRtaIds)) {
                successAccountIds.add(accountId);
            }
        }
        
        if (successAccountIds.size() == allAccountIds.size()) {
            // 全部参与竞价
            return BilibiliRta.BilibiliRtaResponse.newBuilder()
                    .setRequestId(rtaReq.getRequestId())
                    .setStatusCode(BilibiliRta.StatusCode.ALL_YES)
                    .addAllBidUserInfo(buildBidUserInfo(successAccountIds, successRtaIds))
                    .build();
        } else {
            // 部分参与竞价
            List<Long> noBidAccountIds = allAccountIds.stream()
                    .filter(id -> !successAccountIds.contains(id))
                    .collect(Collectors.toList());
            
            return BilibiliRta.BilibiliRtaResponse.newBuilder()
                    .setRequestId(rtaReq.getRequestId())
                    .setStatusCode(BilibiliRta.StatusCode.NOT_ALL)
                    .addAllUserInfos(buildNoBidUserInfo(noBidAccountIds))
                    .addAllBidUserInfo(buildBidUserInfo(successAccountIds, successRtaIds))
                    .build();
        }
    }
    
    /**
     * 构建不参与竞价的用户信息
     */
    private List<BilibiliRta.UserInfo> buildNoBidUserInfo(List<Long> accountIds) {
        return accountIds.stream()
                .map(accountId -> BilibiliRta.UserInfo.newBuilder()
                        .setAccountId(accountId)
                        .build())
                .collect(Collectors.toList());
    }
    
    /**
     * 构建参与竞价的用户信息
     */
    private List<BilibiliRta.UserInfo> buildBidUserInfo(List<Long> accountIds, List<String> successRtaIds) {
        return accountIds.stream()
                .map(accountId -> BilibiliRta.UserInfo.newBuilder()
                        .setAccountId(accountId)
                        // 可以根据业务逻辑设置出价系数、出价等信息
                        .setRtaBidRatio(1.0) // 默认使用投放端出价
                        .build())
                .collect(Collectors.toList());
    }
    
    /**
     * 构建错误响应
     */
    private BilibiliRta.BilibiliRtaResponse buildErrorResponse(String requestId, String errorMsg) {
        log.error("Bilibili RTA error: {}", errorMsg);
        return BilibiliRta.BilibiliRtaResponse.newBuilder()
                .setRequestId(requestId)
                .setStatusCode(BilibiliRta.StatusCode.ALL_NO)
                .build();
    }
}
