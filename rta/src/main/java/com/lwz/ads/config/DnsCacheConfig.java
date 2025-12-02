package com.lwz.ads.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import jakarta.annotation.PostConstruct;
import java.net.InetAddress;
import java.security.Security;

/**
 * DNS 缓存与预热配置
 *
 * - 设置 JVM 级 DNS 缓存 TTL，减少频繁真实解析
 * - 启动时预解析关键域名，避免首个请求冷启动的 DNS 延迟
 */
@Slf4j
@Configuration
public class DnsCacheConfig {

    /** JVM DNS 正向缓存 TTL（秒） */
    @Value("${app.dns.cache.ttl:300}")
    private int dnsCacheTtlSeconds;

    /** JVM DNS 反向缓存 TTL（秒） */
    @Value("${app.dns.negative.cache.ttl:10}")
    private int negativeDnsCacheTtlSeconds;

    /** 需要预解析的域名（逗号分隔） */
    @Value("${app.dns.prewarm.hosts:alsc-cube.alibaba.com}")
    private String prewarmHosts;

    @PostConstruct
    public void setupAndPrewarm() {
        try {
            // 设置 JVM 级别的 DNS 缓存 TTL
            Security.setProperty("networkaddress.cache.ttl", String.valueOf(dnsCacheTtlSeconds));
            Security.setProperty("networkaddress.cache.negative.ttl", String.valueOf(negativeDnsCacheTtlSeconds));
            log.info("DNS cache ttl set. ttl={}s negativeTtl={}s", dnsCacheTtlSeconds, negativeDnsCacheTtlSeconds);

            // 预热解析，支持多个域名
            String[] hosts = prewarmHosts.split(",");
            for (String rawHost : hosts) {
                String host = rawHost.trim();
                if (host.isEmpty()) {
                    continue;
                }
                long start = System.currentTimeMillis();
                InetAddress[] addresses = InetAddress.getAllByName(host);
                long cost = System.currentTimeMillis() - start;
                StringBuilder ips = new StringBuilder();
                for (int i = 0; i < addresses.length; i++) {
                    if (i > 0) {
                        ips.append(',');
                    }
                    ips.append(addresses[i].getHostAddress());
                }
                log.info("DNS prewarm success. host={} ips=[{}] cost={}ms", host, ips, cost);
            }
        } catch (Exception e) {
            log.warn("DNS setup/prewarm failed. err={}", e.getMessage(), e);
        }
    }
}


