package com.lwz.ads.service.impl;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lwz.ads.constant.Const;
import com.lwz.ads.constant.PromoteStatusEnum;
import com.lwz.ads.constant.TraceTypeEnum;
import com.lwz.ads.mapper.AdvertisementMapper;
import com.lwz.ads.mapper.PromoteRecordMapper;
import com.lwz.ads.mapper.entity.Advertisement;
import com.lwz.ads.mapper.entity.Channel;
import com.lwz.ads.mapper.entity.Company;
import com.lwz.ads.mapper.entity.PromoteRecord;
import com.lwz.ads.service.IPromoteRecordService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.util.UriComponents;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.web.util.UriUtils;

import java.nio.charset.StandardCharsets;

/**
 * <p>
 * 广告投放 服务实现类
 * </p>
 *
 * @author lwz
 * @since 2020-01-30
 */
@Slf4j
@Service
public class PromoteRecordServiceImpl extends ServiceImpl<PromoteRecordMapper, PromoteRecord> implements IPromoteRecordService {
    
    public static final String MOCK_TRACE_URL = "http://localhost/mock?oaid={oaid}&imei_md5={imei_md5}&ip={ip}&ua={ua}&callback={callback}";
    
    @Autowired
    private AdvertisementMapper advertisementMapper;
    
    @Autowired
    private ChannelServiceImpl channelService;
    
    @Autowired
    private CompanyServiceImpl companyService;

    @Value("${system.web.scheme:http}")
    private String scheme;

    @Value("${system.web.domain:localhost:9999}")
    private String domain;

