package com.lwz.ads.config;

import com.alibaba.fastjson.support.spring.GenericFastJsonRedisSerializer;
import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.lwz.ads.util.SmartRejectedExecutionHandler;
import io.lettuce.core.AbstractRedisClient;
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
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.util.ReflectionUtils;
import org.springframework.web.client.RestTemplate;

import jakarta.annotation.PostConstruct;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryManagerMXBean;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.concurrent.RejectedExecutionHandler;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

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
    
    // TaskExecutorCustomizer 在 Spring Boot 3.x 中已废弃，如需自定义 TaskExecutor，请直接配置 ThreadPoolTaskExecutor

    // RedisHealthIndicator 在 Spring Boot 3.x 中已移除，使用默认的健康检查即可

}
