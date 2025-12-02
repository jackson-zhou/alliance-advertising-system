package com.lwz.ads.bean.rta;

import lombok.Data;

import java.util.List;

/**
 * @author liweizhou 2024/12/1
 */
@Data
public class JDJRRtaReq {

    private String requestId;

    private String mediaCode;

    private String idType;

    private String idMd5Value;

    private String idValue;

    private List<String> rtaIds;

}
