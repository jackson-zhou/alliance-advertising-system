package com.lwz.ads.mapper.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/**
 * @author liweizhou 2024/10/16
 */
@Data
@Accessors(chain = true)
public class RtaStatMinute {
    
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    
    private String adName;
    
    private String channelName;
    
    private LocalDateTime statTime;
    
    private Integer rtaCount;
    
    private Integer reqCount;
    
    private Integer successCount;
    
    private Long reqCost;

    private Long cacheCount;
    
}
