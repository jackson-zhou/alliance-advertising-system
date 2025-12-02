package com.lwz.ads.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lwz.ads.mapper.entity.Company;
import org.apache.ibatis.annotations.CacheNamespace;

/**
 * <p>
 * 广告主 Mapper 接口
 * </p>
 *
 * @author lwz
 * @since 2020-01-30
 */
@CacheNamespace(flushInterval = 60000)
public interface CompanyMapper extends BaseMapper<Company> {

}
