package com.lwz.ads.bean.admin;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.util.Date;

/**
 * @author liweizhou 2024/3/11
 */
@Data
@ColumnWidth(10)
public class AdReport {
    
    @ExcelIgnore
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
    
    @ExcelProperty("广告联系人")
    @ExcelIgnore
    private String companyContact;
    
    @ExcelProperty("媒体联系人")
    @ExcelIgnore
    private String channelContact;
    
    @ExcelProperty("点击")
    @ColumnWidth(15)
    private Long clickSum;
    
    @ExcelProperty("去重点击")
    @ColumnWidth(15)
    private Long deduplicateClickSum;
    
    @ExcelProperty("原转化")
    private Long srcConvertSum;
    
    @ExcelIgnore
    private Long convertSum;
    
    @ExcelProperty("原激活")
    private Long srcConvertActivate;
    
    @ExcelProperty("原注册")
    private Long srcConvertRegister;
    
    @ExcelProperty("原次留")
    private Long srcConvertDay1;
    
    @ExcelProperty("原付费")
    private Long srcConvertPay;
    
    @ExcelProperty("原唤醒")
    private Long srcConvertWake;
    
    @ExcelProperty("原周留")
    private Long srcConvertDay7;
    
    @ExcelProperty("原下单")
    private Long srcConvertOrder;
    
    @ExcelProperty("原表单提交")
    @ExcelIgnore
    private Long srcConvertSubmit;
    
    @ExcelProperty("原关键行为")
    private Long srcConvertDiy;
    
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
    
    @ExcelIgnore
    private Long convertActivate;
    
    @ExcelIgnore
    private Long convertRegister;
    
    @ExcelIgnore
    private Long convertDay1;
    
    @ExcelIgnore
    private Long convertPay;
    
    @ExcelIgnore
    private Long convertWake;
    
    @ExcelIgnore
    private Double income;
    
    @ExcelIgnore
    private Double expend;
    
    @ExcelIgnore
    private Double profit;
    
    @ExcelIgnore
    private Double profitRate;
    
    @ExcelIgnore
    private Long convertDay7;
    
    @ExcelIgnore
    private Long convertOrder;
    
    @ExcelIgnore
    private Long convertSubmit;
    
    @ExcelIgnore
    private Long convertDiy;
    
    @ExcelIgnore
    private Date updateTime;
    
}
