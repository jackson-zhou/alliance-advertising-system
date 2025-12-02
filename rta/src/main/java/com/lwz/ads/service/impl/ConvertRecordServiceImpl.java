package com.lwz.ads.service.impl;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lwz.ads.constant.*;
import com.lwz.ads.mapper.ClickRecordMapper;
import com.lwz.ads.mapper.ConvertRecordMapper;
import com.lwz.ads.mapper.ConvertStatMinuteMapper;
import com.lwz.ads.mapper.entity.*;
import com.lwz.ads.service.IConvertRecordService;
import com.lwz.ads.util.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.DigestUtils;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponents;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.web.util.UriUtils;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.LongAdder;
import java.util.stream.Collectors;

/**
 * <p>
 * 转化记录 服务实现类
 * </p>
 *
 * @author lwz
 * @since 2020-01-30
 */
@Slf4j
@Service
public class ConvertRecordServiceImpl extends ServiceImpl<ConvertRecordMapper, ConvertRecord> implements IConvertRecordService {

    private final Random random = new Random();

    // 内存统计数据结构
    private static final ConcurrentMap<Long, Map<String, ConvertStatData>> CONVERT_STAT_MAP = new ConcurrentHashMap<>();

    // 定时线程池
    private static final ScheduledExecutorService CONVERT_STAT_EXECUTOR = Executors.newSingleThreadScheduledExecutor();

    // 运行状态控制
    private static final AtomicBoolean CONVERT_STAT_RUN = new AtomicBoolean(false);
    private static final AtomicBoolean CONVERT_STAT_STOP = new AtomicBoolean(false);

    // 内存统计数据类
    private static class ConvertStatData {
        LongAdder convertCount = new LongAdder();
    }

    @Autowired
    private ClickRecordMapper clickRecordMapper;

    @Autowired
    private ChannelServiceImpl channelService;
    
    @Autowired
    private CompanyServiceImpl companyService;
    
    @Autowired
    private AdvertisementServiceImpl advertisementService;
    
    @Autowired
    private PromoteRecordServiceImpl promoteRecordService;

    @Autowired
    private RestTemplate restTemplate;

    @Autowired
    private RedisUtils redisUtils;

    @Autowired
    private ConvertStatMinuteMapper convertStatMinuteMapper;

