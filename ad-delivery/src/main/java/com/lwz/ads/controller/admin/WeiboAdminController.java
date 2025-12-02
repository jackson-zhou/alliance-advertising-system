package com.lwz.ads.controller.admin;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import org.springframework.util.DigestUtils;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;

/**
 * @author liweizhou 2024/8/28
 */
@RestController
@RequestMapping("/admin/api")
public class WeiboAdminController {
    
    private RestTemplate restTemplate = new RestTemplate();
    
    @RequestMapping("budgetList")
    public JSONObject budgetList(@RequestParam(defaultValue = "1") Integer pageNum){
        String ssp_id = "200011";
        long tms = System.currentTimeMillis();
        String secret = "c4f5fd1cbfdaee5eb6f7aeab5aa0320f";
        String salt = DigestUtils.md5DigestAsHex((ssp_id+tms+secret).getBytes());
        String url = "https://gateway.biz.weibo.com/cpa-task/ad-union/get_budget_list?ssp_id={ssp_id}&timestamp={tms}&salt={salt}&pageNum={pageNum}";
        String resp = restTemplate.getForObject(url, String.class, ssp_id, tms, salt, pageNum);
        return JSON.parseObject(resp);
    }
    
}
