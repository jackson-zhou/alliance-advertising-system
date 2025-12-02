package com.admanager.config;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;

@Configuration
public class DataSourceConfig {
    // 主数据源 - ads（用于JPA和业务数据）
    @Primary
    @Bean(name = "dataSource")
    @ConfigurationProperties(prefix = "spring.datasource.ads")
    public DataSource primaryAdsDataSource() {
        return DataSourceBuilder.create().build();
    }

    // ads数据库的JdbcTemplate（主数据源）
    @Primary
    @Bean(name = "adsJdbcTemplate")
    public JdbcTemplate adsJdbcTemplate(@Qualifier("dataSource") DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }

    // 第二数据源 - almonds（仅用于用户登录验证）
    @Bean(name = "almondsDataSource")
    @ConfigurationProperties(prefix = "spring.datasource")
    public DataSource almondsDataSource() {
        return DataSourceBuilder.create().build();
    }

    // almonds数据库的JdbcTemplate（用于用户验证）
    @Bean(name = "almondsJdbcTemplate")
    public JdbcTemplate almondsJdbcTemplate(@Qualifier("almondsDataSource") DataSource almondsDataSource) {
        return new JdbcTemplate(almondsDataSource);
    }
    
    // 为了兼容，保留 admanagerJdbcTemplate 别名，指向 almonds
    @Bean(name = "admanagerJdbcTemplate")
    public JdbcTemplate admanagerJdbcTemplate(@Qualifier("almondsDataSource") DataSource almondsDataSource) {
        return new JdbcTemplate(almondsDataSource);
    }
}
