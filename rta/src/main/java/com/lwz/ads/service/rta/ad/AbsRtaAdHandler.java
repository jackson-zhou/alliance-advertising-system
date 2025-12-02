package com.lwz.ads.service.rta.ad;

import com.lwz.ads.constant.RtaAd;
import com.lwz.ads.constant.RtaChannel;
import com.lwz.ads.mapper.RtaStatMinuteMapper;
import com.lwz.ads.service.SysConfigLoader;
import com.lwz.ads.service.rta.*;
import com.lwz.ads.util.Clock;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.LongAdder;
import java.util.stream.Collectors;

/**
 * @author liweizhou 2024/12/23
 */
@Slf4j
public abstract class AbsRtaAdHandler implements RtaAdHandler {

    protected static final Random RANDOM = new Random();

    protected static final HttpHeaders protobufHeaders = new HttpHeaders();

    protected static final HttpHeaders jsonHeaders = new HttpHeaders();

    static {
        MediaType protobuf = new MediaType("application", "x-protobuf");
        protobufHeaders.setContentType(protobuf);
        protobufHeaders.setAccept(Arrays.asList(protobuf));
        jsonHeaders.setContentType(MediaType.APPLICATION_JSON);
    }

    @Autowired
    protected RedisTemplate<String, Object> redisTemplate;

    @Autowired
    protected SysConfigLoader sysConfigLoader;

    @Autowired
    private RtaStatMinuteMapper rtaStatMinuteMapper;

    protected abstract List<RtaAd> supports();

    protected String keyPrefix() {
        return "k:";
    }

    protected abstract Map<RtaAd, Boolean> doRequestRta(RestTemplate restTemplate, String reqId, String oaid,
            String oaidMd5, String imeiMd5, List<RtaIdAd> adList) throws Exception;

    @Override
    public boolean supports(RtaRealReq rtaRealReq) {
        return rtaRealReq.getAdList().stream().anyMatch(item -> supports().contains(item.getAd()));
    }

    @Override
    public RtaSrcResult requestRtaResult(RtaRealReq rtaRealReq, RestTemplate restTemplate) {

        String oaid = StringUtils.hasLength(rtaRealReq.getOaid()) ? rtaRealReq.getOaid()
                : StringUtils.hasLength(rtaRealReq.getOaidMd5()) ? rtaRealReq.getOaidMd5()
                        : StringUtils.hasLength(rtaRealReq.getImeiMd5()) ? rtaRealReq.getImeiMd5() : "";

        List<RtaIdAd> adList = rtaRealReq.getAdList().stream().filter(item -> supports().contains(item.getAd()))
                .collect(Collectors.toList());

        if (StringUtils.isEmpty(oaid) || adList.isEmpty()) {
            return null;
        }

        Clock clock = new Clock();
        long start = System.currentTimeMillis();
        long seconds = start / 1000;
        List<RtaAd> ads = adList.stream().map(item -> {
            addRtaCount(seconds, item.getAd(), rtaRealReq.getChannel());
            return item.getAd();
        }).collect(Collectors.toList());

        String key = keyPrefix() + oaid;
        Map<RtaAd, Boolean> cache = getCache(key, ads);
        Map<RtaAd, Boolean> all = new HashMap<>(ads.size());
        all.putAll(cache);

        // 构建没有缓存的 RtaIdAd 列表，保留原始 rtaId 信息
        List<RtaIdAd> noCacheIdAds = adList.stream()
                .filter(item -> !cache.containsKey(item.getAd()))
                .collect(Collectors.toList());
        
        // 标记缓存命中的统计
        for (RtaIdAd idAd : adList) {
            if (cache.containsKey(idAd.getAd())) {
                addRtaCache(seconds, idAd.getAd(), rtaRealReq.getChannel());
            }
        }

        try {
            if (!noCacheIdAds.isEmpty()) {
                Map<RtaAd, Boolean> map = doRequestRta(restTemplate, rtaRealReq.getReqId(), rtaRealReq.getOaid(),
                        rtaRealReq.getOaidMd5(), rtaRealReq.getImeiMd5(), noCacheIdAds);
                if (!map.isEmpty()) {
                    setCache(key, map);
                    all.putAll(map);
                }
            }
            log.info("requestRtaResult reqId:{} oaid:{} channel:{} result:{} {}", rtaRealReq.getReqId(), oaid,
                    rtaRealReq.getChannel(), all, clock.tag());
        } catch (Exception e) {
            log.warn("requestRtaResult reqId:{} ad:{} channel:{} err:{} {}", rtaRealReq.getReqId(), noCacheIdAds,
                    rtaRealReq.getChannel(), e.getMessage(), clock.tag());
            return null;
        }

        long cost = System.currentTimeMillis() - start;
        List<RtaIdResult> result = adList.stream().map(item -> {
            Boolean ret = all.get(item.getAd());
            boolean success = ret != null && ret;
            addRtaResult(seconds, item.getAd(), rtaRealReq.getChannel(), success, cost);
            return new RtaIdResult(item.getRtaId(), success);
        }).collect(Collectors.toList());

        return new RtaSrcResult(result);
    }

