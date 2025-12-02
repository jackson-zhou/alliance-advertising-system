package com.lwz.ads.service.impl;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.protobuf.TextFormat;
import com.lwz.Main;
import com.lwz.ads.bean.DingTalkRobotMsg;
import com.lwz.ads.constant.*;
import com.lwz.ads.mapper.ClickRecordMapper;
import com.lwz.ads.mapper.ClickStatMinuteMapper;
import com.lwz.ads.mapper.entity.*;
import com.lwz.ads.service.DingTalkRobotService;
import com.lwz.ads.service.IClickRecordService;
import com.lwz.ads.service.SysConfigLoader;
import com.lwz.ads.service.WeiboService;
import com.lwz.ads.util.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.core.task.TaskDecorator;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.expression.Expression;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.http.*;
import org.springframework.http.HttpStatusCode;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.concurrent.ExecutorConfigurationSupport;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.util.*;
import org.springframework.web.client.ResponseExtractor;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponents;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.web.util.UriUtils;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.LongAdder;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * <p>
 * 点击记录, 按日分表 服务实现类
 * </p>
 *
 * @author lwz
 * @since 2020-01-30
 */
@Slf4j
@Service
public class ClickRecordServiceImpl extends ServiceImpl<ClickRecordMapper, ClickRecord> implements IClickRecordService {
    
    private final Random random = new Random();
    
    @Autowired
    private RestTemplate restTemplate;

    @Autowired
    private RedisUtils redisUtils;

    @Autowired
    private DingTalkRobotService dingTalkRobotService;

    @Autowired
    private AdvertisementServiceImpl advertisementService;
    
    @Autowired
    private ConvertRecordServiceImpl convertRecordService;

    @Autowired
    private CompanyServiceImpl companyService;
    
    @Autowired
    private ChannelServiceImpl channelService;

    @Autowired
    private PromoteRecordServiceImpl promoteRecordService;

    @Autowired
    private SysConfigLoader sysConfigLoader;

    @Autowired
    private TaskDecorator taskDecorator;

    @Autowired
    private RejectedExecutionHandler smartRejectedExecutionHandler;

    @Autowired
    private ClickStatMinuteMapper clickStatMinuteMapper;

    @Autowired
    private WeiboService weiboService;

    @Autowired
    private StringRedisTemplate stringRedisTemplate;


    @Value("${system.web.scheme:http}")
    private String scheme;

    @Value("${system.web.domain:localhost:9999}")
    private String domain;
    
    private int CLICK = 2;
    
    private int EXPOSE = 1;
    
    public static final List<Integer> DELAY_LEVEL = Arrays.asList(100, 200, 500, 1000, 2000);

    private final ConcurrentMap<Long, ThreadPoolTaskExecutor> executorConcurrentMap = new ConcurrentHashMap<>();

    private final ConcurrentMap<String, Expression> spelExpressionParserMap = new ConcurrentHashMap<>();

    private ThreadPoolTaskExecutor retryExecutor;

    @PostConstruct
    public void init() {
        retryExecutor = new ThreadPoolTaskExecutor();
        retryExecutor.setCorePoolSize(100);
        retryExecutor.setMaxPoolSize(100);
        retryExecutor.setTaskDecorator(taskDecorator);
        retryExecutor.setQueueCapacity(1000);
        retryExecutor.setThreadNamePrefix("retry-");
        retryExecutor.setRejectedExecutionHandler(smartRejectedExecutionHandler);
        retryExecutor.setAwaitTerminationSeconds(5);
        retryExecutor.initialize();
    }

    @PreDestroy
    public void destroy() {
        retryExecutor.shutdown();
        executorConcurrentMap.values().forEach(ExecutorConfigurationSupport::shutdown);
    }

    public ConcurrentMap<Long, ThreadPoolTaskExecutor> getExecutorConcurrentMap() {
        return executorConcurrentMap;
    }

    public ThreadPoolTaskExecutor getRetryExecutor() {
        return retryExecutor;
    }

    @Override
    //@Transactional
    public ClickRecord saveClick(LocalDateTime clickTime, Map<String, Object> request, String type, PromoteRecord promoteRecord, Advertisement ad) {
        Clock clock = new Clock();
        String clickId = UUID.randomUUID().toString().replaceAll("-", "");
        ClickRecord clickRecord = new ClickRecord()
                .setId(clickId)
                .setAdId(ad.getId())
                // .setAdCreator(ad.getCreator())
                .setChannelId(promoteRecord.getChannelId())
                // .setChannelCreator(promoteRecord.getChannelCreator())
                .setCreateTime(clickTime.withNano(0))
                .setTraceType(type)
                .setParamJson(JSON.toJSONString(request))
                .setClickStatus(ClickStatusEnum.RECEIVED.getStatus());

        //存表, 分表
        List<String> macList = Arrays.asList(Const.ANDROID_ID_MD5, Const.IDFA_MD5, Const.IMEI_MD5, Const.OAID_MD5, Const.ANDROID_ID, Const.IDFA, Const.IMEI, Const.OAID);
        List<String> macs = Arrays.asList(null, null, null, null, null, null, null, null);

        Object ip = request.get(Const.IP);
        if (ip != null) {
            clickRecord.setIp(ip.toString());
        }
        for (int i = 0; i < macList.size(); i++) {
            String macKey = macList.get(i);
            Object mac = request.get(macKey);
            if (!StringUtils.isEmpty(mac)) {
                macs.set(i, mac.toString());
            }
        }

        Collections.reverse(macs);
        macs.stream().filter(StringUtils::hasText).findFirst().ifPresent(clickRecord::setMac);

        Company company = companyService.getById(ad.getCompanyId());
        JSONObject companyJson = JSON.parseObject(company.getJsonData());

        // 全量去重
        if (StringUtils.hasLength(clickRecord.getMac())) {
            redisUtils.execute(redis->{
                String macString = macs.stream().filter(Objects::nonNull).collect(Collectors.joining(","));
                String key = String.format(Const.CLICK_MAC_DISTINCT, promoteRecord.getId(), macString);
                int seconds = ad.getMockConvert() > 0 && ad.getMockType() >= 0 ? 36000 : 60;
                if (companyJson != null && companyJson.containsKey("repeat_interval")) {
                    seconds = companyJson.getIntValue("repeat_interval");
                }
                if (companyJson != null && companyJson.containsKey("repeat_company")) {
                    key = String.format(Const.CLICK_MAC_COMPANY_DISTINCT, ad.getCompanyId(), macString);
                }
                if (!redis.opsForValue().setIfAbsent(key, "1", seconds, TimeUnit.SECONDS)) {
                    log.info("saveClick mac repeat clickId:{}", clickId);
                    clickRecord.setClickStatus(ClickStatusEnum.DISCARDED.getStatus());
                }
            });
        }
        clock.tag();

        // 补量逻辑
        processSupplyClick(clickRecord, promoteRecord, ad);
        clock.tag();

        if (ad.getMockConvert() > 0 && ad.getMockType() >= 0) {
//            log.info("saveClick discard clickId:{}", clickId);
//            clickRecord.setClickStatus(ClickStatusEnum.DISCARDED.getStatus());
        }

        String date = clickTime.format(DateUtils.yyyyMMdd);
        getBaseMapper().insertWithDate(clickRecord, date);
        clock.tag();
        // TODO: 保存失败也上报, 转化时兼容

        if (ad.getMockConvert() > 0 && ad.getMockType() >= 0) {
            int mock = Math.round(ad.getMockConvert() * 100);
            int index = random.nextInt(10000);
            if (index < mock) {
                // 虚拟回传
                Map<String, Object> callback = new HashMap<>();
                if (StringUtils.isEmpty(company.getConvertKey())) {
                    callback.put("eventType", ad.getMockType());
                } else {
                    switch (ConvertType.values()[ad.getMockType()]) {
                        case activate: callback.put(company.getConvertKey(), company.getActivateValue()); break;
                        case register: callback.put(company.getConvertKey(), company.getRegisterValue()); break;
                        case day1: callback.put(company.getConvertKey(), company.getDay1Value()); break;
                        case pay: callback.put(company.getConvertKey(), company.getPayValue()); break;
                        case wake: callback.put(company.getConvertKey(), company.getWakeValue()); break;
                        case day7: callback.put(company.getConvertKey(), company.getDay7Value()); break;
                        case order: callback.put(company.getConvertKey(), company.getOrderValue()); break;
                        case submit: callback.put(company.getConvertKey(), company.getSubmitValue()); break;
                        case diy: callback.put(company.getConvertKey(), company.getDiyValue()); break;
                        case recall: callback.put(company.getConvertKey(), company.getRecallValue()); break;
                    }
                }
                convertRecordService.saveConvert(clickRecord, promoteRecord, ad, date, callback);
            }
        }

        redisUtils.execute(redis -> {

            redis.executePipelined((RedisCallback<?>) connection -> {

                if (promoteRecord.getClickDayLimit() != null && promoteRecord.getClickDayLimit() > 0) {
                    String limitKey = String.format(Const.CLICK_DAY_LIMIT_KEY, date, promoteRecord.getId());
                    connection.incr(limitKey.getBytes());
                    connection.expire(limitKey.getBytes(), 86400);
                }

                if (promoteRecord.getClickMinuteLimit() != null && promoteRecord.getClickMinuteLimit() > 0) {
                    String minute = clickTime.format(DateUtils.yyyyMMdd_HHmm);
                    String limitKey = String.format(Const.CLICK_MINUTE_LIMIT_KEY, minute, promoteRecord.getId());
                    connection.incr(limitKey.getBytes());
                    connection.expire(limitKey.getBytes(), 62);
                }
                if (promoteRecord.getClickHourLimit() != null && promoteRecord.getClickHourLimit() > 0) {
                    String hour = clickTime.format(DateUtils.yyyyMMdd_HH);
                    String limitKey = String.format(Const.CLICK_HOUR_LIMIT_KEY, hour, promoteRecord.getId());
                    connection.incr(limitKey.getBytes());
                    connection.expire(limitKey.getBytes(), 3605);
                }

                if (ad.getClickDayLimit() != null && ad.getClickDayLimit() > 0) {
                    String adLimitKey = String.format(Const.AD_CLICK_DAY_LIMIT_KEY, date, ad.getId());
                    connection.incr(adLimitKey.getBytes());
                    connection.expire(adLimitKey.getBytes(), 86400);
                }

                String amountKey = String.format(Const.CLICK_DAY_AMOUNT, date);
                String pid = promoteRecord.getAdId() + "_" + promoteRecord.getChannelId();
                connection.hIncrBy(amountKey.getBytes(), pid.getBytes(), 1);
                connection.expire(amountKey.getBytes(), 86400);

                String actualKey = String.format(Const.CLICK_DAY_ACTUAL_AMOUNT, date, pid);
                int hashCode = (clickRecord.getIp() + clickRecord.getMac()).hashCode();
                connection.sAdd(actualKey.getBytes(), String.valueOf(hashCode).getBytes());
                connection.expire(actualKey.getBytes(), 86400);

                return null;
            });
        });
        
        log.info("saveClick adId:{} channelId:{} clickId:{} {}", ad.getId(), promoteRecord.getChannelId(), clickId, clock.tag());

        if (companyJson != null && "weibo".equals(companyJson.getString("type"))) {
            executeExpose(new JSONObject(request), ad, promoteRecord, clickId);
        }

        return clickRecord;
    }

