package com.lwz.ads.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

/**
 * @author liweizhou 2024/10/10
 */
@Slf4j
@Service
public class UserCodeService {
    
    @Autowired
    private RestTemplate restTemplate;
    
    public String getUserCode(String JSessionId) {
        try {
            String url = "http://localhost:8888/myUser.do";
            HttpHeaders headers = new HttpHeaders();
            headers.set("cookie", "JSESSIONID=" + JSessionId);
            HttpEntity<?> entity = new HttpEntity<>(headers);
            ResponseEntity<String> resp = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
            if (resp.getStatusCode().is2xxSuccessful()) {
                JSONObject body = JSON.parseObject(resp.getBody());
                if (body != null) {
                    return body.getString("userName");
                }
            }
        } catch (Exception e) {
            log.warn("getUserCode err:{}", e.getMessage(), e);
        }
        return null;
    }
    
}
