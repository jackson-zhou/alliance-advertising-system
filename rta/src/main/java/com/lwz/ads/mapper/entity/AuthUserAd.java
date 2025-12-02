package com.lwz.ads.mapper.entity;

import lombok.Data;

import java.util.Date;

/**
 * @author liweizhou 2025/6/16
 */
@Data
public class AuthUserAd {

    private Integer id;

    private String userCode;

    private Long adId;

    private Date createTime;

}
