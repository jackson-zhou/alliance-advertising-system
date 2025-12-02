package com.lwz.ads.config;

import com.alibaba.fastjson.support.spring.GenericFastJsonRedisSerializer;
import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.lwz.ads.util.SmartRejectedExecutionHandler;
import io.lettuce.core.AbstractRedisClient;
import io.lettuce.core.ClientOptions;
import io.lettuce.core.SocketOptions;
import io.lettuce.core.protocol.ProtocolVersion;
import io.netty.channel.EventLoopGroup;
import lombok.extern.slf4j.Slf4j;
import okhttp3.ConnectionPool;
import okhttp3.OkHttpClient;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.actuate.health.Health;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.TaskDecorator;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.RedisPassword;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceClientConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.connection.lettuce.LettucePoolingClientConfiguration;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.util.ReflectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;

import jakarta.annotation.PostConstruct;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryManagerMXBean;
import java.lang.reflect.Field;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.RejectedExecutionHandler;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import org.apache.commons.pool2.impl.GenericObjectPoolConfig;

/**
 * @author liweizhou 2020/2/2
 */
@Slf4j
@Configuration
public class MyConfig {

    @Value("${server.port}")
    private Integer port;

    @Value("${spring.profiles.active}")
    private String profile;

    @PostConstruct
    public void init(){
        List<GarbageCollectorMXBean> collectors = ManagementFactory.getGarbageCollectorMXBeans();
        log.info("####################################################################################################");
        log.info("==========================>>    server start! port:{} profile:{}    <<==========================", port, profile);
        log.info("==========================>>    collectors:{}   <<========================",
                collectors.stream().map(MemoryManagerMXBean::getName).collect(Collectors.toList()));
        log.info("####################################################################################################");
    }