    @Override
    public ConvertRecord saveConvert(ClickRecord clickRecord, PromoteRecord promoteRecord, Advertisement ad, String date, Map<String, Object> request) {
        Clock clock = new Clock();
        
        LocalDateTime now = LocalDateTime.now();
        String today = now.format(DateUtils.yyyyMMdd);
        
        ConvertRecord record = getById(clickRecord.getId());
        int convertType = record == null ? 0 : record.getConvertType();
        
        Company company = companyService.getById(ad.getCompanyId());
        
        JSONObject companyJson = JSON.parseObject(company.getJsonData());
        if (companyJson != null && companyJson.containsKey("filterConvert")) {
            String filterConvert = companyJson.getString("filterConvert");
            String[] condition = filterConvert.split("=");
            Object value = request.get(condition[0]);
            if (!Objects.equals(String.valueOf(value),condition[1])) {
                log.info("saveConvert ignore adId:{} channelId:{} clickId:{} filterConvert:{}", ad.getId(), clickRecord.getChannelId(), clickRecord.getId(), filterConvert);
                return null;
            }
        }
        
        int type = -1;
        String convertKey = StringUtils.isEmpty(company.getConvertKey()) ? "eventType" : company.getConvertKey();
        Object eventType = request.get(convertKey);
        if (eventType != null) {
            // 1 2 3 4
            if (StringUtils.isEmpty(company.getConvertKey())) {
                type = Convert.toInt(eventType, -1);
            } else {
                if (eventType.toString().equals(company.getActivateValue())) {
                    type = 1;
                } else if (eventType.toString().equals(company.getRegisterValue())) {
                    type = 2;
                } else if (eventType.toString().equals(company.getDay1Value())) {
                    type = 3;
                } else if (eventType.toString().equals(company.getPayValue())) {
                    type = 4;
                } else if (eventType.toString().equals(company.getWakeValue())) {
                    type = 0;
                } else if (eventType.toString().equals(company.getDay7Value())) {
                    type = 5;
                } else if (eventType.toString().equals(company.getOrderValue())) {
                    type = 6;
                } else if (eventType.toString().equals(company.getSubmitValue())) {
                    type = 7;
                } else if (eventType.toString().equals(company.getDiyValue())) {
                    type = 8;
                }
            }
        }
        log.info("saveConvert adId:{} channelId:{} clickId:{} convertType:{}", promoteRecord.getAdId(), promoteRecord.getChannelId(), clickRecord.getId(), type);

        if (type >= 0 && type < ConvertType.values().length) {
            ConvertType value = ConvertType.values()[type];
            if ((convertType & value.bit) == 0) {
                convertType |= value.bit;
                
                if (!request.containsKey("testConvert")) {
                    redisUtils.execute(redis->{
                        String key = String.format(Const.CONVERT_TYPE_DAY_AMOUNT, value.bit, today);
                        redis.opsForHash().increment(key, promoteRecord.getAdId() + "_" + promoteRecord.getChannelId(), 1);
                        redis.expire(key, 2, TimeUnit.DAYS);
                    });
                    if (record != null && record.getConvertStatus() != ConvertStatusEnum.DEDUCTED.getStatus()) {
                        redisUtils.execute(redis->{
                            String key = String.format(Const.CONVERT_TYPE_ACTUAL_DAY_AMOUNT, value.bit, today);
                            redis.opsForHash().increment(key, promoteRecord.getAdId() + "_" + promoteRecord.getChannelId(), 1);
                            redis.expire(key, 2, TimeUnit.DAYS);
                        });
                    }
                }
            }
        }
        
        if (record != null) {
            if (type >= 0 && (record.getConvertType() != convertType || request.containsKey("testConvert"))) {
                JSONObject json = Optional.ofNullable(JSON.parseObject(record.getJsonData())).orElseGet(()->new JSONObject());
                json.put("convertKey", convertKey);
                json.put("convertValue", eventType);
                json.put("convertType", type);

                request.remove("date");
                request.remove("reportId");
                if (!request.isEmpty()) {
                    Object req = json.get("request");
                    if (req != null) {
                        if (req instanceof Map) {
                            json.put("request", Arrays.asList(req, request));
                        } else if (req instanceof List) {
                            ((List) req).add(request);
                        }
                    } else {
                        json.put("request", request);
                    }
                }

                if (!request.containsKey("testConvert")) {
                    ConvertRecord update = new ConvertRecord()
                            .setClickId(clickRecord.getId())
                            .setConvertType(convertType)
                            .setJsonData(json.toJSONString());
                    updateById(update);
                }
                if (record.getConvertStatus() != ConvertStatusEnum.DEDUCTED.getStatus() || request.containsKey("testConvert")) {
                    // 通知下家
                    record.setConvertType(convertType);
                    record.setJsonData(json.toJSONString());
                    callbackConvert(record);
                }
            }
            return null;
        }
        
        Channel channel = channelService.getById(promoteRecord.getChannelId());
        JSONObject channelJson = JSON.parseObject(channel.getJsonData());
        
        JSONObject paramJson = JSON.parseObject(clickRecord.getParamJson());
        JSONObject jsonData = new JSONObject();
        jsonData.put(Const.IP, clickRecord.getIp());
        jsonData.put(Const.MAC, clickRecord.getMac());
        request.remove("date");
        request.remove("reportId");
        // request.remove(convertKey);
        if (!request.isEmpty()) {
            jsonData.put("request", request);
        }
        if (type >= 0) {
            jsonData.put("convertKey", convertKey);
            jsonData.put("convertValue", eventType);
            jsonData.put("convertType", type);
        }
        
        // 有callbackUrl的时候, 把点击参数塞到callback里, 供callback时塞参数
        String callbackUrl = channelJson != null && channelJson.containsKey("callbackUrl")
                ? clickRecord.getParamJson() : paramJson.getString(Const.CALLBACK);
        ConvertRecord convertRecord = new ConvertRecord()
                .setClickId(clickRecord.getId())
                .setClickTime(clickRecord.getCreateTime())
                .setCreateTime(now)
                .setAdId(promoteRecord.getAdId())
                .setAdCreator(promoteRecord.getAdCreator())
                .setChannelId(promoteRecord.getChannelId())
                .setChannelCreator(promoteRecord.getChannelCreator())
                .setCallback(callbackUrl)
                .setConvertType(convertType)
                .setJsonData(jsonData.toJSONString());
        
        if (request.containsKey("testConvert")) {
            convertRecord.setConvertStatus(ConvertStatusEnum.CONVERTED.getStatus());
            callbackConvert(convertRecord);
            return null;
        }
        
        redisUtils.execute(redis -> {
            String key = String.format(Const.CONVERT_DAY_AMOUNT, today);
            redis.opsForHash().increment(key, promoteRecord.getAdId() + "_" + promoteRecord.getChannelId(), 1);
            redis.expire(key, 7, TimeUnit.DAYS);
        });

        //核减
        boolean deduct = isDeduct(promoteRecord, ad, today, type);
        clock.tag();
        if (deduct) {
            convertRecord.setConvertStatus(ConvertStatusEnum.DEDUCTED.getStatus());
            save(convertRecord);
            ClickRecord to = new ClickRecord();
            to.setId(clickRecord.getId());
            to.setEditor("system");
            to.setEditTime(now);
            to.setClickStatus(ClickStatusEnum.DEDUCTED.getStatus());
            clickRecordMapper.updateByIdWithDate(to, date);
            log.info("saveConvert deduct adId:{} channelId:{} clickId:{} date:{} {}", promoteRecord.getAdId(),
                    promoteRecord.getChannelId(), clickRecord.getId(), date, clock.tag());
            return null;
        }

        //转化
        convertRecord.setConvertStatus(ConvertStatusEnum.CONVERTED.getStatus());
        save(convertRecord);
        clock.tag();
        
        LocalDateTime minute = clickRecord.getCreateTime().withSecond(0).withNano(0);
        // 使用内存聚合替代直接数据库操作
        addConvertStat(promoteRecord.getAdId(), promoteRecord.getChannelId(), minute);
        
        if (type >= 0 && type < ConvertType.values().length) {
            ConvertType value = ConvertType.values()[type];
            redisUtils.execute(redis->{
                String key = String.format(Const.CONVERT_TYPE_ACTUAL_DAY_AMOUNT, value.bit, today);
                redis.opsForHash().increment(key, promoteRecord.getAdId() + "_" + promoteRecord.getChannelId(), 1);
                redis.expire(key, 2, TimeUnit.DAYS);
            });
        }

        if (promoteRecord.getConvertDayLimit() != null && promoteRecord.getConvertDayLimit() > 0) {
            redisUtils.execute(redis -> {
                String limitKey = String.format(Const.CONVERT_DAY_LIMIT_KEY, today, promoteRecord.getId());
                redis.opsForValue().increment(limitKey, 1);
                redis.expire(limitKey, 7, TimeUnit.DAYS);
            });
        }
        if (ad.getConvertDayLimit() != null && ad.getConvertDayLimit() > 0) {
            redisUtils.execute(redis -> {
                String adLimitKey = String.format(Const.AD_CONVERT_DAY_LIMIT_KEY, today, ad.getId());
                redis.opsForValue().increment(adLimitKey, 1);
                redis.expire(adLimitKey, 7, TimeUnit.DAYS);
            });
        }
        redisUtils.execute(redis -> {
            String amountKey = String.format(Const.CONVERT_DAY_ACTUAL_AMOUNT, today);
            redis.opsForHash().increment(amountKey, promoteRecord.getAdId() + "_" + promoteRecord.getChannelId(), 1);
            redis.expire(amountKey, 2, TimeUnit.DAYS);
        });
        log.info("saveConvert convert adId:{} channelId:{} clickId:{} date:{} {}", promoteRecord.getAdId(),
                promoteRecord.getChannelId(), clickRecord.getId(), date, clock.tag());
        return convertRecord;
    }

