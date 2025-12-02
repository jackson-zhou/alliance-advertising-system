package com.lwz.ads.bean.admin;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.util.Date;

/**
 * @author liweizhou 2024/4/22
 */
@Data
public class DateChartVo {
    
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date adDate;
    
    private Long clickCount;
    
    private Long convertCount;
    
    private Double convertRate;
    
}
