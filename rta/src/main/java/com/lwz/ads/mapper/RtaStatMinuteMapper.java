package com.lwz.ads.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lwz.ads.constant.RtaAd;
import com.lwz.ads.constant.RtaChannel;
import com.lwz.ads.mapper.entity.RtaStatMinute;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

/**
 * @author liweizhou 2024/10/16
 */
public interface RtaStatMinuteMapper extends BaseMapper<RtaStatMinute> {
    
    @Insert({
            "insert into rta_stat_minute (ad_name, channel_name, stat_time, rta_count, req_count, success_count, req_cost, cache_count)"
            ,"value (#{adName}, #{channelName}, #{minute}, #{rtaCount}, #{reqCount}, #{successCount}, #{reqCost}, #{cacheCount})"
            ,"on duplicate key update rta_count = rta_count + #{rtaCount}, req_count = req_count + #{reqCount}, success_count = success_count + #{successCount}, req_cost = req_cost + #{reqCost}, cache_count = cache_count + #{cacheCount}"
    })
    int incrRtaStat(String adName, String channelName, LocalDateTime minute, int rtaCount, int reqCount, int successCount, long reqCost, long cacheCount);
    
    @Delete("delete from rta_stat_minute where stat_time < #{time}")
    int deleteRtaStat(LocalDateTime time);
    
    @Select("select * from rta_stat_minute where ad_name=#{ad} and channel_name = #{channel} and stat_time between #{beginTime} and #{endTime}")
    List<RtaStatMinute> listRtaStat(String ad, String channel, LocalDateTime beginTime, LocalDateTime endTime);
    
}