    private boolean isDeduct(PromoteRecord promoteRecord, Advertisement ad, String today, int type) {

        if (promoteRecord.getPromoteStatus().intValue() != PromoteStatusEnum.RUNNING.getStatus()) {
            log.info("deduct. pid:{} 已停止推广", promoteRecord.getId());
            return true;
        }

        Integer convertDayLimit = promoteRecord.getConvertDayLimit();
        if (convertDayLimit != null && convertDayLimit > 0) {
            Integer dayConvert = redisUtils.get(String.format(Const.CONVERT_DAY_LIMIT_KEY, today, promoteRecord.getId()), Integer.class);
            if (dayConvert != null && dayConvert >= convertDayLimit) {
                log.info("deduct. pid:{} dayConvert:{} limit:{} 转化已超过每日上限", promoteRecord.getId(), dayConvert, convertDayLimit);
                return true;
            }
        }

        Integer adConvertDayLimit = ad.getConvertDayLimit();
        if (adConvertDayLimit != null && adConvertDayLimit > 0) {
            Integer adDayConvert = redisUtils.get(String.format(Const.AD_CONVERT_DAY_LIMIT_KEY, today, ad.getId()), Integer.class);
            if (adDayConvert != null && adDayConvert >= adConvertDayLimit) {
                log.info("deduct. pid:{} adId:{} dayConvert:{} adLimit:{} 转化已超过每日上限", promoteRecord.getId(), ad.getId(), adDayConvert, adConvertDayLimit);
                return true;
            }
        }

        /*if (ad.getSettleType() >= 0 && type != ad.getSettleType()) {
            log.info("nodeduct. pid:{} adId:{} settleType:{} convertType:{} 不符合结算类型不核减", promoteRecord.getId(), ad.getId(), ad.getSettleType(), type);
            return false;
        }*/

        if (promoteRecord.getDeductRate() != null && promoteRecord.getDeductRate() > 0) {
            int index = random.nextInt(100);
            log.info("saveConvert deduct pid:{} adId:{} deduct:{} index:{}", promoteRecord.getId(), ad.getId(), promoteRecord.getDeductRate(), index);
            return index < promoteRecord.getDeductRate();
        }

        return false;
    }

    @Async
    @Override
    public void asyncNotifyConvert(ConvertRecord convertRecord) {
        notifyConvert(convertRecord);
    }

    public void notifyConvert(ConvertRecord convertRecord) {

        if (convertRecord.getConvertStatus().intValue() != ConvertStatusEnum.CONVERTED.getStatus()) {
            return;
        }
        
        if (StringUtils.hasText(convertRecord.getCallback())) {

            //调用渠道转化链接
            ResponseEntity<String> resp = callbackConvert(convertRecord);

            if (resp == null || (resp.getStatusCodeValue() / 100 != 2)) {
                getBaseMapper().incrRetryTimes(convertRecord.getClickId());
                return;
            }
        }

        LocalDateTime now = LocalDateTime.now();
        ConvertRecord to = new ConvertRecord();
        to.setEditor("system");
        to.setEditTime(now);
        to.setConvertStatus(ConvertStatusEnum.NOTIFIED.getStatus());
        update().eq("click_id", convertRecord.getClickId())
                .eq("convert_status", ConvertStatusEnum.CONVERTED.getStatus())
                .update(to);

        ClickRecord clickTo = new ClickRecord();
        clickTo.setId(convertRecord.getClickId());
        clickTo.setEditor("system");
        clickTo.setEditTime(now);
        clickTo.setClickStatus(ClickStatusEnum.CONVERTED.getStatus());
        clickRecordMapper.updateByIdWithDate(clickTo, convertRecord.getClickTime().format(DateUtils.yyyyMMdd));

        log.info("notifyConvert success. adId:{} channelId:{} clickId:{}",
                convertRecord.getAdId(), convertRecord.getChannelId(), convertRecord.getClickId());
    }

