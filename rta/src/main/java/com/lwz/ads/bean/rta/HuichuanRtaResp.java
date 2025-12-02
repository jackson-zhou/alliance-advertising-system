package com.lwz.ads.bean.rta;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * 超级汇川信息流RTA响应
 * @author jackson.zhou 2025/10/10
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class HuichuanRtaResp {

    /**
     * 状态码，0 表示成功，其他失败
     */
    private Integer code;

    /**
     * 是否参竞。0 表示不参竞，1 表示参竞，2 表示中立，中立默认按参竞处理
     */
    private Integer bidding;

    /**
     * 需要参竞的投放账号或策略信息，全部账号都参竞则可以不传，部分账号或策略方式参竞则为必填
     */
    private List<Ad> ads;

    /**
     * 创建成功响应（参竞）
     */
    public static HuichuanRtaResp success() {
        return new HuichuanRtaResp(0, 1, null);
    }

    /**
     * 创建成功响应（参竞），带广告信息
     */
    public static HuichuanRtaResp success(List<Ad> ads) {
        return new HuichuanRtaResp(0, 1, ads);
    }

    /**
     * 创建不参竞响应
     */
    public static HuichuanRtaResp notBidding() {
        return new HuichuanRtaResp(0, 0, null);
    }

    /**
     * 创建失败响应
     */
    public static HuichuanRtaResp fail() {
        return new HuichuanRtaResp(1, 0, null);
    }

    /**
     * 添加广告信息
     */
    public void addAd(Ad ad) {
        if (this.ads == null) {
            this.ads = new ArrayList<>();
        }
        this.ads.add(ad);
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Ad {
        /**
         * 参竞投放策略id
         */
        private Integer advertisingType;

        /**
         * 参竞账户
         */
        private Integer accountid;

        /**
         * 参竞计划
         */
        private Integer campaignid;

        /**
         * 参竞创意
         */
        private Integer creativeid;

        /**
         * 参竞商品 tag，单个设备不超过10个商品标签
         */
        private String pdtag;

        /**
         * 参竞商品 id，单个设备不超过500个商品
         */
        private Long pdid;

        /**
         * 出价系数，下限为0.5，上限为10，支持小数点后两位
         */
        private Double biddingRatio;

        /**
         * 创建基于投放策略id的广告
         */
        public static Ad ofAdvertisingType(Integer advertisingType) {
            Ad ad = new Ad();
            ad.setAdvertisingType(advertisingType);
            return ad;
        }

        /**
         * 创建基于投放策略id和出价系数的广告
         */
        public static Ad ofAdvertisingType(Integer advertisingType, Double biddingRatio) {
            Ad ad = new Ad();
            ad.setAdvertisingType(advertisingType);
            ad.setBiddingRatio(biddingRatio);
            return ad;
        }

        /**
         * 创建基于账户id的广告
         */
        public static Ad ofAccountId(Integer accountid) {
            Ad ad = new Ad();
            ad.setAccountid(accountid);
            return ad;
        }
    }

}