    //@Async
    @Override
    //@Transactional(propagation = Propagation.REQUIRES_NEW)
    public Object asyncHandleClick(ClickRecord clickRecord, Advertisement ad, PromoteRecord promoteRecord) {
        
        ThreadPoolTaskExecutor executor = getClickExecutor(ad);
        // RTA 功能已移除，相关代码已删除
        executor.execute(() -> {
            String date = clickRecord.getCreateTime().format(DateUtils.yyyyMMdd);
            ClickRecord update = new ClickRecord();
            update.setId(clickRecord.getId());
            update.setJsonData("{}");
            getBaseMapper().updateByIdWithDate(update, date);
            
            clickRecord.setJsonData(update.getJsonData());
            executeExpose(clickRecord, ad, promoteRecord);
            handleClick(clickRecord, ad);
        });
        
        Channel channel = channelService.getById(clickRecord.getChannelId());
        if (StringUtils.hasLength(channel.getJsonData())) {
            JSONObject channelJson = JSON.parseObject(channel.getJsonData());
            if (channelJson.containsKey("click_resp")) {
                return channelJson.getJSONObject("click_resp");
            }
        }
        return null;
    }

    private boolean executeExpose(ClickRecord clickRecord, Advertisement ad, PromoteRecord promoteRecord) {
        JSONObject adJson = JSON.parseObject(ad.getJsonData());
        if (adJson != null) {
            if (adJson.containsKey("randomExpose")) {
                int end = random.nextInt(13) + 1;
                int count = random.nextInt(end) + 3;
                for (int i = 0; i < count; i++) {
                    executeExpose(JSON.parseObject(clickRecord.getParamJson()), ad, promoteRecord, clickRecord.getId());
                }
                return true;
            }
        }
        return false;
    }
    
    private void executeExpose(JSONObject paramJson, Advertisement ad, PromoteRecord promoteRecord, String clickId) {
        // 执行曝光逻辑
        try {
            String exposeUrl = ad.getExposeUrl();
            if (StringUtils.hasLength(exposeUrl)) {
                UriComponentsBuilder uriBuilder = UriComponentsBuilder.fromHttpUrl(exposeUrl);
                // 替换参数
                paramJson.forEach((key, value) -> {
                    if (value != null) {
                        uriBuilder.replaceQueryParam(key, value.toString());
                    }
                });
                URI uri = uriBuilder.build().toUri();
                restTemplate.getForEntity(uri, String.class);
            }
        } catch (Exception e) {
            log.warn("executeExpose fail. adId:{} clickId:{} err:{}", ad.getId(), clickId, e.getMessage());
        }
    }
    
    private ThreadPoolTaskExecutor getClickExecutor(Advertisement ad) {
        ThreadPoolTaskExecutor executor = executorConcurrentMap.computeIfAbsent(ad.getCompanyId(), companyId -> {
            Company company = companyService.getById(companyId);
            JSONObject config = JSON.parseObject(company.getJsonData());
            int core = 20;
            int max = 40;
            int queue = 100;
            if (config != null && config.containsKey("core") && config.containsKey("max") && config.containsKey("queue")) {
                core = config.getIntValue("core");
                max = config.getIntValue("max");
                queue = config.getIntValue("queue");
            }
            ThreadPoolTaskExecutor e = new ThreadPoolTaskExecutor();
            e.setCorePoolSize(core);
            e.setMaxPoolSize(max);
            e.setTaskDecorator(taskDecorator);
            e.setQueueCapacity(queue);
            e.setThreadNamePrefix("company-" + companyId + "-");
            e.setRejectedExecutionHandler(new ThreadPoolExecutor.DiscardPolicy());
            e.setAwaitTerminationSeconds(5);
            e.initialize();
            return e;
        });
        return executor;
    }
    
    public boolean removeExecutor(Long id) {
        ThreadPoolTaskExecutor executor = executorConcurrentMap.remove(id);
        if (executor != null) {
            executor.shutdown();
            return true;
        }
        return false;
    }

    //@Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handleClick(ClickRecord clickRecord, Advertisement ad) {

        if (clickRecord.getClickStatus().intValue() != ClickStatusEnum.RECEIVED.getStatus()) {
            return;
        }

        String date = clickRecord.getCreateTime().format(DateUtils.yyyyMMdd);

        //请求
        Company company = companyService.getById(ad.getCompanyId());

         // 检查company的json_data里的type是否为"maocheng_null"，如果是则不发送点击监测
        JSONObject companyJson = JSON.parseObject(company.getJsonData());
        if (companyJson != null && "maocheng_null".equals(companyJson.getString("type"))) {
            log.info("handleClick skip click monitoring for maocheng_null type. adId:{} channelId:{} clickId:{}", 
                    ad.getId(), clickRecord.getChannelId(), clickRecord.getId());
            
            // 直接更新点击状态为未转化，不发送监测请求
            ClickRecord to = new ClickRecord();
            to.setId(clickRecord.getId());
            to.setClickStatus(ClickStatusEnum.UNCONVERTED.getStatus());
            to.setEditor("system");
            to.setEditTime(LocalDateTime.now());
            getBaseMapper().updateByIdWithDate(to, date);
            
            log.info("handleClick skip success. adId:{} channelId:{} date:{} clickId:{}",
                    ad.getId(), clickRecord.getChannelId(), date, clickRecord.getId());
            return;
        }
    
