package com.lwz.ads.service;

import com.lwz.ads.util.Convert;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * @author liweizhou 2024/5/10
 */
@Service
@Slf4j
public class UserTokenService {
    
    public static final String USER_TOKEN = "user_token:%s:%s";
    
    public static final Duration TOKEN_PERIOD = Duration.ofMinutes(10);
    
    @Autowired
    private RedisTemplate<String, Object> redisTemplate;
    
    @Autowired
    private SysConfigLoader sysConfigLoader;
    
    public boolean checkToken(String userCode, String token) {
        String key = String.format(USER_TOKEN, userCode, token);
        if (redisTemplate.hasKey(key)) {
            redisTemplate.expire(key, TOKEN_PERIOD.getSeconds(), TimeUnit.SECONDS);
            return true;
        }
        return false;
    }
    
    public String genToken(String userCode, String password) {
        String validate = String.format(USER_TOKEN, userCode, "validate");
        if (Convert.toInt(redisTemplate.opsForValue().get(validate)) > 5) {
            log.error("密码错误超过5次 userCode:{}", userCode);
            return null;
        }
        Optional<String> userPwd = sysConfigLoader.getString("user_pwd:" + userCode);
        if (userPwd.isPresent() && userPwd.get().equals(password)) {
            String token = UUID.randomUUID().toString().replaceAll("-", "");
            String key = String.format(USER_TOKEN, userCode, token);
            redisTemplate.opsForValue().set(key, "1", TOKEN_PERIOD);
            return token;
        }
        redisTemplate.opsForValue().increment(validate, 1);
        redisTemplate.expire(validate, TOKEN_PERIOD.getSeconds(), TimeUnit.SECONDS);
        return null;
    }
    
}
