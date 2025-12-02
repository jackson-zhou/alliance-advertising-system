package com.admanager.controller;

import com.admanager.config.VersionInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 版本信息控制器
 */
@RestController
@RequestMapping("/version")
public class VersionController {
    
    @Autowired
    private VersionInfo versionInfo;
    
    @GetMapping
    public Map<String, Object> getVersion() {
        Map<String, Object> info = new HashMap<>();
        info.put("version", versionInfo.getVersion());
        info.put("buildTime", versionInfo.getBuildTime());
        info.put("fullVersion", versionInfo.getFullVersion());
        return info;
    }
}

