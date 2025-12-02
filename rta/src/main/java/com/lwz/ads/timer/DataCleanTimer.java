package com.lwz.ads.timer;

import com.lwz.ads.mapper.ClickStatMinuteMapper;
import com.lwz.ads.mapper.ConvertRecordMapper;
import com.lwz.ads.mapper.ConvertStatMinuteMapper;
import com.lwz.ads.mapper.RtaStatMinuteMapper;
import com.lwz.ads.service.SysConfigLoader;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * @author liweizhou 2024/6/17
 */
@Component
public class DataCleanTimer {
    
    @Autowired
    private ConvertRecordMapper convertRecordMapper;
    
    @Autowired
    private ConvertStatMinuteMapper convertStatMinuteMapper;
    
    @Autowired
    private RtaStatMinuteMapper rtaStatMinuteMapper;

    @Autowired
    private ClickStatMinuteMapper clickStatMinuteMapper;

    @Autowired
    private SysConfigLoader sysConfigLoader;

    @Scheduled(cron = "10 * * * * ?")
    public void transferConvertRecord() {
        // 迁移1个月前的转化数据
        LocalDateTime time = LocalDateTime.now().minusDays(sysConfigLoader.getInt("deleteConvertRecord", 20));
        int month = time.getYear() * 100 + time.getMonthValue();
        convertRecordMapper.transferConvertRecord(time, month);
        convertRecordMapper.deleteConvertRecord(time);
    }
    
    @Scheduled(cron = "20 * * * * ?")
    public void cleanConvertStat() {
        // 删除一年前的 convert_stat_minute
        LocalDateTime time = LocalDateTime.now().minusYears(1);
        convertStatMinuteMapper.deleteConvertStatMinute(time);
    }
    
    @Scheduled(cron = "30 * * * * ?")
    public void cleanRtaStat() {
        LocalDateTime time = LocalDateTime.now().minusDays(10);
        rtaStatMinuteMapper.deleteRtaStat(time);
    }

    @Scheduled(cron = "30 * * * * ?")
    public void cleanClickStat() {
        LocalDateTime time = LocalDateTime.now().minusDays(sysConfigLoader.getInt("deleteClickStat", 10));
        clickStatMinuteMapper.deleteClickStatMinute(time);
    }
    
}