    @Override
    public void doCreateClickUrl(PromoteRecord promoteRecord) {

        Advertisement ad = advertisementMapper.getById(promoteRecord.getAdId());
        Company company = companyService.getById(ad.getCompanyId());
        JSONObject companyJson = JSON.parseObject(company.getJsonData());
        Channel channel = channelService.getById(promoteRecord.getChannelId());
        JSONObject channelJson = JSON.parseObject(channel.getJsonData());

        if (companyJson != null && "quark".equals(companyJson.getString("type"))) {

            PromoteRecord to = new PromoteRecord();
            to.setTraceUrl("未支持");

            if (channelJson != null && "oppo".equals(channelJson.getString("type"))) {

                UriComponentsBuilder builder = UriComponentsBuilder.newInstance()
                        .scheme(scheme)
                        .host(domain)
                        .path("callback/oppo")
                        .queryParam("adId", promoteRecord.getAdId())
                        .queryParam("transformType", "ACTIVATE")
                        .queryParam("oaid", "__OAID__")
                        .queryParam("ip", "__IP__")
                        .queryParam("imei", "$im$")
                        .queryParam("pkg", "$pkg$")
                        .queryParam("ad_id", "$ad$")
                        ;

                String callbackUrl = UriUtils.encode(builder.build().toUriString(), StandardCharsets.UTF_8);
                callbackUrl = callbackUrl.replaceAll("%24", "\\$");

                to.setTraceUrl(ad.getTraceUrl().replace("{callback}", callbackUrl));
            }
            else if (channelJson != null && "kuai".equals(channelJson.getString("type"))) {

                UriComponentsBuilder builder = UriComponentsBuilder.newInstance()
                        .scheme(scheme)
                        .host(domain)
                        .path("callback/kuai")
                        .queryParam("adId", promoteRecord.getAdId())
                        .queryParam("transformType", "ACTIVATE")
                        .queryParam("oaid", "__OAID__")
                        .queryParam("ip", "__IP__")
                        .queryParam("callback", "__CALLBACK__")
                        ;

                String callbackUrl = UriUtils.encode(builder.build().toUriString(), StandardCharsets.UTF_8);

                to.setTraceUrl(ad.getTraceUrl().replace("{callback}", callbackUrl));
            }
            else if (channelJson != null && "xiaomi".equals(channelJson.getString("type"))) {

                UriComponentsBuilder builder = UriComponentsBuilder.newInstance()
                        .scheme(scheme)
                        .host(domain)
                        .path("callback/quark")
                        .queryParam("adId", promoteRecord.getAdId())
                        .queryParam("transformType", "ACTIVATE")
                        .queryParam("oaid", "__OAID__")
                        .queryParam("imei", "__IMEI__")
                        .queryParam("ip", "__IP__")
                        .queryParam("callback", "__CALLBACK__")
                        ;

                String callbackUrl = UriUtils.encode(builder.build().toUriString(), StandardCharsets.UTF_8);

                to.setTraceUrl(ad.getTraceUrl().replace("{callback}", callbackUrl));
            }
            else if (channelJson != null && "baidu".equals(channelJson.getString("type"))) {

                UriComponentsBuilder builder = UriComponentsBuilder.newInstance()
                        .scheme(scheme)
                        .host(domain)
                        .path("callback/baidu")
                        .queryParam("adId", promoteRecord.getAdId())
                        .queryParam("transformType", "ACTIVATE")
                        .queryParam("oaid", "__OAID__")
                        .queryParam("ip", "__IP__")
                        .queryParam("callback", "__CALLBACK_URL__")
                        ;

                String callbackUrl = UriUtils.encode(builder.build().toUriString(), StandardCharsets.UTF_8);

                to.setTraceUrl(ad.getTraceUrl().replace("{callback}", callbackUrl));
            }
            else if (channelJson != null && "juliang".equals(channelJson.getString("type"))) {

                UriComponentsBuilder builder = UriComponentsBuilder.newInstance()
                        .scheme(scheme)
                        .host(domain)
                        .path("callback/quark")
                        .queryParam("adId", promoteRecord.getAdId())
                        .queryParam("transformType", "ACTIVATE")
                        .queryParam("oaid", "__OAID__")
                        .queryParam("ip", "__IP__")
                        .queryParam("callback_param", "__CALLBACK_PARAM__")
                        ;

                String callbackUrl = UriUtils.encode(builder.build().toUriString(), StandardCharsets.UTF_8);

                to.setTraceUrl(ad.getTraceUrl().replace("{callback}", callbackUrl));
            }
            else if (channelJson != null && "qutoutiao".equals(channelJson.getString("type"))) {

                UriComponentsBuilder builder = UriComponentsBuilder.newInstance()
                        .scheme(scheme)
                        .host(domain)
                        .path("callback/quark")
                        .queryParam("adId", promoteRecord.getAdId())
                        .queryParam("transformType", "ACTIVATE")
                        .queryParam("oaid", "__OAID__")
                        .queryParam("ip", "__IP__")
                        .queryParam("callback", "__CALLBACK_URL__")
                        ;

                String callbackUrl = UriUtils.encode(builder.build().toUriString(), StandardCharsets.UTF_8);

                to.setTraceUrl(ad.getTraceUrl().replace("{callback}", callbackUrl));
            }

            to.setPromoteStatus(PromoteStatusEnum.RUNNING.getStatus());
            update().eq("id", promoteRecord.getId()).eq("promote_status", PromoteStatusEnum.CREATING.getStatus()).update(to);
            return;
        }

        UriComponentsBuilder clickUriBuilder = UriComponentsBuilder.newInstance()
                .scheme(scheme)
                .host(domain)
                .path("report")
                .queryParam("adId", promoteRecord.getAdId())
                // .queryParam("mediaId", promoteRecord.getChannelId())
                ;

        TraceTypeEnum adTraceType = TraceTypeEnum.valueOfType(ad.getTraceType());
        TraceTypeEnum promoteTraceType = TraceTypeEnum.valueOfType(promoteRecord.getTraceType());
        if (adTraceType == TraceTypeEnum.REDIRECT || promoteTraceType == TraceTypeEnum.REDIRECT) {
            clickUriBuilder.queryParam("type", TraceTypeEnum.REDIRECT.getType());
        }
        int type = channelJson != null && channelJson.containsKey("placeHolderType") ? channelJson.getIntValue("placeHolderType") : 1;
        
        PromoteRecord to = new PromoteRecord();
        
        if (canBuildTraceUrl(ad, channelJson)) {
            buildTraceUrl(ad, clickUriBuilder, type);
        }
        
        if (StringUtils.hasLength(ad.getRtaUrl())) {
            UriComponentsBuilder rtaUriBuilder = buildRtaUrl(promoteRecord, ad, type);
            to.setRtaUrl(rtaUriBuilder.build().toUriString());
        }
        
        if (companyJson != null && companyJson.containsKey("clickPost")) {
            buildFromBody(companyJson.getJSONObject("clickBody"), clickUriBuilder, type);
        }
        
        if (StringUtils.hasLength(ad.getExposeUrl())) {
            UriComponentsBuilder exposeUriBuilder = buildExposeUrl(promoteRecord, ad, channelJson, type);
            fillParam(channelJson, exposeUriBuilder);
            if (channelJson != null && "qq".equals(channelJson.getString("type"))) {
                exposeUriBuilder.replaceQueryParam("click_id").replaceQueryParam("click_time").replaceQueryParam("device_os_version");
            }
            if (channelJson == null || !"baidu".equals(channelJson.getString("type"))) {
                exposeUriBuilder.replaceQueryParam("callback");
            }
            to.setExposeUrl(exposeUriBuilder.build().toUriString());
        }
        
        fillParam(channelJson, clickUriBuilder);
        if (channelJson != null && "qq".equals(channelJson.getString("type"))) {
            clickUriBuilder.replaceQueryParam("impression_time");
        }
        
        String clickUri = clickUriBuilder.build().toUriString();
        
        to.setTraceUrl(clickUri);
        to.setPromoteStatus(PromoteStatusEnum.RUNNING.getStatus());
        // to.setEditor("system");
        // to.setEditTime(LocalDateTime.now());

        update().eq("id", promoteRecord.getId()).eq("promote_status", PromoteStatusEnum.CREATING.getStatus()).update(to);

        log.info("doCreateClickUrl success. adId:{} channelId:{} clickUri:{}", promoteRecord.getAdId(), promoteRecord.getChannelId(), clickUri);
    }
    
