package com.lwz.ads.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * @author liweizhou 2025/2/15
 */
@Slf4j
@Service
public class HonorAPIService {

    public static final String HONOR_ACCESS_TOKEN = "honor_access_token";

    private RestTemplate restTemplate = new RestTemplate();

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    public String getToken() {

        if (redisTemplate != null) {
            Object token = redisTemplate.opsForValue().get(HONOR_ACCESS_TOKEN);
            if (token != null) {
                return token.toString();
            }
        }

        String url = "https://iam.developer.hihonor.com/auth/realms/advertisement/protocol/openid-connect/token";
        MultiValueMap<String, String> map = new LinkedMultiValueMap<>();
        map.add("grant_type", "client_credentials");
        map.add("client_id", "1942181475354804224");
        map.add("client_secret", "xdEhYexavXjKGWs1qHkB1BqzK9NToh5t");
        HttpHeaders httpHeaders = new HttpHeaders();
        httpHeaders.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        HttpEntity<MultiValueMap<String, String>> entity = new HttpEntity<>(map, httpHeaders);
        String resp = restTemplate.postForObject(url, entity, String.class);
//        log.info("getToken resp:{}", resp);
        JSONObject jsonObject = JSONObject.parseObject(resp);
        String accessToken = jsonObject.getString("access_token");

        if (redisTemplate != null) {
            redisTemplate.opsForValue().set(HONOR_ACCESS_TOKEN, accessToken, 1, TimeUnit.HOURS);
        }

        return accessToken;
    }

