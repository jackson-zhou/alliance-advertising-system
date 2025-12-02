package com.lwz.ads.bean.admin;

import lombok.Data;

import java.util.List;

/**
 * @author liweizhou 2024/6/21
 */
@Data
public class ConvertStatResp {

    // 时间列
    private List<String> timelines;
    
    // 广告数据行
    private List<ChartDataList> adDataList;
    
    // 渠道数据行
    private List<ChartDataList> channelDataList;

}