    protected Map<RtaAd, Boolean> getCache(String key, List<RtaAd> ads) {
        List<Object> list = redisTemplate.executePipelined((RedisConnection connection) -> {
            byte[] bytes = key.getBytes();
            for (RtaAd ad : ads) {
                connection.getBit(bytes, ad.ordinal() * 2);
                connection.getBit(bytes, ad.ordinal() * 2 + 1);
            }
            return null;
        });
        Map<RtaAd, Boolean> map = new HashMap<>(ads.size());
        for (int i = 0; i < ads.size(); i++) {
            if (Objects.equals(list.get(i * 2), Boolean.TRUE)) {
                map.put(ads.get(i), false);
            } else if (Objects.equals(list.get(i * 2 + 1), Boolean.TRUE)) {
                map.put(ads.get(i), true);
            }
        }
        return map;
    }

    protected void setCache(String key, Map<RtaAd, Boolean> map) {
        redisTemplate.executePipelined((RedisConnection connection) -> {
            byte[] bytes = key.getBytes();
            map.forEach((ad, ret) -> {
                connection.setBit(bytes, ad.ordinal() * 2, !ret);
                connection.setBit(bytes, ad.ordinal() * 2 + 1, ret);
            });
            int rtaCacheHour = sysConfigLoader.getInt("rta_cache_hour", 1);
            int seconds = rtaCacheHour * 1800 + RANDOM.nextInt(1800);
            connection.expire(bytes, seconds);
            return null;
        });
    }

    protected static final ConcurrentMap<Long, Map<RtaAd, Map<RtaChannel, RtaStat>>> STAT_MAP = new ConcurrentHashMap<>();

    protected static class RtaStat {
        LongAdder rtaCount = new LongAdder();
        LongAdder reqCount = new LongAdder();
        LongAdder successCount = new LongAdder();
        LongAdder reqCost = new LongAdder();
        LongAdder cacheCount = new LongAdder();
    }

    private void addRtaCount(long seconds, RtaAd ad, RtaChannel channel) {
        Map<RtaAd, Map<RtaChannel, RtaStat>> map = STAT_MAP.get(seconds);
        if (map == null) {
            return;
        }
        RtaStat rtaStat = map.get(ad).get(channel);
        if (rtaStat != null) {
            rtaStat.rtaCount.increment();
        }
    }

    private void addRtaCache(long seconds, RtaAd ad, RtaChannel channel) {
        Map<RtaAd, Map<RtaChannel, RtaStat>> map = STAT_MAP.get(seconds);
        if (map == null) {
            return;
        }
        RtaStat rtaStat = map.get(ad).get(channel);
        if (rtaStat != null) {
            rtaStat.cacheCount.increment();
        }
    }

    private void addRtaResult(long seconds, RtaAd ad, RtaChannel channel, boolean success, long reqCost) {
        Map<RtaAd, Map<RtaChannel, RtaStat>> map = STAT_MAP.get(seconds);
        if (map == null) {
            return;
        }
        RtaStat rtaStat = map.get(ad).get(channel);
        if (rtaStat != null) {
            rtaStat.reqCount.increment();
            rtaStat.reqCost.add(reqCost);
            if (success) {
                rtaStat.successCount.increment();
            }
        }
    }

    public static final ScheduledExecutorService EXECUTOR_SERVICE = Executors.newSingleThreadScheduledExecutor();

    public static final AtomicBoolean RUN = new AtomicBoolean(false);

    public static final AtomicBoolean STOP = new AtomicBoolean(false);

    @PostConstruct
    public void init() {
        if (!RUN.compareAndSet(false, true)) {
            return;
        }
        EXECUTOR_SERVICE.scheduleAtFixedRate(() -> {
            long now = System.currentTimeMillis() / 1000;
            for (int i = 0; i < 10; i++) {
                if (STAT_MAP.get(now + i) == null) {
                    STAT_MAP.putIfAbsent(now + i, initStatMap());
                }
            }
            for (int i = 3; i < 8; i++) {
                if (STAT_MAP.get(now - i) != null) {
                    long seconds = now - i;
                    Map<RtaAd, Map<RtaChannel, RtaStat>> map = STAT_MAP.remove(seconds);
                    if (map != null) {
                        map.forEach((ad, statMap) -> {
                            statMap.forEach((channel, stat) -> {
                                incrRtaStat(seconds, ad, channel, stat);
                            });
                        });
                    }
                }
            }
        }, 0, 5, TimeUnit.SECONDS);
    }

    private void incrRtaStat(long seconds, RtaAd ad, RtaChannel channel, RtaStat stat) {
        if (stat.rtaCount.intValue() > 0) {
            LocalDateTime minute = LocalDateTime.ofInstant(Instant.ofEpochSecond(seconds), ZoneId.systemDefault())
                    .withSecond(0);
            rtaStatMinuteMapper.incrRtaStat(ad.name(), channel.name(), minute, stat.rtaCount.intValue(),
                    stat.reqCount.intValue(), stat.successCount.intValue(), stat.reqCost.longValue(),
                    stat.cacheCount.longValue());
        }
    }

    @PreDestroy
    public void destroy() {
        if (STOP.compareAndSet(false, true)) {
            try {
                Thread.sleep(3000);
            } catch (InterruptedException ignore) {
            }
            EXECUTOR_SERVICE.shutdown();
        }
    }

    private Map<RtaAd, Map<RtaChannel, RtaStat>> initStatMap() {
        Map<RtaAd, Map<RtaChannel, RtaStat>> map = new HashMap<>(RtaAd.values().length);
        for (RtaAd ad : RtaAd.values()) {
            Map<RtaChannel, RtaStat> item = new HashMap<>(RtaChannel.values().length);
            for (RtaChannel channel : RtaChannel.values()) {
                item.put(channel, new RtaStat());
            }
            map.put(ad, item);
        }
        return map;
    }
}