    private boolean canBuildTraceUrl(Advertisement ad, JSONObject channelJson) {
        if (channelJson != null && "huawei".equals(channelJson.getString("type"))) {
            // 华为是post
            return false;
        }
        if (channelJson != null && channelJson.containsKey("skipParam")) {
            return false;
        }
        if (StringUtils.isEmpty(ad.getTraceUrl())) {
            if (ad.getMockConvert() > 0 && ad.getMockType() >= 0) {
                ad.setTraceUrl(MOCK_TRACE_URL);
                return true;
            }
            return false;
        }
        try {
            UriComponentsBuilder.fromHttpUrl(ad.getTraceUrl());
        } catch (Exception e) {
            return false;
        }
        return true;
    }
    
    private static void fillParam(JSONObject channelJson, UriComponentsBuilder builder) {
        if (channelJson != null && channelJson.containsKey("clickParam")) {
            channelJson.getJSONObject("clickParam").forEach((key, value) -> {
                if (StringUtils.isEmpty(value)) {
                    builder.replaceQueryParam(key);
                } else {
                    builder.replaceQueryParam(key, value);
                }
            });
        }
    }
    
    private UriComponentsBuilder buildExposeUrl(PromoteRecord promoteRecord, Advertisement ad, JSONObject channelJson, int type) {
        UriComponentsBuilder exposeUriBuilder = UriComponentsBuilder.newInstance()
                .scheme(scheme)
                .host(domain)
                .path("expose")
                .queryParam("adId", promoteRecord.getAdId())
                // .queryParam("mediaId", promoteRecord.getChannelId())
                ;

        if (!canBuildTraceUrl(ad, channelJson)) {
            return exposeUriBuilder;
        }
        
        UriComponents exposeUri = UriComponentsBuilder.fromHttpUrl(ad.getExposeUrl()).build();
        exposeUri.getQueryParams().forEach((key, list) -> {
            if (!CollectionUtils.isEmpty(list)) {
                String value = list.get(0);
                if (StringUtils.hasLength(value) && Const.PARAM_PATTERN.matcher(value).matches()) {
                    
                    if (value.toLowerCase().contains(Const.IP)) {
                        exposeUriBuilder.replaceQueryParam(Const.IP, toPlaceHolder(Const.IP, type));
                    }
                    else if (value.toLowerCase().contains(Const.IDFA_MD5)) {
                        exposeUriBuilder.replaceQueryParam(Const.IDFA_MD5, toPlaceHolder(Const.IDFA_MD5, type));
                    }
                    else if (value.toLowerCase().contains(Const.IMEI_MD5)) {
                        exposeUriBuilder.replaceQueryParam(Const.IMEI_MD5, toPlaceHolder(Const.IMEI_MD5, type));
                    }
                    else if (value.toLowerCase().contains(Const.OAID_MD5)) {
                        exposeUriBuilder.replaceQueryParam(Const.OAID_MD5, toPlaceHolder(Const.OAID_MD5, type));
                    }
                    else if (value.toLowerCase().contains(Const.IDFA)) {
                        exposeUriBuilder.replaceQueryParam(Const.IDFA, toPlaceHolder(Const.IDFA, type));
                    }
                    else if (value.toLowerCase().contains(Const.IMEI)) {
                        exposeUriBuilder.replaceQueryParam(Const.IMEI, toPlaceHolder(Const.IMEI, type));
                    }
                    else if (value.toLowerCase().contains(Const.OAID)) {
                        exposeUriBuilder.replaceQueryParam(Const.OAID, toPlaceHolder(Const.OAID, type));
                    }
                    else if (value.toLowerCase().contains(Const.ANDROID_ID_MD5)) {
                        exposeUriBuilder.replaceQueryParam(Const.ANDROID_ID_MD5, toPlaceHolder(Const.ANDROID_ID_MD5, type));
                    }
                    else if (value.toLowerCase().contains(Const.ANDROID_ID)) {
                        exposeUriBuilder.replaceQueryParam(Const.ANDROID_ID, toPlaceHolder(Const.ANDROID_ID, type));
                    }
                    else if (value.toLowerCase().contains(Const.UA)) {
                        exposeUriBuilder.replaceQueryParam(Const.UA, toPlaceHolder(Const.UA, type));
                    }
                    else if (value.toLowerCase().contains(Const.MAC)) {
                        exposeUriBuilder.replaceQueryParam(Const.MAC, toPlaceHolder(Const.MAC, type));
                    }
                    else if (value.toLowerCase().contains(Const.TS)
                            || value.toLowerCase().contains(Const.TMS)
                            || value.toLowerCase().contains(Const.DT)
                            || value.toLowerCase().contains(Const.CLICK_ID)
                            || value.toLowerCase().contains(Const.SIGN)
                            || value.toLowerCase().contains(Const.EXPOSE_URL)
                            || value.toLowerCase().contains(Const.UUID)
                    ) {
                        // skip
                    } else {
                        exposeUriBuilder.replaceQueryParam(key, toPlaceHolder(value.substring(1, value.length() - 1), type));
                    }
                }
            }
        });
        
        return exposeUriBuilder;
    }
    
