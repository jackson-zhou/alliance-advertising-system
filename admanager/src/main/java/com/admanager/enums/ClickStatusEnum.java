package com.admanager.enums;

/**
 * 点击状态枚举
 */
public enum ClickStatusEnum {
    PENDING(0, "待处理"),
    SUCCESS(1, "成功"),
    CONVERTED(2, "已转化"),
    FAILED(-1, "失败");
    
    private final int status;
    private final String description;
    
    ClickStatusEnum(int status, String description) {
        this.status = status;
        this.description = description;
    }
    
    public int getStatus() {
        return status;
    }
    
    public String getDescription() {
        return description;
    }
    
    public static ClickStatusEnum fromStatus(int status) {
        for (ClickStatusEnum statusEnum : values()) {
            if (statusEnum.status == status) {
                return statusEnum;
            }
        }
        return FAILED;
    }
}
