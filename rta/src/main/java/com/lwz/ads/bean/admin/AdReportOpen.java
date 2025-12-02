package com.lwz.ads.bean.admin;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.util.Date;

/**
 * @author liweizhou 2024/3/4
 */
@Data
@ColumnWidth(10)
public class AdReportOpen {
    
    @ExcelProperty("ID")
    private Long id;
    
    @ExcelProperty("广告主")
    private Long companyId;
    
    @ExcelProperty("日期")
    @ColumnWidth(15)
    @DateTimeFormat("yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date adDate;
    
    @ExcelProperty("广告ID")
    private Long adId;
    
    @ExcelProperty("广告名")
    @ColumnWidth(20)
    private String adName;
    
    @ExcelProperty("媒体ID")
    private Long channelId;
    
    @ExcelProperty("媒体名")
    @ColumnWidth(20)
    private String channelName;
    
    @ExcelProperty("点击")
    @ColumnWidth(15)
    private Long clickSum;
    
    @ExcelProperty("去重点击")
    @ColumnWidth(15)
    private Long deduplicateClickSum;
    
    @ExcelProperty("转化")
    private Long convertSum;
    
    @ExcelProperty("激活")
    private Long convertActivate;
    
    @ExcelProperty("注册")
    private Long convertRegister;
    
    @ExcelProperty("次留")
    private Long convertDay1;
    
    @ExcelProperty("付费")
    private Long convertPay;
    
    @ExcelProperty("唤醒")
    private Long convertWake;
    
    @ExcelProperty("转化率")
    private Double convertRate;
    
    @ExcelProperty("激活率")
    private Double activateRate;
    
    @ExcelProperty("注册率")
    private Double registerRate;
    
    @ExcelProperty("次留率")
    private Double day1Rate;
    
    @ExcelProperty("付费率")
    private Double payRate;
    
    @ExcelProperty("周留")
    private Long convertDay7;
    
    @ExcelProperty("下单")
    private Long convertOrder;
    
    @ExcelProperty("表单提交")
    @ExcelIgnore
    private Long convertSubmit;
    
    @ExcelProperty("关键行为")
    private Long convertDiy;
    
    @ExcelProperty("更新时间")
    @ColumnWidth(20)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;

}
