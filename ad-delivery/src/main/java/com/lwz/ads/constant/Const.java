package com.lwz.ads.constant;

import java.util.regex.Pattern;

/**
 * @author liweizhou 2020/2/1
 */
public class Const {

    public static final String CALLBACK = "callback";

    public static final String IP = "ip";

    public static final String MAC = "mac";

    public static final String IDFA = "idfa";

    public static final String IMEI = "imei";

    public static final String OAID = "oaid";
    
    public static final String IDFA_MD5 = "idfa_md5";
    
    public static final String IMEI_MD5 = "imei_md5";
    
    public static final String OAID_MD5 = "oaid_md5";
    
    public static final String ANDROID_ID = "android_id";
    
    public static final String ANDROID_ID_MD5 = "android_id_md5";
    
    public static final String UA = "ua";

    public static final String SIGN = "sign";

    public static final String CLICK_ID = "click_id";

    public static final String DT = "dt";

    public static final String TS = "ts";

    public static final String TMS = "tms";

    public static final String URL = "url";

    public static final String RTA = "rta";
    
    public static final String UUID = "uuid";
    
    public static final String REQ_ID = "req_id";

    public static final String CAID = "caid";

    public static final String CLICK_URL = "click_url";

    public static final String EXPOSE_URL = "expose_url";

    public static final String OS = "os";

    public static final String ADS_ID  = "ads_id";
    
    /**
     * like {callback}
     */
    public static final Pattern PARAM_PATTERN = Pattern.compile("^\\{.+}$");

    /**
     * redis-value click_day_limit_yyyyMMdd:pid
     */
    public static final String CLICK_DAY_LIMIT_KEY = "click_day_limit_%s:%s";

    public static final String CLICK_MINUTE_LIMIT_KEY = "click_minute_limit_%s:%s";

    public static final String CLICK_HOUR_LIMIT_KEY = "click_hour_limit_%s:%s";

    /**
     * redis-value convert_day_limit_yyyyMMdd:pid
     */
    public static final String CONVERT_DAY_LIMIT_KEY = "convert_day_limit_%s:%s";

    /**
     * redis-value click_day_limit_yyyyMMdd:pid
     */
    public static final String AD_CLICK_DAY_LIMIT_KEY = "ad_click_day_limit_%s:%s";

    /**
     * redis-value convert_day_limit_yyyyMMdd:pid
     */
    public static final String AD_CONVERT_DAY_LIMIT_KEY = "ad_convert_day_limit_%s:%s";

    /**
     * redis-hash click_day_amount_yyyyMMdd {pid: amount}
     */
    public static final String CLICK_DAY_AMOUNT = "click_day_amount_%s";

    /**
     * redis-set click_day_actual_amount_yyyyMMdd:pid (ip+mac.hash)
     */
    public static final String CLICK_DAY_ACTUAL_AMOUNT = "click_day_actual_amount_%s:%s";

    /**
     * redis-hash convert_day_amount_yyyyMMdd {pid: amount}
     */
    public static final String CONVERT_DAY_AMOUNT = "convert_day_amount_%s";

    /**
     * redis-hash convert_day_actual_amount_yyyyMMdd {pid: amount}
     */
    public static final String CONVERT_DAY_ACTUAL_AMOUNT = "convert_day_actual_amount_%s";

    /**
     * redis-hash click_socket_time_out_minute_minute {companyId: count}
     */
    public static final String CLICK_SOCKET_TIME_OUT = "click_socket_time_out_%s";

    /**
     * redis-hash click_cost_total_stat_yyyyMMdd 不过期, 点击耗时监控
     */
    public static final String CLICK_COST_TOTAL_STAT = "click_cost_total_stat_%s";

    /**
     * redis-hash convert_type_1_yyyyMMdd {pid: amount}
     */
    public static final String CONVERT_TYPE_DAY_AMOUNT = "convert_type_%d_%s";
    
    /**
     * redis-hash convert_type_actual_1_yyyyMMdd {pid: amount}
     */
    public static final String CONVERT_TYPE_ACTUAL_DAY_AMOUNT = "convert_type_actual_%d_%s";
    
    public static final String EXPOSE_DAY_COUNT = "expose_count:%s";
    
    public static final String RTA_QPS = "rta_qps:%s:%s";
    
    /**
     * redis-value click_count:pid:minute
     */
    public static final String CLICK_COUNT_MINUTE = "click_count:%s:%s:%s";
    
    public static final String CLICK_MAC_DISTINCT = "click_mac:%s:%s";

    public static final String CLICK_MAC_COMPANY_DISTINCT = "mac:%s:%s";

    public static final String WECHAT_ROBOT_URL = "wechat_robot_url";

    public static final String DING_ROBOT_URL = "ding_robot_url";

    public static final String WECHAT_ROBOT_URL_DEF = "";

    public static final String DING_ROBOT_URL_DEF = "https://oapi.dingtalk.com/robot/send?access_token=f43d5c0d4d3711c474a16583f4cd3e5b26d03485cea6e7eec6cccee1fc15d676";

}