    public boolean changeStatus(Long accountId, Integer status) {
        List<String> adIds = listPlanId(accountId);
        if (adIds.isEmpty()) {
            return false;
        }
        String url = "https://ads.cloud.honor.com/openapi/v2_1/promotion/ad-campaign/status/update";
        HttpHeaders httpHeaders = new HttpHeaders();
        httpHeaders.set("X-Request-ID", UUID.randomUUID().toString());
        httpHeaders.set("Authorization", getToken());
        httpHeaders.set("sub-advertiser-id", accountId.toString());
        httpHeaders.setContentType(MediaType.APPLICATION_JSON);
        Map<String, Object> body = new HashMap<>();
        body.put("adCampaignIdList", adIds);
        body.put("adCampaignStatus", status);
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, httpHeaders);
        String resp = restTemplate.postForObject(url, entity, String.class);
        log.info("changeStatus accountId:{} status:{} resp:{}", accountId, status, resp);
        JSONObject jsonObject = JSONObject.parseObject(resp);
        return jsonObject.getIntValue("code") == 0;
    }

    public List<String> listPlanId(Long accountId) {
        String url = "https://ads.cloud.honor.com/openapi/v2_1/promotion/ad-campaign/page";
        HttpHeaders httpHeaders = new HttpHeaders();
        httpHeaders.set("X-Request-ID", UUID.randomUUID().toString());
        httpHeaders.set("Authorization", getToken());
        httpHeaders.set("sub-advertiser-id", accountId.toString());
        httpHeaders.setContentType(MediaType.APPLICATION_JSON);
        Map<String, Object> body = new HashMap<>();
        body.put("pageSize", 100);
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, httpHeaders);
        String resp = restTemplate.postForObject(url, entity, String.class);
        log.info("listPlanId accountId:{} resp:{}", accountId, resp);
        JSONObject jsonObject = JSONObject.parseObject(resp);
        if (jsonObject.getIntValue("code") == 0) {
            JSONObject data = jsonObject.getJSONObject("data");
            if (data != null) {
                JSONArray adCampaignList = data.getJSONArray("adCampaignList");
                if (adCampaignList != null) {
                    List<String> ids = new ArrayList<>(adCampaignList.size());
                    for (int i = 0; i < adCampaignList.size(); i++) {
                        JSONObject adCampaign = adCampaignList.getJSONObject(i);
                        ids.add(adCampaign.getString("adCampaignId"));
                    }
                    return ids;
                }
            }
        }
        return Collections.emptyList();
    }

    public String getAccountName(Long accountId) {
        String url = "https://ads.cloud.honor.com/openapi/v2_1/account/customer/list";
        HttpHeaders httpHeaders = new HttpHeaders();
        httpHeaders.set("X-Request-ID", UUID.randomUUID().toString());
        httpHeaders.set("Authorization", getToken());
        httpHeaders.setContentType(MediaType.APPLICATION_JSON);
        Map<String, Object> body = new HashMap<>();
        body.put("subCustomerId", accountId.toString());
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, httpHeaders);
        String resp = restTemplate.postForObject(url, entity, String.class);
        String utf8Resp = new String(resp.getBytes(StandardCharsets.ISO_8859_1));
        log.info("getAccountName accountId:{} resp:{}", accountId, utf8Resp);
        JSONObject jsonObject = JSONObject.parseObject(utf8Resp);
        if (jsonObject.getIntValue("code") == 0) {
            JSONObject data = jsonObject.getJSONObject("data");
            if (data != null) {
                JSONArray dataArray = data.getJSONArray("data");
                if (dataArray != null && !dataArray.isEmpty()) {
                    return dataArray.getJSONObject(0).getString("alias");
                }
            }
        }
        return null;
    }

    public JSONObject getAccountBalance(Long accountId) {
        String url = "https://ads.cloud.honor.com/openapi/v2_1/account/balance/query";
        HttpHeaders httpHeaders = new HttpHeaders();
        httpHeaders.set("X-Request-ID", UUID.randomUUID().toString());
        httpHeaders.set("Authorization", getToken());
        httpHeaders.set("sub-advertiser-id", accountId.toString());
        httpHeaders.setContentType(MediaType.APPLICATION_JSON);
        Map<String, Object> body = new HashMap<>();
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, httpHeaders);
        String resp = restTemplate.postForObject(url, entity, String.class);
        String utf8Resp = new String(resp.getBytes(StandardCharsets.ISO_8859_1));
        log.info("getAccountBalance accountId:{} resp:{}", accountId, utf8Resp);
        JSONObject json = JSON.parseObject(utf8Resp);
        return json.getJSONObject("data");
    }

    public boolean rechargeAccount(Long accountId, Double amount, boolean recharge) {
        String url = "https://ads.cloud.honor.com/openapi/v2_1/account/recharge-in-out";
        HttpHeaders httpHeaders = new HttpHeaders();
        httpHeaders.set("X-Request-ID", UUID.randomUUID().toString());
        httpHeaders.set("Authorization", getToken());
        httpHeaders.setContentType(MediaType.APPLICATION_JSON);
        Map<String, Object> body = new HashMap<>();
        body.put("targetAdvertiserId", accountId.toString());
        body.put("bankrollType", 1);
        body.put("transactionType", recharge ? 0 : 1);
        body.put("rechargeAmount", (long) (amount * 1000_000L));
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, httpHeaders);

        String resp = null;
        try {
            resp = restTemplate.postForObject(url, entity, String.class);
        } catch (HttpStatusCodeException e) {
            if (e.getStatusCode() == HttpStatus.TOO_MANY_REQUESTS) {
                if (redisTemplate != null) {
                    String key = "honor_account:" + accountId;
                    Long count = redisTemplate.opsForValue().increment(key, 1);
                    if (count < 3) {
                        redisTemplate.expire(key, 1, TimeUnit.HOURS);
                    }
                    if (count >= 10) {
                        redisTemplate.delete(key);
                        return false;
                    }
                }
                throw new RuntimeException("Too many requests");
            }
            log.error("rechargeAccount fail accountId:{} amount:{} recharge:{} err:{}", accountId, amount, recharge, e.getMessage(), e);
            return false;
        } catch (Exception e) {
            log.error("rechargeAccount fail accountId:{} amount:{} recharge:{} err:{}", accountId, amount, recharge, e.getMessage(), e);
            return false;
        }

        String utf8Resp = new String(resp.getBytes(StandardCharsets.ISO_8859_1));
        log.info("rechargeAccount accountId:{} amount:{} recharge:{} resp:{}", accountId, amount, recharge, utf8Resp);
        JSONObject json = JSON.parseObject(utf8Resp);
        return json.getIntValue("code") == 0;
    }



    public static void main(String[] args) {
        HonorAPIService honorAPIService = new HonorAPIService();
        String name = honorAPIService.getAccountName(195006L);
        System.out.println(name);
    }


    /**
     * 6.2.8 批量查询广告分组
     * 批量查询广告分组信息
     *
     * @param accountId 账户ID
     * @return 广告分组信息
     */
    public JSONObject batchQueryAdGroups(Long accountId) {
        String url = "https://ads.cloud.honor.com/openapi/v2_1/promotion/ad-group/query";
        HttpHeaders httpHeaders = new HttpHeaders();
        httpHeaders.set("X-Request-ID", UUID.randomUUID().toString());
        httpHeaders.set("Authorization", getToken());
        httpHeaders.set("sub-advertiser-id", accountId.toString());
        httpHeaders.setContentType(MediaType.APPLICATION_JSON);

        Map<String, Object> body = new HashMap<>();

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, httpHeaders);
        String resp = restTemplate.postForObject(url, entity, String.class);
        String utf8Resp = new String(resp.getBytes(StandardCharsets.ISO_8859_1));
        log.info("batchQueryAdGroups accountId:{} resp:{}", accountId, utf8Resp);

        return JSON.parseObject(utf8Resp);
    }

    /**
     * 6.2.13 编辑广告分组出价
     * 编辑广告分组的出价信息
     *
     * @param accountId 账户ID
     * @param adGroupIds 广告分组ID
     * @param bidAmount 出价金额，单位：元，精确到小数点后两位
     * @return 是否编辑成功
     */
    public boolean editAdGroupBid(Long accountId, List<String> adGroupIds, Double bidAmount) {
        String url = "https://ads.cloud.honor.com/openapi/v2_1/promotion/ad-group/price/update";
        HttpHeaders httpHeaders = new HttpHeaders();
        httpHeaders.set("X-Request-ID", UUID.randomUUID().toString());
        httpHeaders.set("Authorization", getToken());
        httpHeaders.set("sub-advertiser-id", accountId.toString());
        httpHeaders.setContentType(MediaType.APPLICATION_JSON);

        Map<String, Object> body = new HashMap<>();
        ArrayList<Object> adGroups = new ArrayList<>();
        body.put("adGroups", adGroups);
        for (String adGroupId : adGroupIds) {
            HashMap<String, Object> item = new HashMap<>();
            item.put("adGroupId", adGroupId);
            // 将元转换为微分单位 (1元 = 1,000,000微分)
            item.put("adBid", (long)(bidAmount * 1000000L));
            adGroups.add(item);
        }

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, httpHeaders);
        String resp = restTemplate.postForObject(url, entity, String.class);
        String utf8Resp = new String(resp.getBytes(StandardCharsets.ISO_8859_1));
        log.info("editAdGroupBid accountId:{} adGroupIds:{} bidAmount:{} resp:{}", accountId, adGroupIds, bidAmount, utf8Resp);

        JSONObject jsonObject = JSON.parseObject(utf8Resp);
        return jsonObject.getIntValue("code") == 0;
    }

}
