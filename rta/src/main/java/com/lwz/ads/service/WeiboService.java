package com.lwz.ads.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.lwz.ads.util.RedisUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.DigestUtils;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;

/**
 * @author liweizhou 2024/12/27
 */
@Service
public class WeiboService {

    @Autowired
    private RedisUtils redisUtils;

    public static final RestTemplate restTemplate = new RestTemplate();

    public JSONObject getWeiboInfo(Integer pageNum) {
        String ssp_id = "200011";
        long tms = System.currentTimeMillis();
        String secret = "c4f5fd1cbfdaee5eb6f7aeab5aa0320f";
        String salt = DigestUtils.md5DigestAsHex((ssp_id+tms+secret).getBytes());
        String url = "https://gateway.biz.weibo.com/cpa-task/ad-union/get_budget_list?ssp_id={ssp_id}&timestamp={tms}&salt={salt}&pageNum={pageNum}";
        String resp = restTemplate.getForObject(url, String.class, ssp_id, tms, salt, pageNum);
        return JSON.parseObject(resp);
    }

    @Scheduled(cron = "22 * * * * ?")
    public void refreshWeibo() {
        int pageNum = 1;
        List<String> onlineTask = new ArrayList<>();
        while (true) {
            JSONObject weiboInfo = getWeiboInfo(pageNum);
            if (weiboInfo == null || !weiboInfo.containsKey("data")) {
                break;
            }
            JSONArray data = weiboInfo.getJSONArray("data");
            if (CollectionUtils.isEmpty(data)) {
                break;
            }
            for (int i = 0; i < data.size(); i++) {
                JSONObject item = data.getJSONObject(i);
                if (item.getIntValue("status") == 1) {
                    onlineTask.add(item.getString("fid"));
                }
            }
            if (data.size() < 10) {
                break;
            }
            pageNum++;
        }
        redisUtils.set("weibo_online_task", onlineTask);
    }

    public List<String> getOnlineTask() {
        return redisUtils.get("weibo_online_task", List.class);
    }

}
