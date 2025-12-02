package com.lwz.ads.bean.admin;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * @author liweizhou 2024/10/17
 */
@Data
public class RtaChartVo {
    
    @JsonFormat(pattern = "HH:mm")
    private LocalDateTime statTime;
    
    private Integer rtaCount;
    
    private Integer reqCount;
    
    private Integer successCount;
    
    private Long reqCost;
    
    private Double successRate;

    private Double errorRate;

    private Double cacheRate;
    
}
