package com.lwz.ads.controller;

import com.lwz.ads.bean.Response;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * @author liweizhou 2024/9/11
 */
@Slf4j
@RestController
public class OauthController {
    
    @RequestMapping("oauth")
    public Response oauth(@RequestParam Map<String, Object> request){
        log.info("oauth request:{}", request);
        return Response.success();
    }
    
}
