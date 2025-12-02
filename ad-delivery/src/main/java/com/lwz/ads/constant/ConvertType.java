package com.lwz.ads.constant;

/**
 * @author liweizhou 2024/2/23
 */
public enum ConvertType {
    
    wake("wake", 16),
    
    activate ("activate", 1),
    register ("register", 2),
    day1("day1",4),
    pay("pay", 8),
    
    day7("day7", 32),
    order("order", 64),
    submit("submit", 128),
    diy("diy", 256),
    recall("recall", 512),
    ;
    public final String key;
    
    public final int bit;
    
    ConvertType(String key, int bit) {
        this.key = key;
        this.bit = bit;
    }
}
