package com.admanager.enums;

/**
 * 转化状态枚举
 */
public enum ConvertStatusEnum {
    PENDING(0, "待转化"),
    CONVERTED(1, "已转化"),
    NOTIFIED(2, "已通知"),
    FAILED(-1, "转化失败");
    
    private final int status;
    private final String description;
    
    ConvertStatusEnum(int status, String description) {
        this.status = status;
        this.description = description;
    }
    
    public int getStatus() {
        return status;
    }
    
    public String getDescription() {
        return description;
    }
    
    public static ConvertStatusEnum fromStatus(int status) {
        for (ConvertStatusEnum statusEnum : values()) {
            if (statusEnum.status == status) {
                return statusEnum;
            }
        }
        return FAILED;
    }
}