    private static void buildFromBody(JSONObject bodyJson, UriComponentsBuilder clickUriBuilder, int type) {
        if (bodyJson != null) {
            bodyJson.forEach((key, obj) -> {
                String value = String.valueOf(obj).toLowerCase();
                if (StringUtils.hasLength(value) && Const.PARAM_PATTERN.matcher(value).matches()) {
                    
                    if (value.contains(Const.CALLBACK)) {
                        clickUriBuilder.replaceQueryParam(Const.CALLBACK, toPlaceHolder(Const.CALLBACK, type));
                    }
                    else if (value.contains(Const.IP)) {
                        clickUriBuilder.replaceQueryParam(Const.IP, toPlaceHolder(Const.IP, type));
                    }
                    else if (value.contains(Const.IDFA_MD5)) {
                        clickUriBuilder.replaceQueryParam(Const.IDFA_MD5, toPlaceHolder(Const.IDFA_MD5, type));
                    }
                    else if (value.contains(Const.IMEI_MD5)) {
                        clickUriBuilder.replaceQueryParam(Const.IMEI_MD5, toPlaceHolder(Const.IMEI_MD5, type));
                    }
                    else if (value.contains(Const.OAID_MD5)) {
                        clickUriBuilder.replaceQueryParam(Const.OAID_MD5, toPlaceHolder(Const.OAID_MD5, type));
                    }
                    else if (value.contains(Const.IDFA)) {
                        clickUriBuilder.replaceQueryParam(Const.IDFA, toPlaceHolder(Const.IDFA, type));
                    }
                    else if (value.contains(Const.IMEI)) {
                        clickUriBuilder.replaceQueryParam(Const.IMEI, toPlaceHolder(Const.IMEI, type));
                    }
                    else if (value.contains(Const.OAID)) {
                        clickUriBuilder.replaceQueryParam(Const.OAID, toPlaceHolder(Const.OAID, type));
                    }
                    else if (value.contains(Const.ANDROID_ID_MD5)) {
                        clickUriBuilder.replaceQueryParam(Const.ANDROID_ID_MD5, toPlaceHolder(Const.ANDROID_ID_MD5, type));
                    }
                    else if (value.contains(Const.ANDROID_ID)) {
                        clickUriBuilder.replaceQueryParam(Const.ANDROID_ID, toPlaceHolder(Const.ANDROID_ID, type));
                    }
                    else if (value.contains(Const.UA)) {
                        clickUriBuilder.replaceQueryParam(Const.UA, toPlaceHolder(Const.UA, type));
                    }
                    else if (value.contains(Const.MAC)) {
                        clickUriBuilder.replaceQueryParam(Const.MAC, toPlaceHolder(Const.MAC, type));
                    }
                    else if (value.toLowerCase().contains(Const.DT)
                            ||value.toLowerCase().contains(Const.TS)
                            || value.toLowerCase().contains(Const.TMS)
                            || value.toLowerCase().contains(Const.SIGN)
                            || value.toLowerCase().contains(Const.CLICK_ID)
                            || value.toLowerCase().contains(Const.RTA)
                            || value.toLowerCase().contains(Const.REQ_ID)
                            || value.toLowerCase().contains(Const.UUID)
                    ) {
                        //skip
                    }
                    else {
                        clickUriBuilder.replaceQueryParam(key, toPlaceHolder(obj.toString().substring(1, value.length() - 1), type));
                    }
                }
            });
        }
    }
    
