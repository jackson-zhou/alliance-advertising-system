package com.lwz.ads.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lwz.ads.mapper.entity.AuthUserAd;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * @author liweizhou 2025/6/16
 */
public interface AuthUserAdMapper extends BaseMapper<AuthUserAd> {

    @Select("select ad_id from auth_user_ad where user_code = #{userCode}")
    List<Long> listAdByUserCode(String userCode);

}
