package com.lwz.ads.timer;

import com.lwz.ads.mapper.ConvertRecordMapper;
import com.lwz.ads.service.IClickRecordService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
public class CreateClickTableTimer implements ApplicationRunner {

    @Autowired
    private IClickRecordService clickRecordService;

    @Autowired
    private ConvertRecordMapper convertRecordMapper;

    /**
     * 建表删表
     */
    @Scheduled(cron = "0 0 4 * * ?")
    public void work(){
        clickRecordService.createTable();
        clickRecordService.deleteClickTable();

        LocalDate now = LocalDate.now();
        int month = now.getYear() * 100 + now.getMonthValue();
        convertRecordMapper.createTable(month);
        int nextMonth = now.plusMonths(1).getYear() * 100 + now.plusMonths(1).getMonthValue();
        convertRecordMapper.createTable(nextMonth);
        int lastYear = now.minusYears(1).getYear() * 100 + now.minusYears(1).getMonthValue();
        convertRecordMapper.deleteTable(lastYear);
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        clickRecordService.createTable();

        LocalDate now = LocalDate.now();
        int month = now.getYear() * 100 + now.getMonthValue();
        convertRecordMapper.createTable(month);
    }

}
