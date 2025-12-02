package com.lwz.ads.bean.admin;

import lombok.Data;

import java.util.List;

/**
 * @author liweizhou 2024/6/21
 */
@Data
public class ChartDataList {
    
    private String rowKey;
    
    private List<Long> dataList;
    
}
