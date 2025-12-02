package com.lwz.ads.controller.admin;

import com.lwz.ads.bean.Response;
import com.lwz.ads.bean.admin.ChartDataList;
import com.lwz.ads.bean.admin.ChartStat;
import com.lwz.ads.bean.admin.ConvertStatResp;
import com.lwz.ads.bean.admin.HourStat;
import com.lwz.ads.mapper.AdvertisementReportMapper;
import com.lwz.ads.mapper.ConvertStatMinuteMapper;
import com.lwz.ads.util.ArrayUtil;
import com.lwz.ads.util.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * @author liweizhou 2024/6/21
 */
@RestController
@RequestMapping("/admin/api/convert")
public class ConvertStatAdminController {
    
    @Autowired
    private AdvertisementReportMapper advertisementReportMapper;
    
    @Autowired
    private ConvertStatMinuteMapper convertStatMinuteMapper;
    
    @RequestMapping("/chart")
    public Response<ConvertStatResp> chart(@RequestParam(defaultValue = "0") Integer type,
                                           @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate statMonth,
                                           @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate statDate,
                                           Long[] adIds, Long[] channelIds) {
        
        List<Long> adIdList = ArrayUtil.toList(adIds);
        List<Long> channelIdList = ArrayUtil.toList(channelIds);
        
        // 按天
        if (type == 1) {
            if (statMonth == null) statMonth = LocalDate.now();
            
            ConvertStatResp resp = new ConvertStatResp();
            List<String> timelines = new ArrayList<>();
            resp.setTimelines(timelines);
            
            LocalDate statDay = statMonth.withDayOfMonth(1);
            do {
                timelines.add(statDay.format(DateUtils.MONTH_DAY));
                statDay = statDay.plusDays(1);
            } while ((statDay.getMonth() == statMonth.getMonth()));
            
            LocalDate monthBegin = statMonth.withDayOfMonth(1);
            LocalDate monthEnd = monthBegin.plusMonths(1).minusDays(1);
            
            List<ChartStat> adStats = advertisementReportMapper.statByAd(monthBegin, monthEnd, adIdList, channelIdList);
            List<ChartDataList> adDataList = buildDataList(adStats, timelines, "广告ID: ", 30);
            resp.setAdDataList(adDataList);
            
            List<ChartStat> channelStats = advertisementReportMapper.statByChannel(monthBegin, monthEnd, adIdList, channelIdList);
            List<ChartDataList> channelDataList = buildDataList(channelStats, timelines, "媒体ID: ", 20);
            resp.setChannelDataList(channelDataList);
            
            return Response.success(resp);
        }
        
        // 按小时
        if (type == 2) {
            if (statDate == null) statDate = LocalDate.now();
            
            ConvertStatResp resp = new ConvertStatResp();
            List<String> timelines = new ArrayList<>();
            resp.setTimelines(timelines);
            
            for (int i = 0; i <= 23; i++) {
                timelines.add(i + "点");
            }
            
            LocalDateTime begin = statDate.atStartOfDay();
            LocalDateTime end = statDate.plusDays(1).atStartOfDay();
            
            List<HourStat> adStats = convertStatMinuteMapper.statByAd(begin, end, adIdList, channelIdList);
            List<ChartDataList> adDataList = buildDataList(adStats, "广告ID: ", 30);
            resp.setAdDataList(adDataList);
            
            List<HourStat> channelStats = convertStatMinuteMapper.statByChannel(begin, end, adIdList, channelIdList);
            List<ChartDataList> channelDataList = buildDataList(channelStats, "媒体ID: ", 20);
            resp.setChannelDataList(channelDataList);
            
            return Response.success(resp);
        }
        
        return Response.success();
    }
    
    private List<ChartDataList> buildDataList(List<HourStat> stats, String rowKey, int size) {
        
        List<ChartDataList> result = new ArrayList<>(size + 1);
        
        Map<Long, List<HourStat>> map = stats.stream().collect(Collectors.groupingBy(HourStat::getId));
        Map<Long, Long> idCount = stats.stream().collect(Collectors.groupingBy(HourStat::getId, Collectors.summingLong(HourStat::getCount)));
        
        idCount.entrySet().stream()
                .sorted((o1, o2) -> o2.getValue().compareTo(o1.getValue()))
                .limit(size)
                .forEach(entry -> {
                    Long id = entry.getKey();
                    ChartDataList chartDataList = new ChartDataList();
                    chartDataList.setRowKey(rowKey + id);
                    
                    List<Long> dataList = IntStream.range(0, 24).mapToObj(i -> (Long)null).collect(Collectors.toList());
                    map.remove(id).forEach(stat -> dataList.set(stat.getHour(), stat.getCount()));
                    chartDataList.setDataList(dataList);
                    
                    result.add(chartDataList);
                });
        
        if (!map.isEmpty()) {
            ChartDataList chartDataList = new ChartDataList();
            chartDataList.setRowKey("其他");
            
            List<Long> dataList = IntStream.range(0, 24).mapToObj(i -> (Long)null).collect(Collectors.toList());
            Map<Integer, Long> countMap = map.values().stream().flatMap(Collection::stream).collect(Collectors.groupingBy(HourStat::getHour, Collectors.summingLong(HourStat::getCount)));
            countMap.forEach(dataList::set);
            chartDataList.setDataList(dataList);
            
            result.add(chartDataList);
        }
        
        return result;
    }
    
    private static List<ChartDataList> buildDataList(List<ChartStat> stats, List<String> timelines, String rowKey, int size) {
        
        List<ChartDataList> result = new ArrayList<>(size + 1);
        
        Map<Long, List<ChartStat>> map = stats.stream().collect(Collectors.groupingBy(ChartStat::getId));
        Map<Long, Long> idCount = stats.stream().collect(Collectors.groupingBy(ChartStat::getId, Collectors.summingLong(ChartStat::getCount)));
        
        idCount.entrySet().stream()
                .sorted((o1, o2) -> o2.getValue().compareTo(o1.getValue()))
                .limit(size)
                .forEach(entry -> {
                    Long id = entry.getKey();
                    ChartDataList chartDataList = new ChartDataList();
                    chartDataList.setRowKey(rowKey + id);
                    
                    Map<String, Long> dateCount = map.remove(id).stream().collect(Collectors.toMap(stat -> DateUtils.toLocalDateTime(stat.getDate()).format(DateUtils.MONTH_DAY), ChartStat::getCount));
                    List<Long> dataList = timelines.stream().map(dateCount::get).collect(Collectors.toList());
                    chartDataList.setDataList(dataList);
                    
                    result.add(chartDataList);
                });
        
        if (!map.isEmpty()) {
            ChartDataList chartDataList = new ChartDataList();
            chartDataList.setRowKey("其他");
            
            Map<String, Long> dateCount = map.values().stream().flatMap(Collection::stream).collect(Collectors.groupingBy(stat->DateUtils.toLocalDateTime(stat.getDate()).format(DateUtils.MONTH_DAY), Collectors.summingLong(ChartStat::getCount)));
            List<Long> dataList = timelines.stream().map(dateCount::get).collect(Collectors.toList());
            chartDataList.setDataList(dataList);
            
            result.add(chartDataList);
        }
        
        return result;
    }
    
}
