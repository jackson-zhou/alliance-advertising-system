package com.lwz.ads.controller.admin;

import com.alibaba.fastjson.JSONObject;
import com.lwz.ads.bean.DingTalkRobotMsg;
import com.lwz.ads.bean.Response;
import com.lwz.ads.constant.Const;
import com.lwz.ads.constant.PromoteStatusEnum;
import com.lwz.ads.mapper.entity.PromoteRecord;
import com.lwz.ads.service.DingTalkRobotService;
import com.lwz.ads.service.impl.PromoteRecordServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * 优酷媒体预算控制接口
 * 用于优酷侧远程控制广告主状态
 * @author jackson.zhou 2025/10/15
 */
@Slf4j
@RestController
public class YoukuMediaBudgetController {

    @Autowired
    private PromoteRecordServiceImpl promoteRecordService;
    
    @Autowired
    private DingTalkRobotService dingTalkRobotService;

    private static final String SIGN_TOKEN = "3OvMB8icTRBMzG9lWtXol6dBts5VL5Rb";

    /**
     * 修改广告主状态接口
     * URL: /admin/api/YoukuMediaBudget/changeStatus
     * 
     * @param action 操作类型: start-开始, stop-停止
     * @param advertiserId 预算方id（广告主id，对应优酷的子客ID）
     * @param specialType 特殊类型标识
     * @param sign 签名
     * @param request HTTP请求对象
     * @return 操作结果
     */
    @GetMapping("/admin/api/YoukuMediaBudget/changeStatus")
    public Response<?> changeStatus(
            @RequestParam String action,
            @RequestParam String advertiserId,
            @RequestParam(required = false) String specialType,
            @RequestParam String sign,
            HttpServletRequest request) {
        
        try {
            log.info("YoukuMediaBudget changeStatus request: action={}, advertiserId={}, specialType={}, sign={}", 
                    action, advertiserId, specialType, sign);

            // 1. 参数校验
            if (!StringUtils.hasLength(action) || !StringUtils.hasLength(advertiserId) || !StringUtils.hasLength(sign)) {
                log.warn("YoukuMediaBudget changeStatus invalid param: action={}, advertiserId={}, sign={}", 
                        action, advertiserId, sign);
                return Response.fail(400, "参数不完整");
            }

            if (!"start".equals(action) && !"stop".equals(action)) {
                log.warn("YoukuMediaBudget changeStatus invalid action: {}", action);
                return Response.fail(400, "action参数必须是start或stop");
            }

            // 2. 构建原始URL（不带sign参数）
            String originalUrl = buildOriginalUrl(request);
            log.info("YoukuMediaBudget changeStatus originalUrl: {}", originalUrl);

            // 3. 签名验证
            if (!verifySign(originalUrl,advertiserId, sign)) {
                log.warn("YoukuMediaBudget changeStatus sign verify failed: advertiserId={}, originalUrl={}, sign={}", 
                        advertiserId, originalUrl, sign);
                return Response.fail(403, "签名验证失败");
            }

            // 4. 针对特定advertiserId处理
            if ("31827010".equals(advertiserId)) {
                // 确定目标状态
                int promoteStatus;
                if ("start".equals(action)) {
                    promoteStatus = PromoteStatusEnum.RUNNING.getStatus(); // 1
                } else if ("stop".equals(action)) {
                    promoteStatus = PromoteStatusEnum.STOPPED.getStatus(); // 2
                } else {
                    log.warn("YoukuMediaBudget changeStatus invalid action for advertiserId 31827010: {}", action);
                    return Response.fail(400, "无效的操作");
                }

                // 固定的 ad_id
                Long adId = 2343L;
                
                // 查找投放记录
                PromoteRecord promoteRecord = promoteRecordService.lambdaQuery()
                        .eq(PromoteRecord::getAdId, adId)
                        .one();
                
                if (promoteRecord == null) {
                    log.warn("YoukuMediaBudget changeStatus promoteRecord not found: adId={}, advertiserId={}", 
                            adId, advertiserId);
                    return Response.fail(404, "未找到投放记录");
                }

                // 更新状态
                PromoteRecord update = new PromoteRecord();
                update.setId(promoteRecord.getId());
                update.setPromoteStatus(promoteStatus);
                
                boolean updated = promoteRecordService.updateById(update);
                
                if (updated) {
                    log.info("YoukuMediaBudget changeStatus success: adId={}, advertiserId={}, action={}, promoteStatus={}", 
                            adId, advertiserId, action, promoteStatus);
                    
                    Map<String, Object> resultData = new HashMap<>();
                    resultData.put("adId", adId);
                    resultData.put("advertiserId", advertiserId);
                    resultData.put("action", action);
                    resultData.put("promoteStatus", promoteStatus);

                    //告警
                    String actionText = "start".equals(action) ? "启动" : "关闭";
                    String alertContent = String.format("告警: 优酷广告刹车: %s (广告ID: %s)", 
                            actionText, adId, advertiserId);

                    // 构建带 @ 功能的消息
                    DingTalkRobotMsg msg = DingTalkRobotMsg.buildText().content(alertContent).build();
                    JSONObject at = new JSONObject();
                    at.put("atMobiles", new String[]{"18601031640","15811202908"}); // 手机号数组
                    // 或者使用 atUserIds
                    //at.put("atUserIds", new String[]{"gz832af","rui_nsvna3a5n"}); // 钉钉用户ID数组
                    // 或者 @ 所有人
                    // at.put("isAtAll", true);
                    msg.put("at", at);

                    dingTalkRobotService.notify(Const.DING_ROBOT_URL, msg);
                    
                    return Response.success(resultData);
                } else {
                    log.error("YoukuMediaBudget changeStatus update failed: adId={}, advertiserId={}", 
                            adId, advertiserId);
                    return Response.fail(500, "更新状态失败");
                }
            } else {
                // 其他advertiserId，不做处理
                log.info("YoukuMediaBudget changeStatus skip: advertiserId={} (not 31827010)", advertiserId);
                return Response.success("advertiserId不匹配，无需处理");
            }

        } catch (Exception e) {
            log.error("YoukuMediaBudget changeStatus error: advertiserId={}, action={}, error={}", 
                    advertiserId, action, e.getMessage(), e);
            return Response.fail(500, "系统错误: " + e.getMessage());
        }
    }

