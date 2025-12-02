package com.lwz.ads.service.rta.sigmob;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * Sigmob RTA 响应类
 * @author jackson.zhou 2025/1/23
 */
@Data
public class SigmobRtaResponse {
    
    // 是否匹配：true表示匹配，false表示不匹配
    private boolean matched;
    
    // 标签列表
    private List<String> labels = new ArrayList<>();
    
    /**
     * 添加标签
     */
    public void addLabel(String label) {
        if (labels == null) {
            labels = new ArrayList<>();
        }
        labels.add(label);
    }
    
    /**
     * 设置标签列表
     */
    public void setLabels(List<String> labels) {
        this.labels = labels != null ? labels : new ArrayList<>();
    }
}
