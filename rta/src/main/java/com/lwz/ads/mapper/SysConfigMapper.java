package com.lwz.ads.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lwz.ads.mapper.entity.SysConfig;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * <p>
 * 系统配置表 Mapper 接口
 * </p>
 *
 * @author lwz
 * @since 2021-03-05
 */
public interface SysConfigMapper extends BaseMapper<SysConfig> {

    @Update("insert into sys_config (name, value) values (#{key}, #{value}) on duplicate key update value = #{value}")
    int insertOrUpdate(@Param("key") String key, @Param("value") String value);
}
