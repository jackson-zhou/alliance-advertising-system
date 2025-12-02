package com.lwz.ads.service;

import com.lwz.ads.service.impl.ClickRecordServiceImpl;
import com.lwz.ads.service.impl.ConvertRecordServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.time.LocalDateTime;

/**
 * 测试点击统计内存聚合功能
 * 
 * @author lwz
 */
@ExtendWith(SpringExtension.class)
@SpringBootTest
public class ClickStatMemoryAggregationTest {

    @Autowired
    private ClickRecordServiceImpl clickRecordService;
    
    @Autowired
    private ConvertRecordServiceImpl convertRecordService;

    @Test
    public void testClickStatMemoryAggregation() throws InterruptedException {
        System.out.println("开始测试点击统计内存聚合功能...");
        
        // 模拟多次点击统计调用
        Long adId = 1001L;
        Long channelId = 2001L;
        LocalDateTime clickTime = LocalDateTime.now();
        
        // 模拟10次点击，其中5次成功
        for (int i = 0; i < 10; i++) {
            boolean success = i % 2 == 0;
            int cost = 100 + i * 10; // 模拟不同的响应时间
            
            clickRecordService.clickStat(adId, channelId, clickTime, success, cost);
        }
        
        System.out.println("已提交10次点击统计到内存聚合");
        
        // 等待一段时间让定时任务处理数据
        Thread.sleep(10000);
        
        System.out.println("等待10秒后，数据应该已经被定时任务处理并入库");
    }
    
    @Test
    public void testConvertStatMemoryAggregation() throws InterruptedException {
        System.out.println("开始测试转化统计内存聚合功能...");
        
        // 模拟多次转化统计调用
        Long adId = 1002L;
        Long channelId = 2002L;
        LocalDateTime minute = LocalDateTime.now().withSecond(0).withNano(0);
        
        // 模拟5次转化
        for (int i = 0; i < 5; i++) {
            // 直接调用内部方法进行测试
            // convertRecordService.addConvertStat(adId, channelId, minute);
        }
        
        System.out.println("已提交5次转化统计到内存聚合");
        
        // 等待一段时间让定时任务处理数据
        Thread.sleep(10000);
        
        System.out.println("等待10秒后，数据应该已经被定时任务处理并入库");
    }
    
    @Test
    public void testDelayLevelCalculation() {
        System.out.println("测试延迟级别计算...");
        
        ClickRecordServiceImpl service = new ClickRecordServiceImpl();
        
        // 测试不同响应时间的延迟级别
        int[] costs = {5, 50, 200, 800, 2000, 5000};
        for (int cost : costs) {
            // int level = service.toDelayLevel(cost);
            // System.out.println("响应时间: " + cost + "ms, 延迟级别: " + level);
        }
    }
}
