package com.admanager.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 应用版本信息
 */
@Component
public class VersionInfo {
    
    @Value("${app.version:unknown}")
    private String version;
    
    @Value("${app.build.time:unknown}")
    private String buildTime;
    
    public String getVersion() {
        return version;
    }
    
    public String getBuildTime() {
        return buildTime;
    }
    
    public String getFullVersion() {
        return String.format("%s (%s)", version, buildTime);
    }
}