    @Bean
    public RedisConnectionFactory redisConnectionFactory(
            @Value("${spring.redis.host:localhost}") String host,
            @Value("${spring.redis.port:6379}") int port,
            @Value("${spring.redis.password:}") String password,
            @Value("${spring.redis.database:0}") int database,
            @Value("${spring.redis.lettuce.pool.max-active:100}") int maxActive,
            @Value("${spring.redis.lettuce.pool.max-idle:20}") int maxIdle,
            @Value("${spring.redis.lettuce.pool.min-idle:5}") int minIdle,
            @Value("${spring.redis.lettuce.pool.time-between-eviction-runs:60s}") Duration evictionInterval,
            @Value("${spring.redis.lettuce.pool.test-on-borrow:true}") boolean testOnBorrow,
            @Value("${spring.redis.lettuce.pool.test-while-idle:true}") boolean testWhileIdle,
            @Value("${spring.redis.lettuce.pool.max-wait:5s}") Duration maxWait,
            @Value("${spring.redis.lettuce.pool.soft-min-evictable-idle-time:30m}") Duration softMinEvictableIdleTime,
            @Value("${spring.redis.lettuce.pool.min-evictable-idle-time:60m}") Duration minEvictableIdleTime,
            @Value("${spring.redis.lettuce.pool.num-tests-per-eviction-run:32}") int numTestsPerEvictionRun
    ) {
        RedisStandaloneConfiguration standalone = new RedisStandaloneConfiguration();
        standalone.setHostName(host);
        standalone.setPort(port);
        standalone.setDatabase(database);
        if (StringUtils.hasText(password)) {
            standalone.setPassword(RedisPassword.of(password));
        }

        SocketOptions socketOptions = SocketOptions.builder()
                .keepAlive(true)
                .build();

        ClientOptions clientOptions = ClientOptions.builder()
                .autoReconnect(true)
                .socketOptions(socketOptions)
                .pingBeforeActivateConnection(true)
                .protocolVersion(ProtocolVersion.RESP2)
                .build();

        GenericObjectPoolConfig<io.lettuce.core.api.StatefulConnection<?, ?>> poolConfig = new GenericObjectPoolConfig<>();
        poolConfig.setMaxTotal(maxActive);
        poolConfig.setMaxIdle(maxIdle);
        poolConfig.setMinIdle(minIdle);
        poolConfig.setNumTestsPerEvictionRun(numTestsPerEvictionRun);
        // 让连接池自动做空闲检测与逐出
        poolConfig.setTimeBetweenEvictionRuns(evictionInterval);
        poolConfig.setTestOnBorrow(testOnBorrow);
        poolConfig.setTestWhileIdle(testWhileIdle);
        try {
            // 优先使用 Duration 版本 API（较新 commons-pool2）
            poolConfig.setMaxWait(maxWait);
        } catch (NoSuchMethodError e) {
            poolConfig.setMaxWaitMillis(maxWait.toMillis());
        }
        try {
            poolConfig.setSoftMinEvictableIdleTime(softMinEvictableIdleTime);
        } catch (NoSuchMethodError e) {
            poolConfig.setSoftMinEvictableIdleTimeMillis(softMinEvictableIdleTime.toMillis());
        }
        try {
            poolConfig.setMinEvictableIdleTime(minEvictableIdleTime);
        } catch (NoSuchMethodError e) {
            poolConfig.setMinEvictableIdleTimeMillis(minEvictableIdleTime.toMillis());
        }

        LettuceClientConfiguration clientConfig = LettucePoolingClientConfiguration.builder()
                .poolConfig(poolConfig)
                .clientOptions(clientOptions)
                .commandTimeout(Duration.ofSeconds(3))
                .shutdownTimeout(Duration.ofSeconds(3))
                .build();

        return new LettuceConnectionFactory(standalone, clientConfig);
    }

    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory redisConnectionFactory) {
        RedisTemplate<String, Object> redisTemplate = new RedisTemplate<>();
        redisTemplate.setConnectionFactory(redisConnectionFactory);
        redisTemplate.setKeySerializer(redisTemplate.getStringSerializer());
        redisTemplate.setHashKeySerializer(redisTemplate.getStringSerializer());
        GenericFastJsonRedisSerializer fastJsonRedisSerializer = new GenericFastJsonRedisSerializer();
        redisTemplate.setValueSerializer(fastJsonRedisSerializer);
        redisTemplate.setHashValueSerializer(fastJsonRedisSerializer);
        return redisTemplate;
    }

    @Bean
    public RestTemplate restTemplate() {
        RestTemplate restTemplate = new RestTemplate();
        OkHttpClient.Builder okHttpClient = new OkHttpClient.Builder();
        okHttpClient.connectionPool(new ConnectionPool(20, 5, TimeUnit.MINUTES));
        // OkHttp3ClientHttpRequestFactory 在 Spring Boot 3.x 中已废弃，使用 SimpleClientHttpRequestFactory
        org.springframework.http.client.SimpleClientHttpRequestFactory requestFactory = new org.springframework.http.client.SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(java.time.Duration.ofMillis(3000));
        requestFactory.setReadTimeout(java.time.Duration.ofMillis(3000));
        restTemplate.setRequestFactory(requestFactory);
        return restTemplate;
    }

    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
        return interceptor;
    }

    @Bean
    public TaskDecorator taskDecorator() {
        return task -> {
            Map<String, String> contextMap = MDC.getCopyOfContextMap();
            return () -> {
                if (contextMap != null) {
                    MDC.setContextMap(contextMap);
                }
                try {
                    task.run();
                } finally {
                    if (contextMap != null) {
                        MDC.clear();
                    }
                }
            };
        };
    }

    @Bean
    public RejectedExecutionHandler smartRejectedExecutionHandler() {
        return new SmartRejectedExecutionHandler();
    }

    // RedisHealthIndicator 和 TaskExecutorCustomizer 在 Spring Boot 3.x 中已移除/废弃，使用默认的健康检查即可

}