    private ResponseEntity<String> callbackConvert(ConvertRecord convertRecord) {
        
        Channel channel = channelService.getById(convertRecord.getChannelId());
        PromoteRecord promoteRecord = promoteRecordService.lambdaQuery().eq(PromoteRecord::getAdId, convertRecord.getAdId()).one();
        
        JSONObject channelJson = JSON.parseObject(channel.getJsonData());
        JSONObject promoteJson = JSON.parseObject(promoteRecord.getJsonData());
        
        String callback = getCallbackUrl(channelJson, convertRecord, promoteRecord);
        
        try {
            //识别callback不是指向本机
            UriComponentsBuilder builder = UriComponentsBuilder.fromHttpUrl(StringUtils.trimWhitespace(callback));
            
            JSONObject convertJson = JSON.parseObject(convertRecord.getJsonData());
            
            HttpMethod method = channelJson != null && channelJson.containsKey("callbackPost") ? HttpMethod.POST : HttpMethod.GET;
            JSONObject callbackBody = channelJson != null && channelJson.containsKey("callbackPost") ? channelJson.getJSONObject("callbackBody") : null;
            HttpHeaders httpHeaders = channelJson != null && channelJson.containsKey("callbackPost") ? new HttpHeaders() : null;
            
            if (convertRecord.getConvertType() != null && convertRecord.getConvertType() > 0) {
                if (StringUtils.isEmpty(channel.getConvertKey())) {
                    builder.replaceQueryParam(convertJson.getString("convertKey"), convertJson.getString("convertValue"));
                    if (callbackBody != null) {
                        callbackBody.put(convertJson.getString("convertKey"), convertJson.getString("convertValue"));
                    }
                } else {
                    int type = convertJson.getIntValue("convertType");
                    ConvertType convertType = ConvertType.values()[type];
                    switch (convertType) {
                        case activate: builder.replaceQueryParam(channel.getConvertKey(), channel.getActivateValue()); break;
                        case register: builder.replaceQueryParam(channel.getConvertKey(), channel.getRegisterValue()); break;
                        case day1: builder.replaceQueryParam(channel.getConvertKey(), channel.getDay1Value()); break;
                        case pay: builder.replaceQueryParam(channel.getConvertKey(), channel.getPayValue()); break;
                        case wake: builder.replaceQueryParam(channel.getConvertKey(), channel.getWakeValue()); break;
                        case day7: builder.replaceQueryParam(channel.getConvertKey(), channel.getDay7Value()); break;
                        case order: builder.replaceQueryParam(channel.getConvertKey(), channel.getOrderValue()); break;
                        case submit: builder.replaceQueryParam(channel.getConvertKey(), channel.getSubmitValue()); break;
                        case diy: builder.replaceQueryParam(channel.getConvertKey(), channel.getDiyValue()); break;
                    }
                    if (callbackBody != null) {
                        switch (convertType) {
                            case activate: callbackBody.put(channel.getConvertKey(), channel.getActivateValue()); break;
                            case register: callbackBody.put(channel.getConvertKey(), channel.getRegisterValue()); break;
                            case day1: callbackBody.put(channel.getConvertKey(), channel.getDay1Value()); break;
                            case pay: callbackBody.put(channel.getConvertKey(), channel.getPayValue()); break;
                            case wake: callbackBody.put(channel.getConvertKey(), channel.getWakeValue()); break;
                            case day7: callbackBody.put(channel.getConvertKey(), channel.getDay7Value()); break;
                            case order: callbackBody.put(channel.getConvertKey(), channel.getOrderValue()); break;
                            case submit: callbackBody.put(channel.getConvertKey(), channel.getSubmitValue()); break;
                            case diy: callbackBody.put(channel.getConvertKey(), channel.getDiyValue()); break;
                        }
                    }
                }
            }
            
            if (callbackBody != null) {
                JSONObject clickJson;
                if (channelJson.containsKey("callbackUrl")) {
                    clickJson = JSON.parseObject(convertRecord.getCallback());
                } else {
                    String date = convertRecord.getClickTime().format(DateUtils.yyyyMMdd);
                    ClickRecord clickRecord = clickRecordMapper.selectByIdWithDate(convertRecord.getClickId(), date);
                    clickJson = JSON.parseObject(clickRecord.getParamJson());
                }
                
                for (Map.Entry<String, Object> entry : callbackBody.entrySet()) {
                    String key = entry.getKey();
                    String value = String.valueOf(entry.getValue()).toLowerCase();
                    if (StringUtils.hasLength(value) && Const.PARAM_PATTERN.matcher(value).matches()) {
                        if (value.contains(Const.CALLBACK)) {
                            entry.setValue(UriUtils.encode(getParam(clickJson, key, Const.CALLBACK, ""), StandardCharsets.UTF_8));
                        }
                        else if (value.contains(Const.IP)) {
                            entry.setValue(getParam(clickJson, key, Const.IP, ""));
                        }
                        else if (value.contains(Const.IDFA_MD5)) {
                            entry.setValue(getParam(clickJson, key, Const.IDFA_MD5, null));
                        }
                        else if (value.contains(Const.IMEI_MD5)) {
                            entry.setValue(getParam(clickJson, key, Const.IMEI_MD5,null));
                        }
                        else if (value.contains(Const.OAID_MD5)) {
                            entry.setValue(getParam(clickJson, key, Const.OAID_MD5,null));
                        }
                        else if (value.contains(Const.IDFA)) {
                            entry.setValue(getParam(clickJson, key, Const.IDFA, null));
                        }
                        else if (value.contains(Const.IMEI)) {
                            entry.setValue(getParam(clickJson, key, Const.IMEI, null));
                        }
                        else if (value.contains(Const.OAID)) {
                            entry.setValue(getParam(clickJson, key, Const.OAID,null));
                        }
                        else if (value.contains(Const.ANDROID_ID_MD5)) {
                            entry.setValue(getParam(clickJson, key, Const.ANDROID_ID_MD5,null));
                        }
                        else if (value.contains(Const.ANDROID_ID)) {
                            entry.setValue(getParam(clickJson, key, Const.ANDROID_ID,null));
                        }
                        else if (value.contains(Const.UA)) {
                            entry.setValue(UriUtils.encode(getParam(clickJson, key, Const.UA, ""), StandardCharsets.UTF_8));
                        }
                        else if (value.contains(Const.MAC)) {
                            entry.setValue(getParam(clickJson, key, Const.MAC,null));
                        }
                        else if (value.contains(Const.TS)) {
                            entry.setValue(System.currentTimeMillis() / 1000);
                        }
                        else if (value.contains(Const.TMS)) {
                            entry.setValue(System.currentTimeMillis());
                        }
                        else if (value.contains(Const.DT)) {
                            entry.setValue(LocalDateTime.now().format(DateUtils.DEFAULT_FORMATTER));
                        }
                        else {
                            // 兼容oppo
                            entry.setValue(getParam(clickJson, key.equals("adId")?"ad_id":key, "", ""));
                        }
                    }
                }
            }
            
            if (channelJson != null) {
                String channelType = channelJson.getString("type");
                if ("baidu".equals(channelType)) {
                    String akey = Optional.ofNullable(promoteJson).map(json->json.getString("akey")).orElse(promoteRecord.getSecretKey());
                    builder.replaceQueryParam("a_value", "0")
                            .replaceQueryParam("join_type", "oaid");
                    if (StringUtils.hasLength(akey)) {
                        String sign = DigestUtils.md5DigestAsHex((builder.toUriString() + akey).getBytes());
                        builder.replaceQueryParam("sign", sign);
                    }
                }
                else if ("youku".equals(channelType)) {
                    
                    JSONObject clickJson = JSON.parseObject(convertRecord.getCallback());
                    String appKey = clickJson.getString("appKey");
                    String appSecret = Optional.ofNullable(promoteJson).map(json->json.getString("appSecret")).orElse(promoteRecord.getSecretKey());
                    String content = YoukuSignUtil.toStr(callbackBody);
                    String sign = YoukuSignUtil.sign(appKey, appSecret, content);
                    
                    JSONObject body = new JSONObject();
                    body.put("appKey", appKey);
                    body.put("signature", sign);
                    body.put("content", callbackBody);
                    callbackBody = body;
                }
                else if ("huawei".equals(channelType)) {
                    String secretkey = Optional.ofNullable(promoteJson).map(json->json.getString("secretkey")).orElse(promoteRecord.getSecretKey());
                    String body = callbackBody.toJSONString();
                    String Authorization = HuaweiSignUtil.buildAuthorizationHeader(body, secretkey);
                    httpHeaders.set("Authorization", Authorization);
                    httpHeaders.setContentType(MediaType.APPLICATION_JSON);
                }
                else if ("wifi".equals(channelType)) {
                    String clientid = Optional.ofNullable(promoteJson).map(json->json.getString("clientid")).orElse(channelJson.getString("clientid"));
                    String secretkey = Optional.ofNullable(promoteJson).map(json->json.getString("secretkey")).orElse(promoteRecord.getSecretKey());
                    builder.replaceQueryParam("clientid", clientid);
                    MultiValueMap<String, String> queryParams = builder.build().getQueryParams();
                    ArrayList<String> keys = new ArrayList<>(queryParams.keySet());
                    Collections.sort(keys);
                    String paramStr = keys.stream().map(key -> {
                        List<String> values = queryParams.get(key);
                        return key + "=" + (CollectionUtils.isEmpty(values) ? "" : values.get(0));
                    }).collect(Collectors.joining("&"));
                    String sign = DigestUtils.md5DigestAsHex((paramStr + secretkey).getBytes());
                    builder.replaceQueryParam("sign", sign.toUpperCase());
                }
                else if ("xiaomi".equals(channelType)) {
                    String secretkey = Optional.ofNullable(promoteJson).map(json->json.getString("secretkey")).orElse(promoteRecord.getSecretKey());
                    String query = builder.build().getQuery();
                    String sign = DigestUtils.md5DigestAsHex((query + secretkey).getBytes(StandardCharsets.UTF_8));
                    builder.replaceQueryParam("sign", sign);
                }
                else if ("oppo".equals(channelType)) {
                    String salt = "e0u6fnlag06lc3pl";
                    String baseKey = "XGAXicVG5GMBsx5bueOe4w==";
                    long timestamp = System.currentTimeMillis();
                    if (StringUtils.hasLength(callbackBody.getString("imei"))) {
                        callbackBody.remove("ouId");
                        callbackBody.put("type", 1);
                        String imei = callbackBody.getString("imei");
                        callbackBody.put("imei", OPPOUtils.encode(imei, baseKey));
                    } else if (StringUtils.hasLength(callbackBody.getString("ouId"))) {
                        callbackBody.remove("imei");
                        callbackBody.put("type", 2);
                        String oaid = callbackBody.getString("ouId");
                        callbackBody.put("ouId", OPPOUtils.encode(oaid, baseKey));
                    }
                    String body = callbackBody.toJSONString();
                    String signature = DigestUtils.md5DigestAsHex((body + timestamp + salt).getBytes());
                    httpHeaders.set("timestamp", String.valueOf(timestamp));
                    httpHeaders.set("signature", signature);
                    httpHeaders.setContentType(MediaType.APPLICATION_JSON);
                }
                else if ("vivo".equals(channelType)) {
                    if (StringUtils.hasLength(callbackBody.getString("oaid_md5"))) {
                        callbackBody.put("userIdType", "OAID_MD5");
                        callbackBody.put("userId", callbackBody.remove("oaid_md5"));
                        callbackBody.remove("imei_md5");
                    } else if (StringUtils.hasLength(callbackBody.getString("imei_md5"))) {
                        callbackBody.put("userIdType", "IMEI_MD5");
                        callbackBody.put("userId", callbackBody.remove("imei_md5"));
                        callbackBody.remove("oaid_md5");
                    }
                    Advertisement advertisement = advertisementService.getById(promoteRecord.getAdId());
                    JSONObject body = new JSONObject();
                    body.put("srcId", advertisement.getPreviewUrl());
                    body.put("srcType", "app");
                    body.put("pkgName", advertisement.getPkgName());
                    body.put("dataList", Collections.singletonList(callbackBody));
                    callbackBody = body;
                    httpHeaders.setContentType(MediaType.APPLICATION_JSON);
                }
                else if ("qq".equals(channelType)) {
                    callbackBody.put("trace", Collections.singletonMap("click_id", callbackBody.remove("click_id")));
                    if ("START_APP".equals(callbackBody.getString("action_type"))) {
                        JSONObject map = new JSONObject();
                        map.put("length_of_stay", 1);
                        map.put("trust", 1);
                        callbackBody.put("action_param", map);
                    } else {
                        callbackBody.put("action_param", Collections.singletonMap("trust", 1));
                    }

                    // token
                    httpHeaders.add("Access-Token", promoteRecord.getSecretKey());
                    httpHeaders.add("Timestamp", String.valueOf(System.currentTimeMillis()/1000));
                    httpHeaders.add("Nonce", UUID.randomUUID().toString());

                    JSONObject body = new JSONObject();
                    body.put("actions", Collections.singletonList(callbackBody));
                    callbackBody = body;
                    httpHeaders.setContentType(MediaType.APPLICATION_JSON);
                }
                else if ("juliang".equals(channelType)) {
                    Object callbackParam = callbackBody.remove("callback_param");
                    callbackBody.put("context", Collections.singletonMap("ad", Collections.singletonMap("callback", callbackParam)));
                    httpHeaders.setContentType(MediaType.APPLICATION_JSON);
                }
                else if ("wyy".equals(channelType)) {
                    String source = channelJson.getString("source");
                    String appkey = channelJson.getString("appkey");
                    String secretkey = channelJson.getString("secretkey");

                    builder.replaceQueryParam("source", source);
                    builder.replaceQueryParam("appkey", appkey);

                    String sign = WyyUtils.sign(builder.build().getQueryParams(), secretkey);
                    builder.replaceQueryParam("sign", sign);
                }
            }
            
            UriComponents uri = builder.build();
            if (IPUtils.isLocalhost(uri.getHost())) {
                throw new UnknownHostException();
            }
            log.info("callbackConvert adId:{} channelId:{} clickId:{} callback:{} req:{} headers:{}",
                    convertRecord.getAdId(), convertRecord.getChannelId(), convertRecord.getClickId(), uri, callbackBody, httpHeaders);
            
            ResponseEntity<String> resp;
            if (method == HttpMethod.POST) {
                HttpEntity<JSONObject> entity = new HttpEntity<>(callbackBody, httpHeaders);
                resp = restTemplate.postForEntity(uri.toUri(), entity, String.class);
            } else {
                resp = restTemplate.getForEntity(uri.encode().toUri(), String.class);
            }
            
            String body = resp.getBody();
            log.info("callbackConvert adId:{} channelId:{} clickId:{} code:{} body:{}",
                    convertRecord.getAdId(), convertRecord.getChannelId(), convertRecord.getClickId(),
                    resp.getStatusCodeValue(), body != null ? body.substring(0, Math.min(500, body.length())) : null);
            return resp;
        } catch (Exception e) {
            log.warn("callbackConvert fail. adId:{} channelId:{} clickId:{} callback:{} err:{}",
                    convertRecord.getAdId(), convertRecord.getChannelId(), convertRecord.getClickId(), callback, e.getMessage(), e);
            return null;
        }
    }
    
