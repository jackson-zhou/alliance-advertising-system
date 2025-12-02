package com.lwz.ads.controller;

import com.alibaba.fastjson.JSON;
import com.lwz.ads.bean.Response;
import com.lwz.ads.constant.Const;
import com.lwz.ads.constant.PromoteStatusEnum;
import com.lwz.ads.constant.TraceTypeEnum;
import com.lwz.ads.mapper.entity.Advertisement;
import com.lwz.ads.mapper.entity.ClickRecord;
import com.lwz.ads.mapper.entity.PromoteRecord;
import com.lwz.ads.service.SysConfigLoader;
import com.lwz.ads.service.impl.AdvertisementServiceImpl;
import com.lwz.ads.service.impl.ClickRecordServiceImpl;
import com.lwz.ads.service.impl.PromoteRecordServiceImpl;
import com.lwz.ads.util.Clock;
import com.lwz.ads.util.DateUtils;
import com.lwz.ads.util.IPUtils;
import com.lwz.ads.util.RedisUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.time.LocalDateTime;
import java.util.Map;

@Slf4j
@Controller
public class ClickController {

    @Autowired
    private ClickRecordServiceImpl clickRecordService;

    @Autowired
    private PromoteRecordServiceImpl promoteRecordService;

    @Autowired
    private AdvertisementServiceImpl advertisementService;

    @Autowired
    private RedisUtils redisUtils;

    @Autowired
    private SysConfigLoader sysConfigLoader;

