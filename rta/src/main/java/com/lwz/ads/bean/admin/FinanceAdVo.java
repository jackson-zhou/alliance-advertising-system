package com.lwz.ads.bean.admin;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.util.Date;

/**
 * @author liweizhou 2024/5/8
 */
@Data
public class FinanceAdVo {
    
    private Long id;
    
    private String month;
    
    private Long companyId;
    
    private String companyName;
    
    private Long adId;
    
    private String adName;
    
    private Long convertSum;
    
    private Double inPrice;
    
    private Double income;
    
    private Long actualConvert;
    
    private Double actualPrice;
    
    private Double actualIncome;
    
    private String contactName;
    
    private Integer status;
    
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;
    
    private String updateUser;
    
}