    /**
     * 验证签名
     * 签名算法: signature = MD5(HmacSHA256(mediaId + originalUrl, token)) 大写
     * 
     * @param originalUrl 原始URL（不含sign参数）
     * @param sign 客户端传来的签名
     * @return 验证结果
     */
    private boolean verifySign(String originalUrl, String advertiserId, String sign) {
        try {
            // 计算签名
            String calculatedSign = youkuMediaBudgetSign(advertiserId, SIGN_TOKEN, originalUrl);
            
            log.debug("YoukuMediaBudget verifySign: calculatedSign={}, clientSign={}", calculatedSign, sign);
            
            return sign.equals(calculatedSign);
        } catch (Exception e) {
            log.error("YoukuMediaBudget verifySign error", e);
            return false;
        }
    }

    /**
     * 构建原始URL（不含sign参数）
     * 
     * @param request HTTP请求对象
     * @return 原始URL字符串
     */
    private String buildOriginalUrl(HttpServletRequest request) {
        // 获取请求的scheme、host、port和path
        String scheme = request.getScheme();
        String serverName = request.getServerName();
        int serverPort = request.getServerPort();
        String contextPath = request.getContextPath();
        String servletPath = request.getServletPath();
        
        StringBuilder url = new StringBuilder();
        url.append(scheme).append("://").append(serverName);
        
        // 添加端口（如果不是默认端口）
        if ((scheme.equals("http") && serverPort != 80) || (scheme.equals("https") && serverPort != 443)) {
            url.append(":").append(serverPort);
        }
        
        url.append(contextPath).append(servletPath);
        
        // 添加查询参数（排除sign参数）
        String queryString = request.getQueryString();
        if (StringUtils.hasLength(queryString)) {
            // 过滤掉sign参数
            String[] params = queryString.split("&");
            StringBuilder filteredParams = new StringBuilder();
            
            for (String param : params) {
                if (!param.startsWith("sign=")) {
                    if (filteredParams.length() > 0) {
                        filteredParams.append("&");
                    }
                    filteredParams.append(param);
                }
            }
            
            if (filteredParams.length() > 0) {
                url.append("?").append(filteredParams);
            }
        }
        
        return url.toString();
    }

    // ==================== 签名相关方法 ====================

    /**
     * 优酷媒体预算签名
     * 签名步骤：
     * 1. 拼接字符串: mediaId + originalUrl
     * 2. 使用token作为密钥，采用HmacSHA256加密
     * 3. 对加密结果进行MD5计算（大写）
     * 
     * @param mediaId 媒体ID
     * @param token 签名密钥token
     * @param originalUrl 不带sign的原始URL
     * @return 签名结果（大写MD5）
     */
    private String youkuMediaBudgetSign(String mediaId, String token, String originalUrl) {
        StringBuilder keyBuilder = new StringBuilder();
        keyBuilder.append(mediaId).append(originalUrl);
        return md5Upper(encrypt(keyBuilder.toString(), token, "HmacSHA256"));
    }
    
    /**
     * HmacSHA256加密算法获取加密串
     * @param key 待加密内容
     * @param appSecret 密钥
     * @param cryptoType 加密类型（如：HmacSHA256）
     * @return 十六进制加密串
     */
    private String encrypt(String key, String appSecret, String cryptoType) {
        try {
            SecretKeySpec signingKey = getSecretKey(appSecret, cryptoType);
            Mac mac = Mac.getInstance(cryptoType);
            mac.init(signingKey);
            byte[] rawHmac = mac.doFinal(key.getBytes(StandardCharsets.UTF_8));
            return byte2hex(rawHmac);
        } catch (Exception e) {
            log.error("encrypt error: cryptoType={}", cryptoType, e);
            return null;
        }
    }
    
    /**
     * 获取密钥
     * @param appSecret 密钥字符串
     * @param cryptoType 加密类型
     * @return SecretKeySpec
     */
    private SecretKeySpec getSecretKey(String appSecret, String cryptoType) {
        try {
            byte[] keyBytes = appSecret.getBytes(StandardCharsets.UTF_8);
            return new SecretKeySpec(keyBytes, cryptoType);
        } catch (Exception e) {
            log.error("getSecretKey error", e);
            return null;
        }
    }
    
    /**
     * 字节数组转十六进制字符串
     * @param b 字节数组
     * @return 十六进制字符串（小写）
     */
    private String byte2hex(final byte[] b) {
        StringBuilder hs = new StringBuilder();
        for (int n = 0; n < b.length; n++) {
            String stmp = Integer.toHexString(b[n] & 0xFF);
            if (stmp.length() == 1) {
                hs.append("0").append(stmp);
            } else {
                hs.append(stmp);
            }
        }
        return hs.toString();
    }
    
    /**
     * MD5加密（大写）
     * @param data 待加密字符串
     * @return MD5结果（32位大写）
     */
    private String md5Upper(String data) {
        try {
            if (data == null) {
                return null;
            }
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("MD5");
            byte[] array = md.digest(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : array) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString().toUpperCase();
        } catch (Exception e) {
            log.error("md5Upper error", e);
            return null;
        }
    }
}
