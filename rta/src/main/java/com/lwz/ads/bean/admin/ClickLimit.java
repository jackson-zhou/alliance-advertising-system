package com.lwz.ads.bean.admin;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * @author liweizhou 2024/8/29
 */
@Data
@AllArgsConstructor
public class ClickLimit {
    
    private String time;
    
    private Long count;
    
}
