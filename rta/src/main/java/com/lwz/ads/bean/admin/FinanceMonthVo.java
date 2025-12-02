package com.lwz.ads.bean.admin;

import lombok.Data;

/**
 * @author liweizhou 2024/5/8
 */
@Data
public class FinanceMonthVo {
    
    private String month;
    
    private Double income;
    
    private Double expend;
    
    private String profit;
    
    private Double actualIncome;
    
    private Double actualExpend;
    
    private String actualProfit;
    
    private String settleRate;
    
}
