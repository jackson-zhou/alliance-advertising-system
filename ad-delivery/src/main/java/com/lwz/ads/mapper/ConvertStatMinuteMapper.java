package com.lwz.ads.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lwz.ads.bean.admin.HourStat;
import com.lwz.ads.mapper.entity.ConvertStatMinute;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

public interface ConvertStatMinuteMapper extends BaseMapper<ConvertStatMinute> {
    
    @Insert({"insert into convert_stat_minute value (null, #{adId}, #{channelId}, #{minute}, 1)",
            "on duplicate key update convert_count = convert_count + 1"})
    int incrConvertCount(Long adId, Long channelId, LocalDateTime minute);

    @Insert({"insert into convert_stat_minute value (null, #{adId}, #{channelId}, #{minute}, #{convertCount})",
            "on duplicate key update convert_count = convert_count + #{convertCount}"})
    int batchIncrConvertCount(Long adId, Long channelId, LocalDateTime minute, int convertCount);
    
    @Select("select exists(select 1 from convert_stat_minute where ad_id = #{adId} and channel_id = #{channelId} and stat_minute >= #{minute})")
    boolean existsConvert(Long adId, Long channelId, LocalDateTime minute);
    
    List<HourStat> statByAd(LocalDateTime begin, LocalDateTime end, List<Long> adIds, List<Long> channelIds);
    
    List<HourStat> statByChannel(LocalDateTime begin, LocalDateTime end, List<Long> adIds, List<Long> channelIds);
    
    @Delete("delete from convert_stat_minute where stat_minute < #{time}")
    int deleteConvertStatMinute(LocalDateTime time);
    
}