    private String getCallbackUrl(JSONObject channelJson, ConvertRecord convertRecord, PromoteRecord promoteRecord) {
        if (channelJson != null && channelJson.containsKey("callbackUrl")) {
            String callbackUrl = channelJson.getString("callbackUrl");
            UriComponentsBuilder callbackUrlBuilder = UriComponentsBuilder.fromHttpUrl(callbackUrl);
            JSONObject clickJson = JSON.parseObject(convertRecord.getCallback());
            callbackUrlBuilder.build().getQueryParams().forEach((key, list) -> {
                String value = list.get(0);
                if (StringUtils.hasLength(value) && Const.PARAM_PATTERN.matcher(value).matches()) {
                    value = value.toLowerCase();
                    if (value.contains(Const.TS)) {
                        callbackUrlBuilder.replaceQueryParam(key, String.valueOf(System.currentTimeMillis() / 1000));
                    }
                    else if (value.contains(Const.TMS)) {
                        callbackUrlBuilder.replaceQueryParam(key, String.valueOf(System.currentTimeMillis()));
                    }
                    else if (value.contains("secret_key")) {
                        callbackUrlBuilder.replaceQueryParam(key, promoteRecord.getSecretKey());
                    }
                    else if (value.contains(Const.UUID)) {
                        callbackUrlBuilder.replaceQueryParam(key, UUID.randomUUID().toString().replaceAll("-",""));
                    }
                    else if (value.contains(Const.CALLBACK)) {
                        callbackUrlBuilder.replaceQueryParam(key, UriUtils.encode(getParam(clickJson, key, Const.CALLBACK,""),StandardCharsets.UTF_8));
                    }
                    else if (value.contains(Const.IP)) {
                        callbackUrlBuilder.replaceQueryParam(key, getParam(clickJson, key, Const.IP,""));
                    }
                    else if (value.contains(Const.IDFA_MD5)) {
                        callbackUrlBuilder.replaceQueryParam(key, getParam(clickJson, key, Const.IDFA_MD5,""));
                    }
                    else if (value.contains(Const.IMEI_MD5)) {
                        callbackUrlBuilder.replaceQueryParam(key, getParam(clickJson, key, Const.IMEI_MD5,""));
                    }
                    else if (value.contains(Const.OAID_MD5)) {
                        callbackUrlBuilder.replaceQueryParam(key, getParam(clickJson, key, Const.OAID_MD5,""));
                    }
                    else if (value.contains(Const.IDFA)) {
                        callbackUrlBuilder.replaceQueryParam(key, getParam(clickJson, key, Const.IDFA,""));
                    }
                    else if (value.contains(Const.IMEI)) {
                        String imei = getParam(clickJson, key, Const.IMEI, "");
                        if (StringUtils.hasLength(imei)) {
                            callbackUrlBuilder.replaceQueryParam(key, imei);
                        } else {
                            callbackUrlBuilder.replaceQueryParam(key);
                        }
                    }
                    else if (value.contains(Const.OAID)) {
                        String oaid = getParam(clickJson, key, Const.OAID, "");
                        if (StringUtils.hasLength(oaid)) {
                            callbackUrlBuilder.replaceQueryParam(key, oaid);
                        } else {
                            callbackUrlBuilder.replaceQueryParam(key);
                        }
                    }
                    else if (value.contains(Const.ANDROID_ID_MD5)) {
                        callbackUrlBuilder.replaceQueryParam(key, getParam(clickJson, key, Const.ANDROID_ID_MD5,""));
                    }
                    else if (value.contains(Const.ANDROID_ID)) {
                        callbackUrlBuilder.replaceQueryParam(key, getParam(clickJson, key, Const.ANDROID_ID,""));
                    }
                    else if (value.contains(Const.UA)) {
                        callbackUrlBuilder.replaceQueryParam(key, getParam(clickJson, key, Const.UA,""));
                    }
                    else if (value.contains(Const.MAC)) {
                        callbackUrlBuilder.replaceQueryParam(key, getParam(clickJson, key, Const.MAC,""));
                    } else {
                        String Key = list.get(0).substring(1, value.length() - 1);
                        callbackUrlBuilder.replaceQueryParam(key, getParam(clickJson, key, Key,""));
                    }
                }
            });
            return callbackUrlBuilder.build().toUriString();
        }
        if (channelJson != null) {
            if ("qq".equals(channelJson.getString("type")) || "qutoutiao".equals(channelJson.getString("type"))) {
                return UriUtils.decode(convertRecord.getCallback(), StandardCharsets.UTF_8);
            }
        }
        return convertRecord.getCallback();
    }
    
