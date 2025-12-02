package com.lwz.ads.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.lwz.ads.bean.Response;
import com.lwz.ads.constant.ConvertType;
import com.lwz.ads.mapper.entity.*;
import com.lwz.ads.service.DingTalkRobotService;
import com.lwz.ads.service.UserCodeService;
import com.lwz.ads.service.impl.*;
import com.lwz.ads.util.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

import static com.lwz.ads.controller.ClickRecordController.SEARCH_CLICK_RECORD;

@Slf4j
@RestController
public class CallbackController {

    @Autowired
    private ConvertRecordServiceImpl convertRecordService;

    @Autowired
    private ClickRecordServiceImpl clickRecordService;

    @Autowired
    private PromoteRecordServiceImpl promoteRecordService;

    @Autowired
    private AdvertisementServiceImpl advertisementService;
    
    @Autowired
    private CompanyServiceImpl companyService;

    @Autowired
    private RedisUtils redisUtils;

    @Autowired
    private UserCodeService userCodeService;

    @Autowired
    private DingTalkRobotService dingTalkRobotService;

    @GetMapping({"/convert", "/admin/api/convert"})
    public Object callback(@CookieValue(value = "JSESSIONID",required = false) String JSessionId, HttpServletRequest httpServletRequest,
                           @RequestParam(defaultValue = "") String date, @RequestParam(value = "reportId", required = false) String clickId,
                           @RequestParam Map<String, Object> request
    ){
        try {
            Clock clock = new Clock();
            String ip = IPUtils.getRealIp(httpServletRequest);
            log.info("callback {} ip:{} ", request, ip);
            if (StringUtils.isEmpty(clickId)) {
                clickId = request.get("clickId").toString();
            }

            if (IPUtils.isLocalhost(ip) && StringUtils.isEmpty(date)) {
                String finalClickId = clickId;
                date = redisUtils.execute(redis -> {
                    Object record = redis.opsForHash().get(SEARCH_CLICK_RECORD, finalClickId);
                    return record != null ? record.toString() : null;
                });
                if (StringUtils.isEmpty(date)) {
                    date = LocalDate.now().format(DateUtils.yyyyMMdd);
                }
            }

            //检查
            LocalDateTime now = LocalDateTime.now();
            if (date.length() != 8 || clickId.length() != 32 || LocalDate.parse(date, DateUtils.yyyyMMdd).atStartOfDay().isAfter(now)) {
                log.warn("callback invalid param. date:{} clickId:{}", date, clickId);
                return Response.with(HttpStatus.BAD_REQUEST);
            }

            ClickRecord clickRecord = clickRecordService.getBaseMapper().selectByIdWithDate(clickId, date);
            if (clickRecord == null) {
                log.warn("callback fail. 点击记录不存在 date:{} clickId:{}", date, clickId);
                return Response.with(HttpStatus.BAD_REQUEST);
            }
            log.info("callback {} adId:{} channelId:{} ", request, clickRecord.getAdId(), clickRecord.getChannelId());

            Advertisement ad = advertisementService.getById(clickRecord.getAdId());
            PromoteRecord promoteRecord = promoteRecordService.lambdaQuery().eq(PromoteRecord::getAdId, clickRecord.getAdId()).one();
            clock.tag();
            
            Company company = companyService.getById(ad.getCompanyId());
            int testConvert = Convert.toInt(request.get("testConvert"), -1);

            String from = request.get("from") != null ? request.get("from").toString() : "";
            if (testConvert >= 0) {
                String userCode = userCodeService.getUserCode(JSessionId);

                // 允许的来源域名，可通过环境变量配置
                String allowedFromDomain = System.getProperty("callback.allowed.from", "");
                if (!allowedFromDomain.equals(from) && StringUtils.isEmpty(userCode)) {
                   // return Response.fail(401, "登录态失效");
                }
                if (StringUtils.isEmpty(company.getConvertKey())) {
                    request.put("eventType", testConvert);
                } else {
                    // 如果没填, 应该怎么模拟?
                    switch (ConvertType.values()[testConvert]) {
                        case activate: request.put(company.getConvertKey(), company.getActivateValue()); break;
                        case register: request.put(company.getConvertKey(), company.getRegisterValue()); break;
                        case day1: request.put(company.getConvertKey(), company.getDay1Value()); break;
                        case pay: request.put(company.getConvertKey(), company.getPayValue()); break;
                        case wake: request.put(company.getConvertKey(), company.getWakeValue()); break;
                        case day7: request.put(company.getConvertKey(), company.getDay7Value()); break;
                        case order: request.put(company.getConvertKey(), company.getOrderValue()); break;
                        case submit: request.put(company.getConvertKey(), company.getSubmitValue()); break;
                        case diy: request.put(company.getConvertKey(), company.getDiyValue()); break;
                        case recall: request.put(company.getConvertKey(), company.getRecallValue()); break;
                    }
                    if (StringUtils.isEmpty(request.get(company.getConvertKey()))) {
                        return Response.fail(400, "广告主对应转化类型为空, 无法模拟");
                    }
                }
            }

            //保存转化记录, 核减
            clock.tag();
            ConvertRecord convertRecord = convertRecordService.saveConvert(clickRecord, promoteRecord, ad, date, request);
            if (convertRecord != null) {
                //异步回调渠道
                convertRecordService.asyncNotifyConvert(convertRecord);
            }

            log.info("callback success. date:{} clickId:{} adId:{} channelId:{} {}", date, clickId,
                    clickRecord.getAdId(), clickRecord.getChannelId(), clock.tag());

            if (testConvert >= 0) {
                return Response.success();
            }

            if (StringUtils.hasLength(company.getJsonData())) {
                JSONObject companyJson = JSON.parseObject(company.getJsonData());
                if (companyJson != null && companyJson.containsKey("callback_resp")) {
                    return companyJson.getJSONObject("callback_resp");
                }
            }
            
            return Response.success();
        } catch (DuplicateKeyException e) {
            log.info("callback duplicate. date:{} clickId:{}", date, clickId);
            return Response.success();
        } catch (BadSqlGrammarException e) {
            log.info("callback click_record is deleted. date:{} clickId:{} err:{}", date, clickId, e.getMessage());
            return Response.success();
        } catch (Exception e) {
            log.error("callback fail. date:{} clickId:{} err:{}", date, clickId, e.getMessage(), e);
            return Response.with(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @GetMapping("/callback/quark")
    public Response<?> callbackQuark(Long adId, String transformType, @RequestParam Map<String, Object> request) {
        log.info("callbackQuark adId:{} transformType:{} request:{}", adId, transformType, request);
        if (request.containsKey("a_value")) {
            Object callback = request.get("callback");
            String suffix = String.format("&a_value=%s&s=%s&ext_info=%s", request.remove("a_value"), request.remove("s"), request.remove("ext_info"));
            request.put("callback", callback + suffix);
        }
        convertRecordService.callbackQuark(adId, transformType, request);
        return Response.success();
    }

    @GetMapping("/callback/baidu")
    public Response<?> callbackBaidu(Long adId, String transformType, @RequestParam Map<String, Object> request) {
        log.info("callbackBaidu adId:{} transformType:{} request:{}", adId, transformType, request);
        Object callback = request.get("callback");
        String suffix = String.format("&a_value=%s&s=%s&ext_info=%s", request.remove("a_value"), request.remove("s"), request.remove("ext_info"));
        request.put("callback", callback + suffix);
        convertRecordService.callbackQuark(adId, transformType, request);
        return Response.success();
    }

    @GetMapping("/callback/oppo")
    public Response<?> callbackOppo(Long adId, String transformType, @RequestParam Map<String, Object> request) {
        log.info("callbackOppo adId:{} transformType:{} request:{}", adId, transformType, request);
        convertRecordService.callbackQuark(adId, transformType, request);
        return Response.success();
    }

    @GetMapping("/callback/kuai")
    public Response<?> callbackKuai(Long adId, String transformType, @RequestParam Map<String, Object> request) {
        log.info("callbackKuai adId:{} transformType:{} request:{}", adId, transformType, request);
        convertRecordService.callbackQuark(adId, transformType, request);
        return Response.success();
    }

    @GetMapping("/callback/xiaomi")
    public Response<?> callbackXiaomi(@RequestParam Map<String, Object> request) {
        log.info("callbackXiaomi request:{}", request);
        return Response.success();
    }

    /**
     * 广告转化回调
     *
     * @param date
     * @param clickId
     * @return
     */
    @GetMapping("/convert/{date}/{clickId}")
    public Object convert(HttpServletRequest httpServletRequest,
                          @PathVariable String date, @PathVariable String clickId,
                          @RequestParam Map<String, Object> request
    ){
        return callback(null, httpServletRequest, date, clickId, request);
    }

}
