package com.lwz.ads.bean.rta;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;

/**
 * 超级汇川信息流RTA请求
 * @author jackson.zhou 2025/10/10
 */
@Data
public class HuichuanRtaReq {

    /**
     * 请求ID全局唯一
     */
    @JsonProperty("request_id")
    private String requestId;

    /**
     * 流量渠道标识，2=搜索，无channel_id字段为信息流或其他场景
     */
    @JsonProperty("channel_id")
    private String channelId;

    /**
     * 设备类型，0=unknown，1=android，2=ios
     */
    @JsonProperty("platform_type")
    private String platformType;

    /**
     * oaid原值
     */
    @JsonProperty("oaid")
    private String oaid;

    /**
     * oaid原值的md5转小写
     */
    @JsonProperty("oaid_md5")
    private String oaidMd5;

    /**
     * imei原值的md5转小写
     */
    @JsonProperty("imei_md5")
    private String imeiMd5;

    /**
     * idfa原值的md5转小写
     */
    @JsonProperty("idfa_md5")
    private String idfaMd5;

    /**
     * json body串，version/caid原值，会包含1-2个版本
     */
    @JsonProperty("caid")
    private List<CaidInfo> caid;

    /**
     * 阿里集团内部客户使用，aaid原值
     */
    @JsonProperty("aaid")
    private String aaid;

    /**
     * 扩展参数
     */
    private String rtaid;

    @Data
    public static class CaidInfo {
        private String version;
        private String caid;
    }

}

