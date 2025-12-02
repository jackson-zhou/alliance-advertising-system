package com.lwz.ads.mapper;

import com.lwz.ads.mapper.entity.Channel;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.CacheNamespace;

/**
 * <p>
 * 渠道 Mapper 接口
 * </p>
 *
 * @author lwz
 * @since 2020-01-30
 */
@CacheNamespace(flushInterval = 60000)
public interface ChannelMapper extends BaseMapper<Channel> {

}