    private UriComponentsBuilder buildRtaUrl(PromoteRecord promoteRecord, Advertisement ad, int type) {
        UriComponentsBuilder rtaUriBuilder = UriComponentsBuilder.newInstance()
                .scheme(scheme)
                .host(domain)
                .path("rta")
                .queryParam("adId", promoteRecord.getAdId())
                // .queryParam("mediaId", promoteRecord.getChannelId())
                ;
        
        UriComponents rtaUri = UriComponentsBuilder.fromHttpUrl(ad.getRtaUrl()).build();
        rtaUri.getQueryParams().forEach((key, list) -> {
            if (!CollectionUtils.isEmpty(list)) {
                String value = list.get(0);
                if (StringUtils.hasLength(value) && Const.PARAM_PATTERN.matcher(value).matches()) {
                    
                    if (value.toLowerCase().contains(Const.IP)) {
                        rtaUriBuilder.replaceQueryParam(Const.IP, toPlaceHolder(Const.IP, type));
                    }
                    else if (value.toLowerCase().contains(Const.IDFA_MD5)) {
                        rtaUriBuilder.replaceQueryParam(Const.IDFA_MD5, toPlaceHolder(Const.IDFA_MD5, type));
                    }
                    else if (value.toLowerCase().contains(Const.IMEI_MD5)) {
                        rtaUriBuilder.replaceQueryParam(Const.IMEI_MD5, toPlaceHolder(Const.IMEI_MD5, type));
                    }
                    else if (value.toLowerCase().contains(Const.OAID_MD5)) {
                        rtaUriBuilder.replaceQueryParam(Const.OAID_MD5, toPlaceHolder(Const.OAID_MD5, type));
                    }
                    else if (value.toLowerCase().contains(Const.IDFA)) {
                        rtaUriBuilder.replaceQueryParam(Const.IDFA, toPlaceHolder(Const.IDFA, type));
                    }
                    else if (value.toLowerCase().contains(Const.IMEI)) {
                        rtaUriBuilder.replaceQueryParam(Const.IMEI, toPlaceHolder(Const.IMEI, type));
                    }
                    else if (value.toLowerCase().contains(Const.OAID)) {
                        rtaUriBuilder.replaceQueryParam(Const.OAID, toPlaceHolder(Const.OAID, type));
                    }
                    else if (value.toLowerCase().contains(Const.ANDROID_ID_MD5)) {
                        rtaUriBuilder.replaceQueryParam(Const.ANDROID_ID_MD5, toPlaceHolder(Const.ANDROID_ID_MD5, type));
                    }
                    else if (value.toLowerCase().contains(Const.ANDROID_ID)) {
                        rtaUriBuilder.replaceQueryParam(Const.ANDROID_ID, toPlaceHolder(Const.ANDROID_ID, type));
                    }
                    else if (value.toLowerCase().contains(Const.UA)) {
                        rtaUriBuilder.replaceQueryParam(Const.UA, toPlaceHolder(Const.UA, type));
                    }
                    else if (value.toLowerCase().contains(Const.MAC)) {
                        rtaUriBuilder.replaceQueryParam(Const.MAC, toPlaceHolder(Const.MAC, type));
                    }
                    else if (value.toLowerCase().contains(Const.TS)
                            || value.toLowerCase().contains(Const.TMS)
                            || value.toLowerCase().contains(Const.DT)
                            || value.toLowerCase().contains(Const.CLICK_ID)
                            || value.toLowerCase().contains(Const.SIGN)
                            || value.toLowerCase().contains(Const.UUID)
                            || value.toLowerCase().contains(Const.REQ_ID)
                    ) {
                        // skip
                    } else {
                        rtaUriBuilder.replaceQueryParam(key, toPlaceHolder(value.substring(1, value.length() - 1), type));
                    }
                    
                }
            }
        });
        return rtaUriBuilder;
    }
    
