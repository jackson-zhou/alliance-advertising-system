package com.lwz.ads.service.rta.ad;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.lwz.ads.constant.RtaAd;
import com.lwz.ads.service.rta.RtaIdAd;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.DigestUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * 百度RTA处理器
 * 根据百度RTA接口文档实现：https://feitian.baidu.com/docs/apidoc/rtc.html
 * @author jackson.zhou 2025/1/27
 */
@Slf4j
@Component
public class BaiduAdHandler extends AbsRtaAdHandler {
    
    public static final List<RtaAd> SUPPORT_ADS = Arrays.asList(RtaAd.baidu);
    
    // 百度RTA配置参数
    private static final String BAIDU_RTA_URL = "https://uts.baidu.com/bidfilter";
    private static final String CHANNEL = "maochenghuaxun";
    private static final String TOKEN = "ab28861a6a704a18309804211095b1cf";
    private static final String VERSION = "2";
    private static final String TYPE = "shoubai_silent";

    @Override
    protected List<RtaAd> supports() {
        return SUPPORT_ADS;
    }

    @Override
    protected Map<RtaAd, Boolean> doRequestRta(RestTemplate restTemplate, String reqId, String oaid, String oaidMd5, String imeiMd5, List<RtaIdAd> adList) throws Exception {
        
        com.lwz.ads.util.Clock clock = new com.lwz.ads.util.Clock();
        
        // 构建请求参数
        Map<String, String> params = new HashMap<>();
        params.put("req_id", reqId != null ? reqId : UUID.randomUUID().toString().substring(0, 8));
        params.put("version", VERSION);
        params.put("channel", CHANNEL);
        params.put("type", TYPE);
        params.put("time", String.valueOf(System.currentTimeMillis() / 1000));
        
        // 设置设备标识，优先级：oaid > oaidMd5 > imeiMd5
        if (StringUtils.hasLength(oaid)) {
            params.put("oaid", oaid);
        } else if (StringUtils.hasLength(oaidMd5)) {
            params.put("oaid_md5", oaidMd5);
        } else if (StringUtils.hasLength(imeiMd5)) {
            params.put("imei_md5", imeiMd5);
        } else {
            log.warn("BaiduAdHandler no device id available for req:{}", reqId);
            return Collections.emptyMap();
        }
        
        // 生成签名
        String sign = generateSign(params, TOKEN);
        params.put("sign", sign);
        
        clock.tag(); // build params
        
        // 构建GET请求URL
        StringBuilder urlBuilder = new StringBuilder(BAIDU_RTA_URL);
        urlBuilder.append("?");
        for (Map.Entry<String, String> entry : params.entrySet()) {
            urlBuilder.append(entry.getKey()).append("=")
                     .append(URLEncoder.encode(entry.getValue(), StandardCharsets.UTF_8.toString()))
                     .append("&");
        }
        // 移除最后的&
        if (urlBuilder.length() > 0 && urlBuilder.charAt(urlBuilder.length() - 1) == '&') {
            urlBuilder.setLength(urlBuilder.length() - 1);
        }
        
        String url = urlBuilder.toString();
        log.info("BaiduAdHandler request URL: {}", url);
        
        // 发送GET请求
        String response = restTemplate.getForObject(url, String.class);
        clock.tag(); // http request
        
        log.info("BaiduAdHandler response for req:{}, oaid:{}, resp:{} {}", reqId, oaid, response, clock);
        
        // 解析响应
        if (!StringUtils.hasLength(response)) {
            log.warn("BaiduAdHandler empty response for req:{}", reqId);
            return Collections.emptyMap();
        }
        
        JSONObject responseJson = JSON.parseObject(response);
        clock.tag(); // parse json
        
        if (responseJson == null || responseJson.getIntValue("errno") != 0) {
            log.warn("BaiduAdHandler invalid response for req:{}, errno:{}, msg:{}", 
                    reqId, responseJson != null ? responseJson.getIntValue("errno") : "null", 
                    responseJson != null ? responseJson.getString("msg") : "null");
            return Collections.emptyMap();
        }
        
        // 处理响应数据
        Map<RtaAd, Boolean> result = new HashMap<>();
        
        if (VERSION.equals("2")) {
            // version=2时，返回data_arr数组
            JSONArray dataArr = responseJson.getJSONArray("data_arr");
            if (dataArr != null && !dataArr.isEmpty()) {
                for (int i = 0; i < dataArr.size(); i++) {
                    JSONObject item = dataArr.getJSONObject(i);
                    String responseType = item.getString("type");
                    int isbidding = item.getIntValue("isbidding");
                    boolean canBid = isbidding == 1;
                    
                    // 根据type匹配对应的RtaAd
                    RtaAd matchedAd = matchRtaAdByType(responseType);
                    if (matchedAd != null) {
                        result.put(matchedAd, canBid);
                    }
                }
            }
        } else {
            // version=1时，返回单个data字段
            int data = responseJson.getIntValue("data");
            boolean canBid = data == 1;
            result.put(RtaAd.baidu, canBid);
        }
        
        return result;
    }
    
    /**
     * 生成百度RTA签名
     * 签名算法：按照key进行参数数组排序，然后将每个key/val按照%s=%s的方式拼接成字符串，再拼接上token，最后对得到的字符串进行md5
     */
    private String generateSign(Map<String, String> params, String token) {
        // 按照key进行排序
        TreeMap<String, String> sortedParams = new TreeMap<>(params);
        
        // 拼接参数字符串
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> entry : sortedParams.entrySet()) {
            sb.append(entry.getKey()).append("=").append(entry.getValue());
        }
        
        // 拼接token
        sb.append(token);
        
        // MD5加密
        return DigestUtils.md5DigestAsHex(sb.toString().getBytes(StandardCharsets.UTF_8));
    }
    
    /**
     * 根据百度RTA的type字段匹配对应的RtaAd
     */
    private RtaAd matchRtaAdByType(String type) {
        if (!StringUtils.hasLength(type)) {
            return RtaAd.baidu;
        }
        
        // 根据type值匹配对应的RtaAd，这里可以根据实际业务需求调整
        switch (type) {
            case "not_sb_dau":
            case "shoubai_silent":
            case "sb_silent_3d":
            case "sb_invoke_lu_v2":
            case "sb_yau":
            case "sb_silent_wz":
            case "sb_mau_30":
            case "shoubai_silent_ab":
            case "shoubai_silent1_ab":
            case "new":
            case "main_new":
            case "main_pure_new2":
            case "sblite_slient_no_mau":
            case "sblite_mau":
            case "sblite_only_lp_exp":
            case "lite_new":
            case "lite_uplift_ks_v3_all":
            default:
                return RtaAd.baidu;
        }
    }
    
    /**
     * 重写getCache方法，禁用百度广告主的RTA缓存
     * 每次请求都直接调用RTA接口，不使用Redis缓存
     */
    @Override
    protected Map<RtaAd, Boolean> getCache(String key, List<RtaAd> ads) {
        // 百度广告主不使用缓存，直接返回空Map
        return Collections.emptyMap();
    }
    
    /**
     * 重写setCache方法，禁用百度广告主的RTA缓存
     * 不将RTA结果写入Redis缓存
     */
    @Override
    protected void setCache(String key, Map<RtaAd, Boolean> map) {
        // 百度广告主不设置缓存，空实现
        // 这样每次请求都会直接调用RTA接口
    }
}
