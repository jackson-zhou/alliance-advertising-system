package com.lwz.ads.bean.admin;

import lombok.Data;

/**
 * @author liweizhou 2024/4/22
 */
@Data
public class ChannelChartVo {

    private Long channelId;
    
    private Long convertCount;
    
    private Double profit;
    
    public Double getProfit() {
        return profit == null ? 0D : profit;
    }

}
