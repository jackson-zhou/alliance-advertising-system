package com.lwz.ads.mapper.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/**
 * @author liweizhou 2024/6/17
 */
@Data
@Accessors(chain = true)
public class ClickStatMinute {
    
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    
    private Long adId;
    
    private Long channelId;
    
    private LocalDateTime clickMinute;
    
    private Integer clickCount;
    
    private Integer successCount;
    
    private Integer clickMs;
    
    private Integer delayLevel1;
    
    private Integer delayLevel2;
    
    private Integer delayLevel3;
    
    private Integer delayLevel4;
    
    private Integer delayLevel5;
    
    private Integer delayLevel6;

    private Integer limitCount;
    
}
