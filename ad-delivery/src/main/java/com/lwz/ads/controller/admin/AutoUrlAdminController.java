package com.lwz.ads.controller.admin;

import com.lwz.ads.bean.Response;
import com.lwz.ads.constant.Const;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponents;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author liweizhou 2024/9/5
 */
@RequestMapping("/admin/api")
@RestController
@Slf4j
public class AutoUrlAdminController {
    
    public static final Pattern PLACEHOLDER_1 = Pattern.compile("^\\{(.+)}$");
    
    public static final Pattern PLACEHOLDER_2 = Pattern.compile("^__(.+)__$");
    
    public static final Pattern PLACEHOLDER_3 = Pattern.compile("^_(.+)_$");
    
    
    @RequestMapping("autoUrl")
    public Response<String> autoUrl(String url){
        try {
            url = StringUtils.trimAllWhitespace(url);
            UriComponentsBuilder builder = UriComponentsBuilder.fromHttpUrl(url);
            UriComponents uri = builder.build();
            uri.getQueryParams().forEach((key, list) -> {
                if (CollectionUtils.isEmpty(list) || list.get(0) == null || StringUtils.isEmpty(list.get(0))) {
                    builder.replaceQueryParam(key);
                } else {
                    String value = list.get(0);
                    String placeholder = fetchPlaceholder(value);
                    if (StringUtils.hasLength(placeholder)) {
                        if (placeholder.contains(Const.CALLBACK) || placeholder.contains("feedback")) {
                            builder.replaceQueryParam(key, toPlaceholder(Const.CALLBACK));
                        } else if (placeholder.contains(Const.IP)) {
                            builder.replaceQueryParam(key, toPlaceholder(Const.IP));
                        } else if (placeholder.contains("osver")) {
                            builder.replaceQueryParam(key, toPlaceholder("os_version"));
                        } else if (placeholder.contains(Const.UA) || placeholder.contains("agent")) {
                            if(!"language".equals(placeholder)) {
                                builder.replaceQueryParam(key, toPlaceholder(Const.UA));
                            }
                        } else if (placeholder.contains(Const.MAC)) {
                            builder.replaceQueryParam(key, toPlaceholder(Const.MAC));
                        } else if (placeholder.contains("idfa") && (placeholder.contains("md5") || placeholder.contains("sum"))) {
                            builder.replaceQueryParam(key, toPlaceholder(Const.IDFA_MD5));
                        } else if (placeholder.contains("imei") && (placeholder.contains("md5") || placeholder.contains("sum"))) {
                            builder.replaceQueryParam(key, toPlaceholder(Const.IMEI_MD5));
                        } else if (placeholder.contains("oaid") && (placeholder.contains("md5") || placeholder.contains("sum"))) {
                            builder.replaceQueryParam(key, toPlaceholder(Const.OAID_MD5));
                        } else if (placeholder.contains(Const.IDFA)) {
                            builder.replaceQueryParam(key, toPlaceholder(Const.IDFA));
                        } else if (placeholder.contains(Const.IMEI)) {
                            builder.replaceQueryParam(key, toPlaceholder(Const.IMEI));
                        } else if (placeholder.contains(Const.OAID)) {
                            builder.replaceQueryParam(key, toPlaceholder(Const.OAID));
                        } else if (placeholder.contains("android") && (placeholder.contains("md5") || placeholder.contains("sum"))) {
                            builder.replaceQueryParam(key, toPlaceholder(Const.ANDROID_ID_MD5));
                        } else if (placeholder.contains("android")) {
                            builder.replaceQueryParam(key, toPlaceholder(Const.ANDROID_ID));
                        } else if (placeholder.contains(Const.TS)) {
                            builder.replaceQueryParam(key, toPlaceholder(Const.TS));
                        } else if (placeholder.contains("os") && placeholder.contains("ver")) {
                            builder.replaceQueryParam(key, "os_version");
                        } else if (placeholder.contains(Const.OS)) {
                            if ("apicpa.allmobi.cn".equals(uri.getHost())) {
                                builder.replaceQueryParam(key, "android");
                            } else if ("www.wyjianzhan.com".equals(uri.getHost())) {
                                builder.replaceQueryParam(key, "android");
                            } else {
                                builder.replaceQueryParam(key, toPlaceholder(Const.OS));
                            }
                        } else if (placeholder.contains("timestamp") || placeholder.contains("tms")) {
                            builder.replaceQueryParam(key, toPlaceholder(Const.TMS));
                        } else if (placeholder.replace("_","").contains("reqid")
                                || placeholder.replace("_","").contains("requestid")
                                || placeholder.replace("_","").contains("uniqueid")
                                || placeholder.replace("_","").contains("uniqid")
                                || placeholder.replace("_","").contains("impid")
                                || placeholder.replace("_","").contains("clickid")) {
                            builder.replaceQueryParam(key, toPlaceholder(Const.CLICK_ID));
                        } else if (placeholder.equals("did")) {
                            builder.replaceQueryParam(key, "请修改");
                        } else {
                            builder.replaceQueryParam(key, toPlaceholder(placeholder));
                        }
                    } else {
                        builder.replaceQueryParam(key, value);
                    }
                }
            });
            return Response.success(builder.build().toUriString());
        } catch (Exception e) {
            log.info("autoUrl url:{} err:{}", url , e.getMessage());
            return Response.success("请输入正确的http链接");
        }
    }
    
    private String toPlaceholder(String value) {
        return "{"+value.toLowerCase()+"}";
    }
    
    private String fetchPlaceholder(String value) {
        Matcher matcher1 = PLACEHOLDER_1.matcher(value);
        if (matcher1.matches()) {
            return matcher1.group(1).toLowerCase();
        }
        Matcher matcher2 = PLACEHOLDER_2.matcher(value);
        if (matcher2.matches()) {
            return matcher2.group(1).toLowerCase();
        }
        Matcher matcher3 = PLACEHOLDER_3.matcher(value);
        if (matcher3.matches()) {
            return matcher3.group(1).toLowerCase();
        }
        return null;
    }
    
}