        UriComponents adUri = buildAdTraceUri(clickRecord.getId(), ad, date, clickRecord, company);
        ResponseEntity<String> resp = requestTraceUri(adUri, ad, date, clickRecord, company);

        if (resp == null || resp.getStatusCode().is4xxClientError() || resp.getStatusCode().is5xxServerError()) {
            //增加重试次数
            String body = resp != null && resp.getBody() != null ? resp.getBody() : null;
            String clickResp = body == null ? null : body.substring(0, Math.min(body.length(), 500));
            getBaseMapper().incrRetryTimes(clickRecord.getId(), date, clickResp);
            log.info("handleClick fail. adId:{} channelId:{} date:{} clickId:{}", ad.getId(), clickRecord.getChannelId(), date, clickRecord.getId());
            return;
        }

        ClickRecord me = new ClickRecord();
        me.setId(clickRecord.getId());
        me.setClickStatus(ClickStatusEnum.RECEIVED.getStatus());
        ClickRecord to = new ClickRecord();
        to.setClickStatus(ClickStatusEnum.UNCONVERTED.getStatus());
        to.setEditor("system");
        LocalDateTime now = LocalDateTime.now();
        to.setEditTime(now);
        if (sysConfigLoader.getBoolean("log_click_detail", false)) {
            String clickUrl = adUri.encode().toUriString();
            String clickResp = resp.getBody();
            to.setClickUrl(clickUrl.length() > 1000 ? clickUrl.substring(0, 1000) : clickUrl);
            to.setClickResp(clickResp != null && clickResp.length() > 1000 ? clickResp.substring(0, 1000) : clickResp);
        }
        getBaseMapper().updateWithDate(me, to, date);

//        redisUtils.execute(redis->{
//            redis.executePipelined((RedisCallback<?>) connection -> {
//                long cost = ChronoUnit.MILLIS.between(clickRecord.getCreateTime(), now);
//                String range = inRange(cost);
//                byte[] key = String.format(Const.CLICK_COST_TOTAL_STAT, date).getBytes();
//                connection.hIncrBy(key, "total_count".getBytes(), 1);
//                connection.hIncrBy(key, "total_cost".getBytes(), cost);
//                connection.hIncrBy(key, range.getBytes(), 1);
//                return null;
//            });
//        });

