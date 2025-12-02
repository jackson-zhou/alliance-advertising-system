package com.lwz.ads.mapper.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;
import lombok.experimental.Accessors;

import java.util.Date;

/**
 * @author liweizhou 2024/5/6
 */
@Data
@Accessors(chain = true)
public class FinanceReportChannel {
    
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    
    private Integer month;
    
    private Long adId;
    
    private Long channelId;
    
    private Long convertSum;
    
    private Double outPrice;
    
    private Long actualConvert;
    
    private Double actualPrice;
    
    private Integer status;
    
    private Date updateTime;
    
    private String updateUser;
    
}