    private String getParam(JSONObject paramJson, String key, String Key, String def) {
        return Optional.ofNullable(paramJson.getString(key)).orElseGet(() -> Optional.ofNullable(paramJson.getString(Key)).orElse(def));
    }
    
    @Override
    public void retryConvert(LocalDateTime start, LocalDateTime end) {
        ConvertRecordServiceImpl convertRecordService = SpringContextHolder.getBean(ConvertRecordServiceImpl.class);
        lambdaQuery()
                .between(ConvertRecord::getCreateTime, start, end)
                .eq(ConvertRecord::getConvertStatus, ConvertStatusEnum.CONVERTED.getStatus())
                .lt(ConvertRecord::getRetryTimes, 3)
                .list()
                .forEach(convertRecordService::notifyConvert);
    }

    private void addConvertStat(Long adId, Long channelId, LocalDateTime minute) {
        long seconds = minute.atZone(java.time.ZoneId.systemDefault()).toEpochSecond();
        String key = adId + "_" + channelId + "_" + minute.toString();

        Map<String, ConvertStatData> map = CONVERT_STAT_MAP.computeIfAbsent(seconds, k -> new ConcurrentHashMap<>());
        ConvertStatData statData = map.computeIfAbsent(key, k -> new ConvertStatData());

        statData.convertCount.increment();
    }

