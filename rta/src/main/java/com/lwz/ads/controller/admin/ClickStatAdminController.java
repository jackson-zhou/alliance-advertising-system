package com.lwz.ads.controller.admin;

import com.lwz.ads.bean.Response;
import com.lwz.ads.bean.admin.*;
import com.lwz.ads.mapper.ClickStatMinuteMapper;
import com.lwz.ads.mapper.entity.Advertisement;
import com.lwz.ads.mapper.entity.ClickStatMinute;
import com.lwz.ads.service.IAdvertisementService;
import com.lwz.ads.util.ArrayUtil;
import com.lwz.ads.util.DateUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static com.lwz.ads.service.impl.ClickRecordServiceImpl.DELAY_LEVEL;

/**
 * @author liweizhou 2024/6/24
 */
@Slf4j
@RestController
@RequestMapping("/admin/api")
public class ClickStatAdminController {
    
    @Autowired
    private ClickStatMinuteMapper clickStatMinuteMapper;

    @Autowired
    private IAdvertisementService advertisementService;
    
    @RequestMapping("clickStat")
    public Response<ClickStatResp> clickStat(@DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime beginTime,
                                             @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime,
                                             Long[] adIds, Long[] channelIds,
                                             @RequestParam(defaultValue = "10") int topN){
        
        log.info("clickStat beginTime:{} endTime:{} adIds:{} channelIds:{}", beginTime, endTime, adIds, channelIds);
        
        List<Long> adIdList = ArrayUtil.toList(adIds);
        List<Long> channelIdList = ArrayUtil.toList(channelIds);
        
        List<ClickStatMinute> list = clickStatMinuteMapper.listClickStat(adIdList, channelIdList, beginTime, endTime);
        list.sort(Comparator.comparing(ClickStatMinute::getClickMinute));
        
        ClickStatResp resp = new ClickStatResp();
        long hours = ChronoUnit.HOURS.between(beginTime, endTime);
        int duration = Math.toIntExact(hours / 24 + (hours % 24 > 0 ? 1 : 0));
        resp.setDuration(duration);
        
        long minutes = ChronoUnit.MINUTES.between(beginTime, endTime);
        int size = Math.toIntExact(minutes / duration + (minutes % duration > 0 ? 1 : 0));
        
        List<ClickCount> clickCounts = new ArrayList<>(size);
        List<ClickTime> clickTimes = new ArrayList<>(size);
        List<ClickSuccess> clickSuccess = new ArrayList<>(size);
        List<ClickLimit> clickLimits = new ArrayList<>(size);

        for (int i = 0; i < list.size(); ) {
            String time = list.get(i).getClickMinute().format(DateUtils.HHmm);

            long count = list.get(i).getClickCount();
            long ms = list.get(i).getClickMs();
            long success = list.get(i).getSuccessCount();
            long limit = list.get(i).getLimitCount() != null ? list.get(i).getLimitCount() : 0;

            while (++i % duration > 0 && i < list.size()) {
                count += list.get(i).getClickCount();
                ms += list.get(i).getClickMs();
                success += list.get(i).getSuccessCount();
                limit += list.get(i).getLimitCount() != null ? list.get(i).getLimitCount() : 0;
            }

            clickCounts.add(new ClickCount(time, count));
            clickTimes.add(new ClickTime(time, String.format("%.2f", ms * 1D / count)));
            clickSuccess.add(new ClickSuccess(time, String.format("%.2f", success * 100D / count)));
            clickLimits.add(new ClickLimit(time, limit));
        }
        
        List<ClickDelay> clickDelays = new ArrayList<>();
        int level1 = 0, level2 = 0, level3 = 0, level4 = 0, level5 = 0, level6 = 0;
        for (ClickStatMinute stat : list) {
            level1 += stat.getDelayLevel1();
            level2 += stat.getDelayLevel2();
            level3 += stat.getDelayLevel3();
            level4 += stat.getDelayLevel4();
            level5 += stat.getDelayLevel5();
            level6 += stat.getDelayLevel6();
        }
        clickDelays.add(new ClickDelay("0-" + DELAY_LEVEL.get(0), level1));
        clickDelays.add(new ClickDelay(DELAY_LEVEL.get(0)+"-"+ DELAY_LEVEL.get(1), level2));
        clickDelays.add(new ClickDelay(DELAY_LEVEL.get(1)+"-"+ DELAY_LEVEL.get(2), level3));
        clickDelays.add(new ClickDelay(DELAY_LEVEL.get(2)+"-"+ DELAY_LEVEL.get(3), level4));
        clickDelays.add(new ClickDelay(DELAY_LEVEL.get(3)+"-"+ DELAY_LEVEL.get(4), level5));
        clickDelays.add(new ClickDelay(DELAY_LEVEL.get(4)+"+", level6));
        
        // 获取Top点击数广告
        List<ClickStatMinute> topClickAdStats = clickStatMinuteMapper.listTopClickAds(adIdList, channelIdList, beginTime, endTime, topN);
        List<TopClickAd> topClickAds = new ArrayList<>();
        if (!topClickAdStats.isEmpty()) {
            List<Long> topAdIds = topClickAdStats.stream().map(ClickStatMinute::getAdId).collect(Collectors.toList());
            Map<Long, String> adNameMap = advertisementService.listByIds(topAdIds).stream()
                    .collect(Collectors.toMap(Advertisement::getId, Advertisement::getAdName));

            for (ClickStatMinute stat : topClickAdStats) {
                String adName = adNameMap.getOrDefault(stat.getAdId(), "未知广告");
                topClickAds.add(new TopClickAd(stat.getAdId(), adName, (long) stat.getClickCount()));
            }
        }

        // 获取Top限制点击数广告
        List<ClickStatMinute> topLimitAdStats = clickStatMinuteMapper.listTopLimitAds(adIdList, channelIdList, beginTime, endTime, topN);
        List<TopLimitAd> topLimitAds = new ArrayList<>();
        if (!topLimitAdStats.isEmpty()) {
            List<Long> topLimitAdIds = topLimitAdStats.stream().map(ClickStatMinute::getAdId).collect(Collectors.toList());
            Map<Long, String> adNameMap = advertisementService.listByIds(topLimitAdIds).stream()
                    .collect(Collectors.toMap(Advertisement::getId, Advertisement::getAdName));

            for (ClickStatMinute stat : topLimitAdStats) {
                String adName = adNameMap.getOrDefault(stat.getAdId(), "未知广告");
                topLimitAds.add(new TopLimitAd(stat.getAdId(), adName, (long) stat.getLimitCount()));
            }
        }

        resp.setClickCounts(clickCounts);
        resp.setClickTimes(clickTimes);
        resp.setClickSuccess(clickSuccess);
        resp.setClickDelays(clickDelays);
        resp.setClickLimits(clickLimits);
        resp.setTopClickAds(topClickAds);
        resp.setTopLimitAds(topLimitAds);
        return Response.success(resp);
    }

    // todo: 平均耗时最大的广告, qps

}
