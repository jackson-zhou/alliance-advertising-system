package com.lwz.ads.service.rta;

import lombok.Data;

import java.util.List;

/**
 * @author liweizhou 2024/12/22
 */
@Data
public class RtaSrcResult {

    private List<RtaIdResult> resultList;

    public RtaSrcResult(List<RtaIdResult> resultList) {
        this.resultList = resultList;
    }
}