    @PostConstruct
    public void initConvertStatScheduler() {
        if (!CONVERT_STAT_RUN.compareAndSet(false, true)) {
            return;
        }
        CONVERT_STAT_EXECUTOR.scheduleAtFixedRate(() -> {
            try {
                long now = System.currentTimeMillis() / 1000;
                // 预创建未来10秒的统计数据结构
                for (int i = 0; i < 10; i++) {
                    if (CONVERT_STAT_MAP.get(now + i) == null) {
                        CONVERT_STAT_MAP.putIfAbsent(now + i, new ConcurrentHashMap<>());
                    }
                }

                // 处理3-8秒前的数据，批量入库
                for (int i = 3; i < 8; i++) {
                    long seconds = now - i;
                    Map<String, ConvertStatData> map = CONVERT_STAT_MAP.remove(seconds);
                    if (map != null && !map.isEmpty()) {
                        batchInsertConvertStat(map);
                    }
                }
            } catch (Exception e) {
                log.error("convertStat scheduler error", e);
            }
        }, 0, 5, TimeUnit.SECONDS);
    }

    @PreDestroy
    public void destroyConvertStatScheduler() {
        if (CONVERT_STAT_STOP.compareAndSet(false, true)) {
            try {
                Thread.sleep(3000);
            } catch (InterruptedException ignore) {
            }
            CONVERT_STAT_EXECUTOR.shutdown();
        }
    }

