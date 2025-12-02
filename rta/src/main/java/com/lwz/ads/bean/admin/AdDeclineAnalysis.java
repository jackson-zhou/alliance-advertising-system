package com.lwz.ads.bean.admin;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.util.Date;

/**
 * 广告下跌分析数据
 * @author liweizhou 2025-01-10
 */
@Data
@ColumnWidth(10)
public class AdDeclineAnalysis {
    
    @ExcelProperty("广告ID")
    private Long adId;
    
    @ExcelProperty("广告名")
    @ColumnWidth(20)
    private String adName;
    
    @ExcelProperty("广告主ID")
    private Long companyId;
    
    @ExcelProperty("媒体ID")
    private Long channelId;
    
    @ExcelProperty("媒体名")
    @ColumnWidth(15)
    private String channelName;
    
    // 前期数据
    @ExcelProperty("前期点击数")
    private Long beforeClickSum;
    
    @ExcelProperty("前期转化数")
    private Long beforeConvertSum;
    
    @ExcelProperty("前期转化率")
    private Double beforeConvertRate;
    
    // 后期数据
    @ExcelProperty("后期点击数")
    private Long afterClickSum;
    
    @ExcelProperty("后期转化数")
    private Long afterConvertSum;
    
    @ExcelProperty("后期转化率")
    private Double afterConvertRate;
    
    // 变化数据
    @ExcelProperty("点击数变化")
    private Long clickChange;
    
    @ExcelProperty("转化数变化")
    private Long convertChange;
    
    @ExcelProperty("转化率变化")
    private Double convertRateChange;
    
    // 变化百分比
    @ExcelProperty("点击数变化率")
    private Double clickChangeRate;
    
    @ExcelProperty("转化数变化率")
    private Double convertChangeRate;
    
    @ExcelProperty("转化率变化率")
    private Double convertRateChangeRate;
    
    // 综合评分
    @ExcelProperty("下跌评分")
    private Double declineScore;
    
    @ExcelProperty("数据质量")
    private String dataQuality;
    
    @ExcelProperty("更新时间")
    @ColumnWidth(20)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;
    
}
