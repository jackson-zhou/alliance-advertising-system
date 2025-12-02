package com.lwz.ads.mapper.entity;

import lombok.Data;

import java.util.Date;

/**
 * @author liweizhou 2025/2/18
 */
@Data
public class HonorAccount {

    private Integer id;

    /**
     * 账户ID
     */
    private Long accountId;

    /**
     * 账户名
     */
    private String accountName;

    /**
     * 录入时间
     */
    private Date createTime;

    /**
     * 操作时间
     */
    private Date updateTime;

    /**
     * 状态 0.录入 1.暂停中 2.已暂停 3.启动中 4.已启动
     */
    private Integer status;

    /**
     * 现金余额
     */
    private Double cashBalance;

    /**
     * 返货金余额
     */
    private Double rebateBalance;

    /**
     * 充值金额
     */
    private Double waitRecharge;

    /**
     * 充值时间
     */
    private Date rechargeTime;

    /**
     * 充值状态 0.未充值 1.充值中 2.充值成功 3.未暂停3小时 4.转入失败 5.转出失败
     */
    private Integer rechargeStatus;

    /**
     * 总计充值
     */
    private Double totalRecharge;

    /**
     * 广告出价
     */
    private Double adPrice;

    /**
     * 出价状态 0.未设置 1.设置中 2.设置成功 3.设置失败
     */
    private Integer priceStatus;

}
