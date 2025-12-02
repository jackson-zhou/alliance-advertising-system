package com.lwz.ads.service.rta;

import lombok.Data;

/**
 * @author liweizhou 2024/12/22
 */
@Data
public class RtaIdResult {

    private String rtaId;

    private boolean result;

    public RtaIdResult(String rtaId, boolean result) {
        this.rtaId = rtaId;
        this.result = result;
    }
}
