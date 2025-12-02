package com.lwz.ads.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lwz.ads.mapper.entity.ClickStatMinute;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;

import java.time.LocalDateTime;
import java.util.List;

public interface ClickStatMinuteMapper extends BaseMapper<ClickStatMinute> {
    
    @Insert({"insert into click_stat_minute ",
            "value (null, #{adId}, #{channelId}, #{minute}, 1, #{success}, #{cost}, #{level}=1, #{level}=2, #{level}=3, #{level}=4, #{level}=5, #{level}=6)",
            "on duplicate key update click_count=click_count+1, success_count=success_count+#{success}, click_ms=click_ms+#{cost},",
            "delay_level1=delay_level1+(#{level}=1),delay_level2=delay_level2+(#{level}=2),delay_level3=delay_level3+(#{level}=3),delay_level4=delay_level4+(#{level}=4),delay_level5=delay_level5+(#{level}=5),delay_level6=delay_level6+(#{level}=6)"
    })
    int incrConvertCount(Long adId, Long channelId, LocalDateTime minute,
                         boolean success, int cost, int level);

    @Insert({"insert into click_stat_minute ",
            "value (null, #{adId}, #{channelId}, #{minute}, #{clickCount}, #{successCount}, #{clickMs}, #{delayLevel1}, #{delayLevel2}, #{delayLevel3}, #{delayLevel4}, #{delayLevel5}, #{delayLevel6}, #{limitCount})",
            "on duplicate key update click_count=click_count+#{clickCount}, success_count=success_count+#{successCount}, click_ms=click_ms+#{clickMs}, limit_count=limit_count+#{limitCount},",
            "delay_level1=delay_level1+#{delayLevel1},delay_level2=delay_level2+#{delayLevel2},delay_level3=delay_level3+#{delayLevel3},delay_level4=delay_level4+#{delayLevel4},delay_level5=delay_level5+#{delayLevel5},delay_level6=delay_level6+#{delayLevel6}"
    })
    int batchIncrClickStat(Long adId, Long channelId, LocalDateTime minute,
                          int clickCount, int successCount, int clickMs,
                          int delayLevel1, int delayLevel2, int delayLevel3,
                          int delayLevel4, int delayLevel5, int delayLevel6,
                           int limitCount);
    
    @Delete("delete from click_stat_minute where click_minute < #{time} limit 10000")
    int deleteClickStatMinute(LocalDateTime time);
    
    List<ClickStatMinute> listClickStat(List<Long> adIds, List<Long> channelIds, LocalDateTime beginTime, LocalDateTime endTime);

    List<ClickStatMinute> listTopClickAds(List<Long> adIds, List<Long> channelIds, LocalDateTime beginTime, LocalDateTime endTime, int limit);

    List<ClickStatMinute> listTopLimitAds(List<Long> adIds, List<Long> channelIds, LocalDateTime beginTime, LocalDateTime endTime, int limit);

}
