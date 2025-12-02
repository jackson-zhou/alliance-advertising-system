package com.lwz.ads.bean.admin;

import lombok.Data;

import java.util.List;

/**
 * @author liweizhou 2024/8/29
 */
@Data
public class ClickStatResp {

    private Integer duration;

    private List<ClickCount> clickCounts;

    private List<ClickTime> clickTimes;

    private List<ClickDelay> clickDelays;

    private List<ClickSuccess> clickSuccess;

    private List<ClickLimit> clickLimits;

    private List<TopClickAd> topClickAds;

    private List<TopLimitAd> topLimitAds;

}