    private void batchInsertConvertStat(Map<String, ConvertStatData> statMap) {
        for (Map.Entry<String, ConvertStatData> entry : statMap.entrySet()) {
            String key = entry.getKey();
            ConvertStatData data = entry.getValue();

            if (data.convertCount.intValue() > 0) {
                try {
                    // 解析key: adId_channelId_minute
                    String[] parts = key.split("_", 3);
                    if (parts.length >= 3) {
                        Long adId = Long.valueOf(parts[0]);
                        Long channelId = Long.valueOf(parts[1]);
                        LocalDateTime minute = LocalDateTime.parse(parts[2]);

                        // 使用批量插入方法
                        convertStatMinuteMapper.batchIncrConvertCount(adId, channelId, minute, data.convertCount.intValue());
                    }
                } catch (Exception e) {
                    log.error("batchInsertConvertStat error for key: {}", key, e);
                }
            }
        }
    }

    public static void main(String[] args) {
        
        //http://trail.e.mi.com/api/callback?callback=FtAPFqj6FhgkYjY0NzRhZjQtMTM4Yy00MzVmLWFkOTgtYzcyNDJlZTRhNTI0GAAVAhggMTExMTExMTExMTExMTExMTExMTExMTExMTExMTExMTEYIDIyMjIyMjIyMjIyMjIyMjIyMjIyMjIyMjIyMjIyMjIyGBA3NzMyMjlhNjdmMGY2ZmVmAA%3D%3D&imei=&oaid=773229a67f0f6fef&conv_time=1722930698853&sign=7dd56f72023c02484c7a2486182c97fd&convType=APP_ACTIVE_NEW
        
        String callback = "FtAPFqj6FhgkYjY0NzRhZjQtMTM4Yy00MzVmLWFkOTgtYzcyNDJlZTRhNTI0GAAVAhggMTExMTExMTExMTExMTExMTExMTExMTExMTExMTExMTEYIDIyMjIyMjIyMjIyMjIyMjIyMjIyMjIyMjIyMjIyMjIyGBA3NzMyMjlhNjdmMGY2ZmVmAA%3D%3D";
        UriComponentsBuilder builder = UriComponentsBuilder.fromHttpUrl("http://trail.e.mi.com/api/callback?callback="+callback+"&oaid=773229a67f0f6fef&conv_time=1722930698853");
        String query = builder.build().getQuery();
        String sign = DigestUtils.md5DigestAsHex((query + "xZglloUIxmluxhPU").getBytes(StandardCharsets.UTF_8));
        builder.replaceQueryParam("sign", sign);
        System.out.println(builder.build().toUriString());
    }
    

}