    private static void buildTraceUrl(Advertisement ad, UriComponentsBuilder clickUriBuilder, int type) {
        UriComponents adUri = UriComponentsBuilder.fromHttpUrl(ad.getTraceUrl()).build();
        adUri.getQueryParams().forEach((key, list) -> {
            if (!CollectionUtils.isEmpty(list)) {
                String value = list.get(0);
                if (StringUtils.hasLength(value) && Const.PARAM_PATTERN.matcher(value).matches()) {

                    if (value.toLowerCase().contains(Const.CALLBACK)) {
                        clickUriBuilder.replaceQueryParam(Const.CALLBACK, toPlaceHolder(Const.CALLBACK, type));
                    }
                    else if (value.toLowerCase().contains(Const.IP)) {
                        clickUriBuilder.replaceQueryParam(Const.IP, toPlaceHolder(Const.IP, type));
                    }
                    else if (value.toLowerCase().contains(Const.IDFA_MD5)) {
                        clickUriBuilder.replaceQueryParam(Const.IDFA_MD5, toPlaceHolder(Const.IDFA_MD5, type));
                    }
                    else if (value.toLowerCase().contains(Const.IMEI_MD5)) {
                        clickUriBuilder.replaceQueryParam(Const.IMEI_MD5, toPlaceHolder(Const.IMEI_MD5, type));
                    }
                    else if (value.toLowerCase().contains(Const.OAID_MD5)) {
                        clickUriBuilder.replaceQueryParam(Const.OAID_MD5, toPlaceHolder(Const.OAID_MD5, type));
                    }
                    else if (value.toLowerCase().contains(Const.IDFA)) {
                        clickUriBuilder.replaceQueryParam(Const.IDFA, toPlaceHolder(Const.IDFA, type));
                    }
                    else if (value.toLowerCase().contains(Const.IMEI)) {
                        clickUriBuilder.replaceQueryParam(Const.IMEI, toPlaceHolder(Const.IMEI, type));
                    }
                    else if (value.toLowerCase().contains(Const.OAID)) {
                        clickUriBuilder.replaceQueryParam(Const.OAID, toPlaceHolder(Const.OAID, type));
                    }
                    else if (value.toLowerCase().contains(Const.ANDROID_ID_MD5)) {
                        clickUriBuilder.replaceQueryParam(Const.ANDROID_ID_MD5, toPlaceHolder(Const.ANDROID_ID_MD5, type));
                    }
                    else if (value.toLowerCase().contains(Const.ANDROID_ID)) {
                        clickUriBuilder.replaceQueryParam(Const.ANDROID_ID, toPlaceHolder(Const.ANDROID_ID, type));
                    }
                    else if (value.toLowerCase().contains(Const.UA)) {
                        clickUriBuilder.replaceQueryParam(Const.UA, toPlaceHolder(Const.UA, type));
                    }
                    else if (value.toLowerCase().contains(Const.MAC)) {
                        clickUriBuilder.replaceQueryParam(Const.MAC, toPlaceHolder(Const.MAC, type));
                    }
                    else if (value.toLowerCase().contains(Const.DT)
                            ||value.toLowerCase().contains(Const.TS)
                            || value.toLowerCase().contains(Const.TMS)
                            || value.toLowerCase().contains(Const.SIGN)
                            || value.toLowerCase().contains(Const.CLICK_ID)
                            || value.toLowerCase().contains(Const.RTA)
                            || value.toLowerCase().contains(Const.REQ_ID)
                            || value.toLowerCase().contains(Const.UUID)
                            || value.toLowerCase().contains(Const.CLICK_URL)
                            || value.toLowerCase().contains(Const.ADS_ID)
                    ) {
                        //skip
                    }
                    else {
                        clickUriBuilder.replaceQueryParam(key, toPlaceHolder(value.substring(1, value.length() - 1), type));
                    }

                }
            }
        });
    }
    
    private static String toPlaceHolder(String key, int type) {
        if (type == 1) {
            return String.format("__%s__", key.toUpperCase());
        }
        if (type == 2) {
            return String.format("_%s_", key.toUpperCase());
        }
        if (type == 3) {
            return String.format("$%s$", key);
        }
        if (type == 4) {
            return String.format("{%s}", key.toUpperCase());
        }
        return String.format("{%s}", key);
    }
    
}
