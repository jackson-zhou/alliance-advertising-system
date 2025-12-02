package com.lwz.ads.bean.rta;

import lombok.Data;

import java.util.List;

/**
 * 网易云音乐RTA请求
 */
@Data
public class WangYiYunYinYueRtaReq {

    /**
     * 请求唯一id
     */
    private String req_id;

    /**
     * 对接计划id列表
     */
    private List<String> rta_plan_ids;

    /**
     * 用户设备信息
     */
    private Device device;

    @Data
    public static class Device {
        /**
         * imei的md5加密串，对IMEI原值转小写后进行MD5加密
         */
        private String imei_md5;

        /**
         * oaid的md5加密串，对OAID原值直接MD5加密
         */
        private String oaid_md5;

        /**
         * Idfa的md5加密串，对IDFA原值转大写后进行MD5加密
         */
        private String idfa_md5;

        /**
         * 当前版本CAID原值
         */
        private String caid;

        /**
         * 当前CAID版本号
         */
        private String caid_version;

        /**
         * 上一版本CAID原值
         */
        private String pre_caid;

        /**
         * 上一版本CAID版本号
         */
        private String pre_caid_version;

        /**
         * OAID的原值
         */
        private String oaid;

        /**
         * IDFA的原值
         */
        private String idfa;
    }
}