        log.info("handleClick success. adId:{} channelId:{} date:{} clickId:{}",
                ad.getId(), clickRecord.getChannelId(), date, clickRecord.getId());
    }

    private String inRange(long cost) {
        if (cost < 1) {
            return "count_0-1";
        } else if (cost < 10) {
            return "count_1-9";
        } else if (cost < 100) {
            return "count_10-99";
        } else if (cost < 1000) {
            return "count_100-999";
        } else if (cost < 10000) {
            return "count_1000-9999";
        } else {
            return "count_10000+";
        }
    }

    //@Transactional
    public URI redirectHandleClick(ClickRecord clickRecord, Advertisement ad, PromoteRecord promoteRecord) {

        TraceTypeEnum traceType = TraceTypeEnum.valueOfType(ad.getTraceType());
        if (traceType == TraceTypeEnum.ASYNC) {
            SpringContextHolder.getBean(IClickRecordService.class).asyncHandleClick(clickRecord, ad, promoteRecord);
            return URI.create(ad.getPreviewUrl());
        }

        if (traceType == TraceTypeEnum.REDIRECT) {

            String date = clickRecord.getCreateTime().format(DateUtils.yyyyMMdd);

            //请求
            Company company = companyService.getById(ad.getCompanyId());
            UriComponents adUri = buildAdTraceUri(clickRecord.getId(), ad, date, clickRecord, company);

            ClickRecord to = new ClickRecord();
            to.setId(clickRecord.getId());
            to.setEditor("system");
            to.setEditTime(LocalDateTime.now());
            to.setClickStatus(ClickStatusEnum.UNCONVERTED.getStatus());
            getBaseMapper().updateByIdWithDate(to, date);

            return adUri.encode().toUri();
        }

        throw new RuntimeException("unknowns error");
    }

    private ResponseEntity<String> requestTraceUri(UriComponents adUri, Advertisement ad, String date, ClickRecord clickRecord, Company company) {
        //识别uri不是指向本机
        if (IPUtils.isLocalhost(adUri.getHost()) || domain.equals(adUri.getHost())) {
            log.error("requestTraceUri uri指向本机. adId:{} channelId:{} adUri:{}", ad.getId(), clickRecord.getChannelId(), adUri);
            return null;
        }
        Clock clock = new Clock();
        try {
            
            ResponseEntity<String> resp;
            JSONObject companyJson = JSON.parseObject(company.getJsonData());

            if (companyJson != null && "weibo".equals(companyJson.getString("type"))) {
                String fid = adUri.getQueryParams().getFirst("fid");
                List<String> onlineTask = weiboService.getOnlineTask();
                if (onlineTask != null && !onlineTask.contains(fid)) {
                    Boolean ret = redisUtils.execute(redis -> {
                        return redis.opsForValue().setIfAbsent("weibo-close-notify:" + ad.getId(), "1", 1, TimeUnit.HOURS);
                    });
                    if (Boolean.TRUE == ret) {
                        dingTalkRobotService.notify(Const.DING_ROBOT_URL, DingTalkRobotMsg.buildText().content("告警: 微博广告已停止，还在投放，广告ID：" + ad.getId() + "-" + ad.getAdName() + " 微博任务ID: " + fid).build());
                    }
//                    return null;
                }
            }
            
            if (companyJson != null && companyJson.containsKey("clickPost")) {
                HttpEntity<?> entity;
                JSONObject req = buildPostBody(date, clickRecord, companyJson);
                if ("gaotu".equals(companyJson.getString("type"))) {
                    String channelValue = adUri.getQueryParams().getFirst("channel");
                    String identityIdValue = adUri.getQueryParams().getFirst("identityId");
                    String identityName = companyJson.getJSONObject("identityNameMap").getString(identityIdValue);
                    String secretKey = companyJson.getJSONObject("secretKeyMap").getString(identityIdValue);
                    req.put("channel", channelValue);
                    JSONObject body = new JSONObject();
                    body.put("data", req);
                    body.put("identityId", identityIdValue);
                    body.put("identityName", identityName);
                    body.put("version", "1.0");
                    String reqJson = body.toJSONString();
                    char[] charArray = reqJson.toCharArray();
                    Arrays.sort(charArray);
                    String sortStr = secretKey + new String(charArray);
                    String md5 = DigestUtils.md5DigestAsHex(sortStr.getBytes());
                    String reqData = md5 + reqJson;
                    HttpHeaders headers = new HttpHeaders();
                    headers.setContentType(MediaType.MULTIPART_FORM_DATA);
                    MultiValueMap<String, String> map = new LinkedMultiValueMap<>();
                    String reqText = java.util.Base64.getEncoder().encodeToString(reqData.getBytes());
                    if (companyJson.getJSONArray("urlEncodeId").contains(identityIdValue)) {
                        reqText = UriUtils.encode(reqText, StandardCharsets.UTF_8);
                    }
                    map.add("req", reqText);
                    entity = new HttpEntity<>(map, headers);
                } else {
                    HttpHeaders headers = new HttpHeaders();
                    headers.setContentType(MediaType.APPLICATION_JSON);
                    entity = new HttpEntity<>(req, headers);
                }
                
                resp = restTemplate.postForEntity(adUri.toUri(), entity, String.class);
                
                String body = resp.getBody();
                log.info("postTraceUri success. adId:{} channelId:{} id:{} uri:{} body:{} code:{} resp:{} {}",
                        ad.getId(), clickRecord.getChannelId(), clickRecord.getId(), adUri, req,
                        resp.getStatusCode().value(), body != null ? body.substring(0, Math.min(100, body.length())) : null, clock.tag());
            } else {
                JSONObject jsonData = JSON.parseObject(company.getJsonData());
                if (jsonData != null && jsonData.containsKey("encode_callback")) {
                    String uri = adUri.toUriString();
                    resp = restTemplate.execute(uri, HttpMethod.GET, request -> {}, getResponseExtractor());
                } else {
                    resp = restTemplate.execute(adUri.encode().toUri(), HttpMethod.GET, request -> {}, getResponseExtractor());
                }
                String body = resp.getBody();
                log.info("requestTraceUri success. adId:{} channelId:{} id:{} uri:{} code:{} body:{} {}",
                        ad.getId(), clickRecord.getChannelId(), clickRecord.getId(), adUri,
                        resp.getStatusCode().value(), body != null ? body.substring(0, Math.min(500, body.length())) : null, clock.tag());
            }
            
            return resp;

        } catch (Exception e) {

            log.warn("requestTraceUri fail. adId:{} channelId:{} {} adUri:{} err:{}",
                    ad.getId(), clickRecord.getChannelId(), clock.tag(), adUri, e.getMessage(), e);

            Throwable rootCause = NestedExceptionUtils.getRootCause(e);
            if (rootCause instanceof SocketTimeoutException) {
                redisUtils.execute(redis -> {
                    String key = String.format(Const.CLICK_SOCKET_TIME_OUT, LocalDateTime.now().format(DateUtils.yyyyMMdd_HH));
                    long count = redis.opsForHash().increment(key, ad.getId().toString(), 1);
                    redis.expire(key, 2, TimeUnit.DAYS);
                    int threshold = 500;
                    if (count % threshold == 0) {
                        String content = String.format("告警: 时间: %s 广告主: %d 广告-%s: %s 1小时内调用超时达到%d次, 请注意. url: %s",
                                LocalDateTime.now().format(DateUtils.DEFAULT_FORMATTER),
                                ad.getCompanyId(), ad.getId(), ad.getAdName(), count, adUri.getHost());
                        //weChatRobotService.notify(Const.WECHAT_ROBOT_URL, WeChatRobotMsg.buildText().content(content).build());
                        dingTalkRobotService.notify(Const.DING_ROBOT_URL, DingTalkRobotMsg.buildText().content(content).build());
                    }
                });
                return null;
            }

            return ResponseEntity.badRequest().body(e.getMessage());
            
        } finally {
            redisUtils.execute(redis -> {
                String minute = LocalDateTime.now().format(DateUtils.yyyyMMdd_HHmm);
                String key = String.format(Const.CLICK_COUNT_MINUTE, ad.getId(), clickRecord.getChannelId(), minute);
                Long count = redis.opsForValue().increment(key, 1);
                if (count == null) {
                    return;
                }
                if (count < 3) {
                    redis.expire(key, 1, TimeUnit.MINUTES);
                }
                int limit = sysConfigLoader.getInt("click_count_minute_limit", 5000);
                if (count >= limit) {
                    String content = String.format("告警: 广告-%s: %s 媒体-%s 一分钟内上报超过%s, 请注意流量", ad.getId(), ad.getAdName(), clickRecord.getChannelId(), limit);
                    dingTalkRobotService.notify(Const.DING_ROBOT_URL, DingTalkRobotMsg.buildText().content(content).build());
                }
            });
        }
    }

    private static ResponseExtractor<ResponseEntity<String>> getResponseExtractor() {
        return response -> {
            HttpStatusCode statusCode = response.getStatusCode();
            HttpStatus httpStatus = HttpStatus.resolve(statusCode.value());
            if (httpStatus == null) {
                httpStatus = HttpStatus.INTERNAL_SERVER_ERROR;
            }
            HttpHeaders headers = response.getHeaders();
            if (headers.getContentLength() < 1000) {
                String body = StreamUtils.copyToString(response.getBody(), StandardCharsets.UTF_8);
                return new ResponseEntity<>(body, httpStatus);
            } else {
                response.getBody().close();
                return new ResponseEntity<>(httpStatus);
            }
        };
    }

    private UriComponents buildAdTraceUri(String clickId, Advertisement ad, String date, ClickRecord clickRecord, Company company) {
        JSONObject paramJson = JSON.parseObject(clickRecord.getParamJson());
        String[] signKey = {null};
        JSONObject adJson = JSON.parseObject(ad.getJsonData());
        JSONObject companyJson = JSON.parseObject(company.getJsonData());
        Channel channel = channelService.getById(clickRecord.getChannelId());
        JSONObject channelJson = JSON.parseObject(channel.getJsonData());
        UriComponentsBuilder adUriBuilder = UriComponentsBuilder.fromHttpUrl(ad.getTraceUrl());
        UriComponents traceUri = adUriBuilder.build();
        traceUri.getQueryParams().forEach((key, list) -> {
            if (!CollectionUtils.isEmpty(list)) {
                String value = list.get(0);
                if (StringUtils.hasLength(value) && Const.PARAM_PATTERN.matcher(value).matches()) {
                    value = value.toLowerCase();
                    if (value.contains(Const.CALLBACK)) {
                        UriComponentsBuilder callbackUriBuilder = UriComponentsBuilder.newInstance()
                                .scheme(scheme)
                                .host(Optional.ofNullable(companyJson).map(j->j.getString("callback_host")).orElse(domain))
                                ;
                        if (companyJson != null && "1".equals(companyJson.getString("callbackType"))) {
                            callbackUriBuilder.path("convert")
                                    .path("/"+date)
                                    .path("/"+clickId);
                        } else {
                            callbackUriBuilder.path("convert")
                                    .queryParam("date", date)
                                    .queryParam("reportId", clickId);
                        }
                        if (companyJson != null && companyJson.containsKey("callback")) {
                            JSONObject callbackExt = companyJson.getJSONObject("callback");
                            if (callbackExt != null){
                                callbackExt.forEach((k,v)->{
                                    if ("{click_id}".equals(v)) {
                                        callbackUriBuilder.queryParam(k, clickId);
                                    } else {
                                        callbackUriBuilder.queryParam(k, v);
                                    }
                                });
                            }
                        }
                        if (companyJson != null && "feidian".equals(companyJson.getString("type"))) {
                            String callback = fetchParam(paramJson, key, Const.CALLBACK);
                            callbackUriBuilder.replaceQueryParam("callback", UriUtils.encode(callback, StandardCharsets.UTF_8));
                        }
                        UriComponents callbackUri = callbackUriBuilder.build();
                        if (companyJson != null && companyJson.containsKey("encode_callback")) {
                            adUriBuilder.replaceQueryParam(key, UriUtils.encode(callbackUri.toUriString(), StandardCharsets.UTF_8));
                        } else {
                            adUriBuilder.replaceQueryParam(key, callbackUri.toUriString());
                        }
                    }
                    else if (value.contains(Const.IP)) {
                        adUriBuilder.replaceQueryParam(key, fetchParam(paramJson,key,Const.IP));
                    }
                    else if (value.contains(Const.IDFA_MD5)) {
                        adUriBuilder.replaceQueryParam(key, fetchParam(paramJson,key,Const.IDFA_MD5));
                    }
                    else if (value.contains(Const.IMEI_MD5)) {
                        adUriBuilder.replaceQueryParam(key, fetchParam(paramJson,key,Const.IMEI_MD5));
                    }
                    else if (value.contains(Const.OAID_MD5)) {
                        adUriBuilder.replaceQueryParam(key, fetchParam(paramJson,key,Const.OAID_MD5));
                    }
                    else if (value.contains(Const.IDFA)) {
                        adUriBuilder.replaceQueryParam(key, fetchParam(paramJson,key,Const.IDFA));
                    }
                    else if (value.contains(Const.IMEI)) {
                        adUriBuilder.replaceQueryParam(key, fetchParam(paramJson,key,Const.IMEI));
                    }
                    else if (value.contains(Const.OAID)) {
                        adUriBuilder.replaceQueryParam(key, getParam(paramJson,key,Const.OAID,paramJson.getString(Const.OAID_MD5)));
                    }
                    else if (value.contains(Const.ANDROID_ID_MD5)) {
                        adUriBuilder.replaceQueryParam(key, fetchParam(paramJson,key,Const.ANDROID_ID_MD5));
                    }
                    else if (value.contains(Const.ANDROID_ID)) {
                        adUriBuilder.replaceQueryParam(key, fetchParam(paramJson,key,Const.ANDROID_ID));
                    }
                    else if (value.contains(Const.UA)) {
                        String ua = fetchParam(paramJson,key,Const.UA);
                        adUriBuilder.replaceQueryParam(key, UriUtils.encode(UriUtils.decode(ua,StandardCharsets.UTF_8), StandardCharsets.UTF_8));
                    }
                    else if (value.contains(Const.MAC)) {
                        adUriBuilder.replaceQueryParam(key, fetchParam(paramJson,key,Const.MAC));
                    }
                    else if (value.contains(Const.SIGN)) {
                        signKey[0] = key;
                        adUriBuilder.replaceQueryParam(key);
                    }
                    else if (value.contains(Const.TS)) {
                        adUriBuilder.replaceQueryParam(key, String.valueOf(System.currentTimeMillis() / 1000));
                    }
                    else if (value.contains(Const.TMS)) {
                        adUriBuilder.replaceQueryParam(key, String.valueOf(System.currentTimeMillis()));
                    }
                    else if (value.contains(Const.DT)) {
                        adUriBuilder.replaceQueryParam(key, LocalDateTime.now().format(DateUtils.DEFAULT_FORMATTER));
                    }
                    else if (value.contains(Const.CLICK_ID)) {
                        adUriBuilder.replaceQueryParam(key, getParam(paramJson, key, Const.CLICK_ID, clickRecord.getId()));
                    }
                    else if (value.contains(Const.ADS_ID)) {
                        adUriBuilder.replaceQueryParam(key, clickRecord.getAdId());
                    }
                    else if (value.contains(Const.UUID)) {
                        adUriBuilder.replaceQueryParam(key, UUID.randomUUID().toString());
                    }
                    else if (value.contains(Const.RTA)) {
                        // RTA 功能已移除
                        adUriBuilder.replaceQueryParam(key, "");
                    }
                    else if (value.contains(Const.REQ_ID)) {
                        adUriBuilder.replaceQueryParam(key, clickRecord.getId());
                    }
                    else if (value.contains(Const.CAID)) {
                        if (paramJson.containsKey("caa")) {
                            JSONArray caa = paramJson.getJSONArray("caa");
                            if (caa != null) {
                                for (int i = 0; i < caa.size(); i++) {
                                    JSONObject caidObj = caa.getJSONObject(i);
                                    if (caidObj != null) {
                                        if ("20220111".equals(caidObj.getString("version"))) {
                                            adUriBuilder.replaceQueryParam(key, caidObj.getString("kenyId"));
                                        }
                                    }

                                }
                            }
                        }
                    }
                    else if (value.contains(Const.CLICK_URL)) {
                        PromoteRecord promoteRecord = promoteRecordService.lambdaQuery().eq(PromoteRecord::getAdId, clickRecord.getAdId()).one();
                        UriComponentsBuilder clickUrlBuilder = UriComponentsBuilder.fromHttpUrl(promoteRecord.getTraceUrl());
                        paramJson.forEach(clickUrlBuilder::replaceQueryParam);
                        if (companyJson != null && companyJson.containsKey("encode_callback")) {
                            adUriBuilder.replaceQueryParam(key, UriUtils.encode(clickUrlBuilder.build().toUriString(), StandardCharsets.UTF_8));
                        } else {
                            adUriBuilder.replaceQueryParam(key, clickUrlBuilder.toUriString());
                        }
                    }
                    else {
                        if (companyJson != null && "shangou".equals(companyJson.getString("type")) && "click_id".equals(key)) {
                            if (channelJson != null && "qq".equals(channelJson.getString("type"))) {
                                adUriBuilder.replaceQueryParam(key, fetchParam(paramJson, "request_id", "click_id"));
                            } else if (channelJson != null && "huawei".equals(channelJson.getString("type"))) {
                                adUriBuilder.replaceQueryParam(key, fetchParam(paramJson, "log_id", "click_id"));
                            } else {
                                adUriBuilder.replaceQueryParam(key, fetchParam(paramJson, "click_id", "request_id"));
                            }
                        } else {
                            adUriBuilder.replaceQueryParam(key, fetchParam(paramJson, key, value.substring(1, value.length() - 1)));
                        }
                    }
                } else if (companyJson != null && "wyxw".equals(companyJson.getString("type"))) {
                    if ("token".equals(key)) {
                        adUriBuilder.replaceQueryParam(key, UriUtils.decode(value, StandardCharsets.UTF_8));
                    } else if ("os".equals(key)) {
                        adUriBuilder.replaceQueryParam(key, "android");
                    }
                }
            }
        });
        if (StringUtils.hasLength(signKey[0])) {

            if (adJson != null && adJson.containsKey(Const.SIGN)) {
                String signScript = adJson.getString(Const.SIGN);
                StandardEvaluationContext context = new StandardEvaluationContext();
                UriComponents tempUri = adUriBuilder.build();
                context.setVariable(Const.CLICK_ID, clickRecord.getId());
                String url = tempUri.encode().toUriString();
                log.info("buildAdTraceUri param url:{}", url);
                context.setVariable(Const.URL, url);
                MultiValueMap<String, String> queryParams = tempUri.getQueryParams();
                traceUri.getQueryParams().forEach((key, list) -> {
                    if (!CollectionUtils.isEmpty(list)) {
                        String value = list.get(0);
                        if (StringUtils.hasLength(value) && Const.PARAM_PATTERN.matcher(value).matches()) {
                            value = value.toLowerCase();
                            if (value.contains(Const.CALLBACK)) {
                                context.setVariable(Const.CALLBACK, queryParams.getFirst(key));
                            } else if (value.contains(Const.IP)) {
                                context.setVariable(Const.IP, queryParams.getFirst(key));
                            } else if (value.contains(Const.IDFA_MD5)) {
                                context.setVariable(Const.IDFA_MD5, queryParams.getFirst(key));
                            } else if (value.contains(Const.IMEI_MD5)) {
                                context.setVariable(Const.IMEI_MD5, queryParams.getFirst(key));
                            } else if (value.contains(Const.OAID_MD5)) {
                                context.setVariable(Const.OAID_MD5, queryParams.getFirst(key));
                            } else if (value.contains(Const.IDFA)) {
                                context.setVariable(Const.IDFA, queryParams.getFirst(key));
                            } else if (value.contains(Const.IMEI)) {
                                context.setVariable(Const.IMEI, queryParams.getFirst(key));
                            } else if (value.contains(Const.OAID)) {
                                context.setVariable(Const.OAID, queryParams.getFirst(key));
                            } else if (value.contains(Const.TS)) {
                                context.setVariable(Const.TS, queryParams.getFirst(key));
                            } else if (value.contains(Const.TMS)) {
                                context.setVariable(Const.TMS, queryParams.getFirst(key));
                            } else if (value.contains(Const.DT)) {
                                context.setVariable(Const.DT, queryParams.getFirst(key));
                            }
                        }
                    }
                });

                Expression expression = spelExpressionParserMap.computeIfAbsent(signScript, s -> {
                    SpelExpressionParser parser = new SpelExpressionParser();
                    Expression parseExpression = parser.parseExpression(signScript);
                    return parseExpression;
                });

                Object sign = expression.getValue(context);

                adUriBuilder.replaceQueryParam(signKey[0], sign);
            }
        }
        
        handleCompanyUri(companyJson, adUriBuilder, CLICK, clickRecord.getChannelId(), paramJson, clickId);
        
        if (adJson != null && adJson.containsKey("encode_param")) {
            UriComponents components = adUriBuilder.build();
            UriComponentsBuilder builder = UriComponentsBuilder.newInstance()
                    .scheme(components.getScheme())
                    .host(components.getHost())
                    .port(components.getPort())
                    .path(components.getPath());
            components.getQueryParams().forEach((key, values) -> {
                if (CollectionUtils.isEmpty(values) || StringUtils.isEmpty(values.get(0))) {
                    builder.replaceQueryParam(key, values);
                } else {
                    String param = UriUtils.encode(String.valueOf(values.get(0)), StandardCharsets.UTF_8);
                    builder.replaceQueryParam(key, param);
                }
            });
            return builder.build();
        }
        
        return adUriBuilder.build();
    }
    
    private JSONObject buildPostBody(String date, ClickRecord clickRecord, JSONObject companyJson) {
        
        JSONObject paramJson = JSON.parseObject(clickRecord.getParamJson());
        JSONObject bodyJson = companyJson.getJSONObject("clickBody");
        if (bodyJson == null) {
            return null;
        }
        
        for (Map.Entry<String, Object> entry : bodyJson.entrySet()) {
            String key = entry.getKey();
            String value = String.valueOf(entry.getValue()).toLowerCase();
            
            if (StringUtils.hasLength(value) && Const.PARAM_PATTERN.matcher(value).matches()) {
                
                if (value.contains(Const.CALLBACK)) {
                    UriComponentsBuilder callbackUriBuilder = UriComponentsBuilder.newInstance()
                            .scheme(scheme)
                            .host(Optional.ofNullable(companyJson).map(j->j.getString("callback_host")).orElse(domain))
                            .path("convert")
                            .queryParam("date", date)
                            .queryParam("reportId", clickRecord.getId());
                    if (companyJson != null && companyJson.containsKey("callback")) {
                        // 转化类型
                        JSONObject callbackExt = companyJson.getJSONObject("callback");
                        if (callbackExt != null){
                            callbackExt.forEach(callbackUriBuilder::queryParam);
                        }
                    }
                    UriComponents callbackUri = callbackUriBuilder.build();
                    if (companyJson != null && companyJson.containsKey("encode_callback")) {
                        entry.setValue(UriUtils.encode(callbackUri.toUriString(), StandardCharsets.UTF_8));
                    } else {
                        entry.setValue(callbackUri.toUriString());
                    }
                }
                else if (value.contains(Const.IP)) {
                    entry.setValue(getParam(paramJson, key, Const.IP, ""));
                }
                else if (value.contains(Const.IDFA_MD5)) {
                    entry.setValue(getParam(paramJson, key, Const.IDFA_MD5, null));
                }
                else if (value.contains(Const.IMEI_MD5)) {
                    entry.setValue(getParam(paramJson, key, Const.IMEI_MD5,null));
                }
                else if (value.contains(Const.OAID_MD5)) {
                    entry.setValue(getParam(paramJson, key, Const.OAID_MD5,null));
                }
                else if (value.contains(Const.IDFA)) {
                    entry.setValue(getParam(paramJson, key, Const.IDFA, null));
                }
                else if (value.contains(Const.IMEI)) {
                    entry.setValue(getParam(paramJson, key, Const.IMEI, null));
                }
                else if (value.contains(Const.OAID)) {
                    entry.setValue(getParam(paramJson, key, Const.OAID,null));
                }
                else if (value.contains(Const.ANDROID_ID_MD5)) {
                    entry.setValue(getParam(paramJson, key, Const.ANDROID_ID_MD5,null));
                }
                else if (value.contains(Const.ANDROID_ID)) {
                    entry.setValue(getParam(paramJson, key, Const.ANDROID_ID,null));
                }
                else if (value.contains(Const.UA)) {
                    entry.setValue(UriUtils.encode(getParam(paramJson, key, Const.UA, ""), StandardCharsets.UTF_8));
                }
                else if (value.contains(Const.MAC)) {
                    entry.setValue(getParam(paramJson, key, Const.MAC,null));
                }
                else if (value.contains(Const.TS)) {
                    entry.setValue(getParam(paramJson, key, Const.TS, String.valueOf(System.currentTimeMillis() / 1000)));
                }
                else if (value.contains(Const.TMS)) {
                    entry.setValue(getParam(paramJson, key, Const.TMS, String.valueOf(System.currentTimeMillis())));
                }
                else if (value.contains(Const.DT)) {
                    entry.setValue(getParam(paramJson, key, Const.DT, LocalDateTime.now().format(DateUtils.DEFAULT_FORMATTER)));
                }
                else if (value.contains(Const.CLICK_ID)) {
                    entry.setValue(clickRecord.getId());
                }
                else if (value.contains(Const.ADS_ID)) {
                    entry.setValue(clickRecord.getAdId());
                }
                else if (value.contains(Const.UUID)) {
                    entry.setValue(UUID.randomUUID().toString());
                }
                else if (value.contains(Const.RTA)) {
                    // RTA 功能已移除
                    entry.setValue("");
                }
                else {
                    entry.setValue(getParam(paramJson, key, value.substring(1, value.length() - 1), ""));
                }
            
            }
        }
        
        return bodyJson;
    }
    
    private String getParam(JSONObject paramJson, String key, String Key, String def) {
        return Optional.ofNullable(paramJson.getString(key)).orElseGet(() -> Optional.ofNullable(paramJson.getString(Key)).orElse(def));
    }
    
    private String fetchParam(JSONObject paramJson, String key, String Key) {
        return Optional.ofNullable(paramJson.getString(key)).orElseGet(() -> Optional.ofNullable(paramJson.getString(Key)).orElse(""));
    }
    
    public static void main(String[] args) {
        SpelExpressionParser parser = new SpelExpressionParser();
        Expression expression = parser.parseExpression("T(org.springframework.util.DigestUtils).md5DigestAsHex(#idfa.getBytes())");
        StandardEvaluationContext context = new StandardEvaluationContext();
        context.setVariable("idfa", "78965433132");
        context.setVariable("ts", "1616506127906");
        context.setVariable("did", "9988778232323");
        context.setVariable("callback", "https://www.example.com?xxx=XXXX");

        Object sign = expression.getValue(context);
        System.out.println(sign);


        System.out.println(DigestUtils.md5DigestAsHex("78965433132116165061279069988778232323https%3A%2F%2Fwww.example.com%3Fxxx%3DXXXXe10adc3949ba59abbe56e057f20f883e".toLowerCase().getBytes()));


        String url = "https://alsc-ug-monitor-callback.alibaba.com/streamMonitor/click?os=0&medium_source=-1&delivery_type=10&ascribe_type=3&demander_type=5&biz_type=2&task_id=CDBE0561FB2DE172&propagator_id=CFEC00687E63E838EB2F7FC36C465242&propagation_site=35A5F32E17F33865&task_type=1A2&request_id=a300a9771e8f4af592a492cf2dd9706c&oaid=abcde&ip=59.21.92.11&ua=adr&callback_url=https://ads.inteyun.cn/callback?date=20231003&clickId=a300a9771e8f4af592a492cf2dd9706c&mts=1696299889047fd02ac17315219f589849109c44e709c";

        System.out.println(DigestUtils.md5DigestAsHex(url.getBytes()));

        RestTemplate rest = new RestTemplate();

        String download = "https://api.moyi.163.com/api/package/download/latest?market=cpachengyu02&os=0&action_time=1696861452517&ip=112.7.90.231";

        String result = rest.execute(download, HttpMethod.GET, request -> {
            request.getHeaders().setAccept(Arrays.asList(MediaType.APPLICATION_OCTET_STREAM));
        }, response -> {
            HttpHeaders headers = response.getHeaders();
            if (headers.getContentLength() < 1000) {
                return StreamUtils.copyToString(response.getBody(), StandardCharsets.UTF_8);
            }
            response.getBody().close();
            return null;
        });
        System.out.println(result);
    }
    
    /*

    {"sign":"T(org.springframework.util.DigestUtils).md5DigestAsHex(('access_id=tp0c9eb6a229eb4b4fb7e03827a6df73fb&ts=' + #ts + '5382905566dacf1a2c0315127d23d5b3').getBytes())"}

    */

    public static final String DECR_LUA = "local key = KEYS[1]\n" +
            "local decrement = tonumber(ARGV[1])\n" +
            "local current = tonumber(redis.call('GET', key))\n" +
            "\n" +
            "if current and decrement and current >= decrement then\n" +
            "    redis.call('DECRBY', key, decrement)\n" +
            "    return 1\n" +
            "else\n" +
            "    return 0\n" +
            "end";

    /**
     * 处理父子订单点击逻辑
     * 父订单：记录15分钟内点击量到Redis
     * 子订单：检查父订单点击量限制，按3倍比例控制上报
     */
    public void processSupplyClick(ClickRecord clickRecord, PromoteRecord promoteRecord, Advertisement ad) {
        try {
            if (StringUtils.isEmpty(promoteRecord.getJsonData())){
                return;
            }
            // 检查是否为父子订单
            JSONObject jsonData = JSON.parseObject(promoteRecord.getJsonData());
            if (jsonData == null) {
                return;
            }

            String orderType = jsonData.getString("type");
            String date = LocalDate.now().format(DateUtils.yyyyMMdd);
            if ("parent_ad".equals(orderType)) {
                int ratio = jsonData.containsKey("report_ratio") ? jsonData.getIntValue("report_ratio") : 1;
                redisUtils.execute(redis -> {
                    String key = String.format("ad_supply:%s:%s", date, ad.getId());
                    Long increment = redis.opsForValue().increment(key, ratio);
                    redis.expire(key, 1, TimeUnit.DAYS);

                    String idKey = String.format("ad_supply_id:%s:%s", date, ad.getId());
                    Long size = redis.opsForZSet().size(idKey);

                    long min = Math.min(increment, size);
                    if (min > 0) {
                        Long result = decrKey(key, min);
                        log.info("processSupplyClick parent ad:{} result:{}", ad.getId(), result);
                        if (result == 1) {
                            Set<Object> ids = redis.opsForZSet().reverseRange(idKey, -min, -1);
                            if (CollectionUtils.isEmpty(ids)) {
                                return;
                            }
                            redis.opsForZSet().remove(idKey, ids.toArray());
                            ids.forEach(id -> {
                                ClickRecord me = new ClickRecord();
                                me.setId(id.toString());
                                me.setClickStatus(ClickStatusEnum.DISCARDED.getStatus());
                                me.setRetryTimes(0);
                                ClickRecord to = new ClickRecord();
                                to.setClickStatus(ClickStatusEnum.RECEIVED.getStatus());
                                getBaseMapper().updateWithDate(me, to, date);
                            });
                        }
                    }
                });

            } else if ("child_ad".equals(orderType)) {
                long parentAdId = jsonData.getLongValue("parent_ad_id");
                String key = String.format("ad_supply:%s:%s", date, parentAdId);

                redisUtils.execute(redis -> {
                    Long result = decrKey(key, 1);
                    log.info("processSupplyClick children ad:{} result:{}", ad.getId(), result);
                    if (result == 0) {
                        clickRecord.setClickStatus(ClickStatusEnum.DISCARDED.getStatus());
                    } else {
                        String idKey = String.format("ad_supply_id:%s:%s", date, parentAdId);
                        redis.opsForZSet().add(idKey, clickRecord.getId(), System.currentTimeMillis());
                        LocalDateTime expire = LocalDate.now().plusDays(1).atStartOfDay();
                        long between = ChronoUnit.SECONDS.between(LocalDateTime.now(), expire);
                        redis.expire(idKey, between, TimeUnit.SECONDS);
                    }
                });
            }
        } catch (Exception e) {
            log.error("处理父子订单点击逻辑异常. adId:{}, clickId:{}, error:{}", 
                     ad.getId(), clickRecord.getId(), e.getMessage(), e);
        }
    }

    private Long decrKey(String key, long count) {
        DefaultRedisScript<Long> redisScript = new DefaultRedisScript();
        redisScript.setScriptText(DECR_LUA);
        redisScript.setResultType(Long.class);
        return stringRedisTemplate.execute(redisScript, Arrays.asList(key), String.valueOf(count));
    }

    /**
     * 处理父订单点击
     */
    private void handleParentOrderClick(ClickRecord clickRecord, PromoteRecord promoteRecord, Advertisement ad, JSONObject jsonData) {
        try {
            // 获取时间窗口配置，默认15分钟
            Integer timeWindow = jsonData.getInteger("time_window");
            if (timeWindow == null) timeWindow = 15;

            // Redis Key: parent_order_clicks:{adId}:{timeWindow}
            String key = String.format("parent_order_clicks:%d:%d", ad.getId(), timeWindow);
            long currentTime = System.currentTimeMillis();
            final Integer finalTimeWindow = timeWindow;
            
            // 添加到ZSET，score为时间戳，member为点击ID
            redisUtils.execute(redis -> {
                redis.opsForZSet().add(key, clickRecord.getId(), currentTime);
                // 设置过期时间为时间窗口+1分钟，确保数据完整性
                redis.expire(key, (finalTimeWindow + 1) * 60, TimeUnit.SECONDS);
                
                // 清理过期数据：移除时间窗口之前的数据
                long windowStart = currentTime - finalTimeWindow * 60 * 1000;
                redis.opsForZSet().removeRangeByScore(key, 0, windowStart);
            });

            log.debug("父订单点击记录成功. adId:{}, clickId:{}, timeWindow:{}, key:{}", 
                     ad.getId(), clickRecord.getId(), timeWindow, key);
        } catch (Exception e) {
            log.error("记录父订单点击失败. adId:{}, clickId:{}, error:{}", 
                     ad.getId(), clickRecord.getId(), e.getMessage(), e);
        }
    }

    /**
     * 处理子订单点击
     */
    private void handleChildOrderClick(ClickRecord clickRecord, PromoteRecord promoteRecord, Advertisement ad, JSONObject jsonData) {
        try {
            // 获取父订单ID和上报比例
            Long parentAdId = jsonData.getLong("parent_ad_id");
            Integer reportRatio = jsonData.getInteger("report_ratio");
            Integer timeWindow = jsonData.getInteger("time_window");
            
            // 设置默认值
            if (reportRatio == null) reportRatio = 3;
            if (timeWindow == null) timeWindow = 15;
            
            if (parentAdId == null) {
                log.warn("子订单缺少父订单ID配置. adId:{}, clickId:{}", ad.getId(), clickRecord.getId());
                return;
            }

            // 获取父订单时间窗口内点击量
            Long parentClickCount = getParentOrderClickCount(parentAdId, timeWindow);
            
            // 计算最大可上报数量
            Long maxReportCount = parentClickCount * reportRatio;
            
            // 获取子订单当前时间窗口内已上报数量
            Long currentReportCount = getChildOrderReportCount(ad.getId(), timeWindow);
            
            log.debug("子订单点击检查. adId:{}, parentAdId:{}, parentClickCount:{}, maxReport:{}, currentReport:{}, ratio:{}", 
                     ad.getId(), parentAdId, parentClickCount, maxReportCount, currentReportCount, reportRatio);

            // 判断是否允许上报
            if (currentReportCount >= maxReportCount) {
                // 超出限制，标记为丢弃
                clickRecord.setClickStatus(ClickStatusEnum.DISCARDED.getStatus());
                log.info("子订单点击超出上报限制，已丢弃. adId:{}, clickId:{}, parentClickCount:{}, maxReport:{}, currentReport:{}", 
                         ad.getId(), clickRecord.getId(), parentClickCount, maxReportCount, currentReportCount);
            } else {
                // 可以上报，记录子订单上报统计
                recordChildOrderReport(ad.getId(), timeWindow, clickRecord.getId());
            }
        } catch (Exception e) {
            log.error("处理子订单点击失败. adId:{}, clickId:{}, error:{}", 
                     ad.getId(), clickRecord.getId(), e.getMessage(), e);
        }
    }

    /**
     * 获取父订单时间窗口内点击量
     */
    private Long getParentOrderClickCount(Long parentAdId, Integer timeWindow) {
        try {
            String key = String.format("parent_order_clicks:%d:%d", parentAdId, timeWindow);
            return redisUtils.execute(redis -> {
                // 清理过期数据
                long currentTime = System.currentTimeMillis();
                long windowStart = currentTime - timeWindow * 60 * 1000;
                redis.opsForZSet().removeRangeByScore(key, 0, windowStart);
                
                // 返回当前窗口内的数据量
                return redis.opsForZSet().zCard(key);
            });
        } catch (Exception e) {
            log.error("获取父订单点击量失败. parentAdId:{}, timeWindow:{}, error:{}", 
                     parentAdId, timeWindow, e.getMessage(), e);
            return 0L;
        }
    }

    /**
     * 获取子订单时间窗口内已上报数量
     */
    private Long getChildOrderReportCount(Long childAdId, Integer timeWindow) {
        try {
            String key = String.format("child_order_reports:%d:%d", childAdId, timeWindow);
            final Integer finalTimeWindow = timeWindow;
            return redisUtils.execute(redis -> {
                // 清理过期数据
                long currentTime = System.currentTimeMillis();
                long windowStart = currentTime - finalTimeWindow * 60 * 1000;
                redis.opsForZSet().removeRangeByScore(key, 0, windowStart);
                
                // 返回当前窗口内的数据量
                return redis.opsForZSet().zCard(key);
            });
        } catch (Exception e) {
            log.error("获取子订单上报量失败. childAdId:{}, timeWindow:{}, error:{}", 
                     childAdId, timeWindow, e.getMessage(), e);
            return 0L;
        }
    }

    /**
     * 记录子订单上报统计
     */
    private void recordChildOrderReport(Long childAdId, Integer timeWindow, String clickId) {
        try {
            String key = String.format("child_order_reports:%d:%d", childAdId, timeWindow);
            long currentTime = System.currentTimeMillis();
            final Integer finalTimeWindow = timeWindow;
            
            redisUtils.execute(redis -> {
                redis.opsForZSet().add(key, clickId, currentTime);
                // 设置过期时间为时间窗口+1分钟
                redis.expire(key, (finalTimeWindow + 1) * 60, TimeUnit.SECONDS);
                
                // 清理过期数据
                long windowStart = currentTime - finalTimeWindow * 60 * 1000;
                redis.opsForZSet().removeRangeByScore(key, 0, windowStart);
            });

            log.debug("子订单上报统计记录成功. childAdId:{}, clickId:{}, timeWindow:{}, key:{}", 
                     childAdId, clickId, timeWindow, key);
        } catch (Exception e) {
            log.error("记录子订单上报统计失败. childAdId:{}, clickId:{}, error:{}", 
                     childAdId, clickId, e.getMessage(), e);
        }
    }

    /**
     * 处理优酷 RTA 的 sign 计算
     * 根据优酷文档：将（oaid、oaidMd5、imeiMd5、idfa、idfaMd5）中不为空的值按顺序拼接，
     * 然后拼接requestTime、requestId、secretKey，URL编码后计算MD5
     */
    void handleYoukuRtaSign(JSONObject companyJson, UriComponentsBuilder uriBuilder, JSONObject paramJson, String clickId) {
        try {
            // 获取 secretKey
            String secretKey = companyJson.getString("secretKey");
            if (StringUtils.isEmpty(secretKey)) {
                log.warn("优酷 RTA secretKey 未配置");
                return;
            }

            // 获取当前时间戳和请求ID
            long requestTime = System.currentTimeMillis();
            String requestId = clickId;

            // 按顺序拼接设备标识
            StringBuilder sb = new StringBuilder();
            
            // 获取设备标识
            String oaid = paramJson.getString(Const.OAID);
            String oaidMd5 = paramJson.getString(Const.OAID_MD5);
            String imeiMd5 = paramJson.getString(Const.IMEI_MD5);
            String idfa = paramJson.getString(Const.IDFA);
            String idfaMd5 = paramJson.getString(Const.IDFA_MD5);

            // 按顺序拼接不为空的设备标识
            if (StringUtils.hasLength(oaid)) {
                sb.append(oaid);
            }
            if (StringUtils.hasLength(oaidMd5)) {
                sb.append(oaidMd5);
            }
            if (StringUtils.hasLength(imeiMd5)) {
                sb.append(imeiMd5);
            }
            if (StringUtils.hasLength(idfa)) {
                sb.append(idfa);
            }
            if (StringUtils.hasLength(idfaMd5)) {
                sb.append(idfaMd5);
            }

            // 拼接时间戳、请求ID和密钥
            sb.append(requestTime);
            sb.append(requestId);
            sb.append(secretKey);

            // URL编码
            String encodedStr = URLEncoder.encode(sb.toString(), StandardCharsets.UTF_8.name());
            
            // 计算MD5
            String sign = DigestUtils.md5DigestAsHex(encodedStr.getBytes(StandardCharsets.UTF_8));

            // 更新URL参数
            uriBuilder.replaceQueryParam("sign", sign);
            uriBuilder.replaceQueryParam("requestTime", requestTime);
            uriBuilder.replaceQueryParam("requestId", requestId);

            log.debug("优酷 RTA sign 计算完成. requestId:{}, sign:{}", requestId, sign);

        } catch (Exception e) {
            log.error("优酷 RTA sign 计算失败", e);
        }
    }

    void handleXimalayaRtaSign(JSONObject companyJson, UriComponentsBuilder uriBuilder, JSONObject paramJson) {
        try {
            // 获取 secretKey
            String secretKey = companyJson.getString("secretKey");
            if (StringUtils.isEmpty(secretKey)) {
                log.warn("喜马拉雅 RTA secretKey 未配置");
                return;
            }
            
            // 获取必要参数
            String requestId = paramJson.getString("requestId");
            String ximaTs = paramJson.getString("xima_ts");
            String channel = paramJson.getString("channel");
            
            if (StringUtils.isEmpty(requestId) || StringUtils.isEmpty(ximaTs) || StringUtils.isEmpty(channel)) {
                log.warn("喜马拉雅 RTA 缺少必要参数: requestId={}, xima_ts={}, channel={}", requestId, ximaTs, channel);
                return;
            }
            
            // 按照算法计算签名: sign=md5(requestid+xima_ts +channel+secretKey)
            String signString = requestId + ximaTs + channel + secretKey;
            String sign = DigestUtils.md5DigestAsHex(signString.getBytes(StandardCharsets.UTF_8));
            
            // 添加签名到请求参数
            uriBuilder.replaceQueryParam("sign", sign);
            
            log.debug("喜马拉雅 RTA sign 计算完成. requestId:{}, sign:{}", requestId, sign);
            
        } catch (Exception e) {
            log.error("喜马拉雅 RTA sign 计算失败", e);
        }
    }
    
    @Override
    public void retryClick(String date) {
        // 重试点击逻辑
        log.info("retryClick date:{}", date);
    }
    
    @Override
    public void createTable() {
        // 建表逻辑
        log.info("createTable");
    }
    
    @Override
    public void deleteClickTable() {
        // 删表逻辑
        log.info("deleteClickTable");
    }
    
    public void clickStat(Long adId, Long channelId, LocalDateTime clickTime, boolean success, long cost) {
        // 点击统计逻辑
        log.debug("clickStat adId:{} channelId:{} clickTime:{} success:{} cost:{}", adId, channelId, clickTime, success, cost);
    }
    
    public void addLimitCount(Long adId, Long channelId, LocalDateTime clickTime) {
        // 添加限制计数逻辑
        log.debug("addLimitCount adId:{} channelId:{} clickTime:{}", adId, channelId, clickTime);
    }
    
    public void asyncExecuteExpose(Map<String, Object> request, Advertisement ad, PromoteRecord promoteRecord) {
        // 异步执行曝光
        ThreadPoolTaskExecutor executor = getClickExecutor(ad);
        executor.execute(() -> {
            JSONObject paramJson = new JSONObject(request);
            executeExpose(paramJson, ad, promoteRecord, UUID.randomUUID().toString().replaceAll("-", ""));
        });
    }
    
    private void handleCompanyUri(JSONObject companyJson, UriComponentsBuilder adUriBuilder, int type, Long channelId, JSONObject paramJson, String clickId) {
        // 处理公司URI逻辑
        if (companyJson != null && companyJson.containsKey("uri_params")) {
            JSONObject uriParams = companyJson.getJSONObject("uri_params");
            uriParams.forEach((key, value) -> {
                if (value != null) {
                    adUriBuilder.replaceQueryParam(key, value.toString());
                }
            });
        }
    }
}