    @GetMapping("/report")
    public ResponseEntity<String> click(HttpServletRequest httpServletRequest,
                                        @RequestParam Long adId, @RequestParam(value = "mediaId", defaultValue = "0") Long channelId,
                                        @RequestParam(defaultValue = "async") String type, @RequestParam Map<String, Object> request){

        Clock clock = new Clock();
        LocalDateTime clickTime = LocalDateTime.now();
        try {
            log.info("click adId:{} channelId:{} request:{} ip:{} connection:{}", adId, channelId, request,
                    IPUtils.getRealIp(httpServletRequest),
                    httpServletRequest.getHeader("connection"));

            //参数检查
            TraceTypeEnum traceType = TraceTypeEnum.valueOfType(type);
            if (adId <= 0 || traceType == null) {
                log.warn("click invalid param. adId:{} channel:{}", adId, channelId);
                return ResponseEntity.badRequest().build();
            }

            Advertisement ad = advertisementService.getById(adId);
            PromoteRecord promoteRecord = promoteRecordService.getBaseMapper().getByAdId(adId);

            //数据检查
            ResponseEntity result = check(clickTime, ad, promoteRecord, adId, channelId, traceType);
            if (result != null) {
                return result;
            }
            clock.tag();
            
            // 过滤通配符参数
            filterInvalidParam(request, "click", adId, channelId);
            
            //保存点击记录
            ClickRecord clickRecord = clickRecordService.saveClick(clickTime, request, type, promoteRecord, ad);
            clock.tag();

            switch (traceType) {
                case ASYNC:
                    Object click = clickRecordService.asyncHandleClick(clickRecord, ad, promoteRecord);
                    log.info("click asyncHandleClick ok. adId:{} channelId:{} click:{} {}", adId, channelId, click, clock.tag());
                    clickRecordService.clickStat(adId, channelId, clickTime, true, clock.cost());
                    return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(click != null ? JSON.toJSONString(click) : JSON.toJSONString(Response.success()));
                case REDIRECT:
                    //302
                    URI uri = clickRecordService.redirectHandleClick(clickRecord, ad, promoteRecord);
                    if (uri != null) {
                        log.info("click redirectHandleClick ok. adId:{} channelId:{} uri:{}", adId, channelId, uri);
                        return ResponseEntity.status(HttpStatus.FOUND).location(uri).build();
                    } else {
                        log.warn("click redirectHandleClick fail. uri is null adId:{} channelId:{}", adId, channelId);
                        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
                    }
                default:
                    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
            }

        } catch (Exception e) {
            log.error("click fail. request:{} err:{}", request, e.getMessage(), e);
            clickRecordService.clickStat(adId, channelId, clickTime, false, clock.cost());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    
    private static void filterInvalidParam(Map<String, Object> request, String label, Long adId, Long channelId) {
        for (Map.Entry<String, Object> entry : request.entrySet()) {
            Object value = entry.getValue();
            if (!StringUtils.isEmpty(value)) {
                String str = value.toString();
                if (str.startsWith("__") && str.endsWith("__")
                        || str.startsWith("_") && str.endsWith("_")
                        || str.startsWith("{") && str.endsWith("}")
                        || str.startsWith("$") && str.endsWith("$")
                        || str.equalsIgnoreCase("null")) {
                    // log.info("{} adId:{} channelId:{} filter key:{} value:{}", label, adId, channelId, entry.getKey(), entry.getValue());
                    entry.setValue("");
                }
            }
        }
    }
    
    private ResponseEntity check(LocalDateTime clickTime, Advertisement ad, PromoteRecord promoteRecord,
                                 Long adId, Long channelId, TraceTypeEnum traceType) {

        if (promoteRecord == null || ad == null) {
            log.warn("click fail. 广告投放记录不存在. adId:{} channel:{}", adId, channelId);
            return ResponseEntity.badRequest().build();
        }

        TraceTypeEnum adTraceType = TraceTypeEnum.valueOfType(ad.getTraceType());
        if (adTraceType == TraceTypeEnum.REDIRECT && traceType == TraceTypeEnum.ASYNC) {
            log.info("click fail. 暂不支持302转异步. adId:{} channel:{}", adId, channelId);
            return ResponseEntity.badRequest().body("暂不支持302转异步");
        }

        if (!ad.getTraceStatus() || promoteRecord.getPromoteStatus().intValue() != PromoteStatusEnum.RUNNING.getStatus()) {
            log.info("click fail. adId:{} channelId:{} 已停止推广", adId, channelId);
            return ResponseEntity.badRequest().body("已停止推广");
        }

        String date = clickTime.format(DateUtils.yyyyMMdd);
        Integer adClickLimit = ad.getClickDayLimit();
        if (adClickLimit != null && adClickLimit > 0) {
            Integer dayClick = redisUtils.get(String.format(Const.AD_CLICK_DAY_LIMIT_KEY, date, ad.getId()), Integer.class);
            if (dayClick != null && dayClick >= adClickLimit) {
                log.info("click fail. adId:{} channelId:{} 点击已超过每日上限 dayClick:{} adLimit:{}", adId, channelId, dayClick, adClickLimit);
                return ResponseEntity.badRequest().body("点击已超过每日上限");
            }
        }

        Integer adConvertLimit = ad.getConvertDayLimit();
        if (adConvertLimit != null && adConvertLimit > 0) {
            Integer dayConvert = redisUtils.get(String.format(Const.AD_CONVERT_DAY_LIMIT_KEY, date, ad.getId()), Integer.class);
            if (dayConvert != null && dayConvert >= adConvertLimit) {
                log.info("click fail. adId:{} channelId:{} 转化已超过每日上限 dayConvert:{} adLimit:{}", adId, channelId, dayConvert, adConvertLimit);
                return ResponseEntity.badRequest().body("转化已超过每日上限");
            }
        }

        if (!sysConfigLoader.getBoolean("click_limit_open", true)) {
            return null;
        }

        Integer clickDayLimit = promoteRecord.getClickDayLimit();
        if (clickDayLimit != null && clickDayLimit > 0) {
            Integer dayClick = redisUtils.get(String.format(Const.CLICK_DAY_LIMIT_KEY, date, promoteRecord.getId()), Integer.class);
            if (dayClick != null && dayClick >= clickDayLimit) {
                log.info("click fail. adId:{} channelId:{} 点击已超过每日上限 dayClick:{} limit:{}", adId, channelId, dayClick, clickDayLimit);
                clickRecordService.addLimitCount(ad.getId(), channelId, clickTime);
                return ResponseEntity.badRequest().body("点击已超过每日上限");
            }
        }

        Integer clickMinuteLimit = promoteRecord.getClickMinuteLimit();
        if (clickMinuteLimit != null && clickMinuteLimit > 0) {
            String minute = clickTime.format(DateUtils.yyyyMMdd_HHmm);
            Integer minuteClick = redisUtils.get(String.format(Const.CLICK_MINUTE_LIMIT_KEY, minute, promoteRecord.getId()), Integer.class);
            if (minuteClick != null && minuteClick >= clickMinuteLimit) {
                log.info("click fail. adId:{} channelId:{} 点击已超过每分钟上限 minuteClick:{} limit:{}", adId, channelId, minuteClick, clickDayLimit);
                clickRecordService.addLimitCount(ad.getId(), channelId, clickTime);
                return ResponseEntity.badRequest().body("点击已超过每分钟上限");
            }
        }
        Integer clickHourLimit = promoteRecord.getClickHourLimit();
        if (clickHourLimit != null && clickHourLimit > 0) {
            String hour = clickTime.format(DateUtils.yyyyMMdd_HH);
            Integer hourClick = redisUtils.get(String.format(Const.CLICK_HOUR_LIMIT_KEY, hour, promoteRecord.getId()), Integer.class);
            if (hourClick != null && hourClick >= clickHourLimit) {
                log.info("click fail. adId:{} channelId:{} 点击已超过每小时上限 hourClick:{} limit:{}", adId, channelId, hourClick, clickDayLimit);
                clickRecordService.addLimitCount(ad.getId(), channelId, clickTime);
                return ResponseEntity.badRequest().body("点击已超过每小时上限");
            }
        }

        Integer convertDayLimit = promoteRecord.getConvertDayLimit();
        if (convertDayLimit != null && convertDayLimit > 0) {
            Integer dayConvert = redisUtils.get(String.format(Const.CONVERT_DAY_LIMIT_KEY, date, promoteRecord.getId()), Integer.class);
            if (dayConvert != null && dayConvert >= convertDayLimit) {
                log.info("click fail. adId:{} channelId:{} 转化已超过每日上限 dayConvert:{} limit:{}", adId, channelId, dayConvert, convertDayLimit);
                clickRecordService.addLimitCount(ad.getId(), channelId, clickTime);
                return ResponseEntity.badRequest().body("转化已超过每日上限");
            }
        }

        return null;
    }
    
    @GetMapping("/expose")
    @ResponseBody
    public Response<?> expose(HttpServletRequest httpServletRequest,
                              @RequestParam Long adId, @RequestParam(value = "mediaId", defaultValue = "0") Long channelId,
                              @RequestParam Map<String, Object> request){
        Clock clock = new Clock();
        try {
            log.info("expose adId:{} channelId:{} request:{} ip:{}", adId, channelId, request, IPUtils.getRealIp(httpServletRequest));
            
            Advertisement ad = advertisementService.getById(adId);
            PromoteRecord promoteRecord = promoteRecordService.lambdaQuery().eq(PromoteRecord::getAdId, adId).one();
            
            //数据检查
            if (promoteRecord == null || ad == null) {
                log.warn("expose fail. 广告投放记录不存在. adId:{} channel:{}", adId, channelId);
                return Response.fail(400, "not found");
            }
            if (!ad.getTraceStatus() || promoteRecord.getPromoteStatus() != PromoteStatusEnum.RUNNING.getStatus()) {
                log.info("expose fail. adId:{} channelId:{} 已停止推广", adId, channelId);
                return Response.fail(400, "stop");
            }
            clock.tag();
            
            // 过滤通配符参数
            filterInvalidParam(request, "expose", adId, channelId);
            
            clickRecordService.asyncExecuteExpose(request, ad, promoteRecord);
            return Response.success();
            
        } catch (Exception e) {
            log.error("expose fail. request:{} err:{} {}", request, e.getMessage(), clock.tag(), e);
            return Response.fail(500, "expose fail");
        }
    }

}
