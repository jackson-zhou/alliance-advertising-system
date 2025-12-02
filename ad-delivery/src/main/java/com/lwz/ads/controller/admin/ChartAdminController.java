package com.lwz.ads.controller.admin;

import com.lwz.ads.bean.Response;
import com.lwz.ads.bean.admin.AdChartVo;
import com.lwz.ads.bean.admin.ChannelChartVo;
import com.lwz.ads.bean.admin.DateChartVo;
import com.lwz.ads.mapper.AuthUserAdMapper;
import com.lwz.ads.service.SysConfigLoader;
import com.lwz.ads.service.UserCodeService;
import com.lwz.ads.service.impl.AdvertisementReportServiceImpl;
import com.lwz.ads.util.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * @author liweizhou 2024/4/22
 */
@RestController
@RequestMapping("/admin/api/chart")
public class ChartAdminController {
    
    @Autowired
    private AdvertisementReportServiceImpl advertisementReportService;
    
    @Autowired
    private UserCodeService userCodeService;
    
    @Autowired
    private SysConfigLoader sysConfigLoader;

    @Autowired
    private AuthUserAdMapper authUserAdMapper;

    @RequestMapping("/convertChart")
    public Response<List<DateChartVo>> convertChart(@CookieValue("JSESSIONID") String JSessionId,
                                                    @DateTimeFormat(pattern = "yyyy-MM-dd") Date beginDate,
                                                    @DateTimeFormat(pattern = "yyyy-MM-dd") Date endDate,
                                                    Long[] companyIds, Long[] adIds, Long[] channelIds) {
        
        beginDate = setDefaultDate(beginDate, endDate);
        
        String userCode = userCodeService.getUserCode(JSessionId);
        List<Long> authAds = authUserAdMapper.listAdByUserCode(userCode);
        if (!authAds.isEmpty()) {
            adIds = authAds.toArray(new Long[]{});
        }
        
        List<DateChartVo> vos = advertisementReportService.getBaseMapper()
                .listChart(beginDate, endDate,
                        Optional.ofNullable(companyIds).map(ids -> Stream.of(ids).filter(id -> id != null && id > 0).distinct().collect(Collectors.toList())).orElse(null),
                        Optional.ofNullable(adIds).map(ids -> Stream.of(ids).filter(id -> id != null && id > 0).distinct().collect(Collectors.toList())).orElse(null),
                        Optional.ofNullable(channelIds).map(ids -> Stream.of(ids).filter(id -> id != null && id > 0).distinct().collect(Collectors.toList())).orElse(null)
                );
        
        vos.forEach(vo -> {
            long convertRate = (long) (vo.getConvertCount() * 10000D / vo.getClickCount());
            vo.setConvertRate(convertRate / 100D);
        });
        
        return Response.success(vos);
    }
    
    @RequestMapping("/adChart")
    public Response<List<AdChartVo>> adChart(@CookieValue("JSESSIONID") String JSessionId,
                                             @DateTimeFormat(pattern = "yyyy-MM-dd") Date beginDate,
                                             @DateTimeFormat(pattern = "yyyy-MM-dd") Date endDate,
                                             Long[] companyIds, Long[] adIds, Long[] channelIds) {
        
        beginDate = setDefaultDate(beginDate, endDate);
        
        String userCode = userCodeService.getUserCode(JSessionId);
        List<Long> authAds = authUserAdMapper.listAdByUserCode(userCode);
        if (!authAds.isEmpty()) {
            adIds = authAds.toArray(new Long[]{});
        }
        
        List<AdChartVo> vos = advertisementReportService.getBaseMapper()
                .listAdChart(beginDate, endDate,
                        Optional.ofNullable(companyIds).map(ids -> Stream.of(ids).filter(id -> id != null && id > 0).distinct().collect(Collectors.toList())).orElse(null),
                        Optional.ofNullable(adIds).map(ids -> Stream.of(ids).filter(id -> id != null && id > 0).distinct().collect(Collectors.toList())).orElse(null),
                        Optional.ofNullable(channelIds).map(ids -> Stream.of(ids).filter(id -> id != null && id > 0).distinct().collect(Collectors.toList())).orElse(null)
                );
        
        List<AdChartVo> list = vos.stream().sorted(Comparator.comparing(AdChartVo::getConvertCount).reversed()).limit(20).collect(Collectors.toList());
        return Response.success(list);
    }
    
    @RequestMapping("/channelChart")
    public Response<List<ChannelChartVo>> channelChart(@CookieValue("JSESSIONID") String JSessionId,
                                                       @DateTimeFormat(pattern = "yyyy-MM-dd") Date beginDate,
                                                       @DateTimeFormat(pattern = "yyyy-MM-dd") Date endDate,
                                                       Long[] companyIds, Long[] adIds, Long[] channelIds) {
        
        beginDate = setDefaultDate(beginDate, endDate);
        
        String userCode = userCodeService.getUserCode(JSessionId);
        List<Long> authAds = authUserAdMapper.listAdByUserCode(userCode);
        if (!authAds.isEmpty()) {
            adIds = authAds.toArray(new Long[]{});
        }
        
        List<ChannelChartVo> vos = advertisementReportService.getBaseMapper()
                .listChannelChart(beginDate, endDate,
                        Optional.ofNullable(companyIds).map(ids -> Stream.of(ids).filter(id -> id != null && id > 0).distinct().collect(Collectors.toList())).orElse(null),
                        Optional.ofNullable(adIds).map(ids -> Stream.of(ids).filter(id -> id != null && id > 0).distinct().collect(Collectors.toList())).orElse(null),
                        Optional.ofNullable(channelIds).map(ids -> Stream.of(ids).filter(id -> id != null && id > 0).distinct().collect(Collectors.toList())).orElse(null)
                );
        
        List<ChannelChartVo> list = vos.stream().sorted(Comparator.comparing(ChannelChartVo::getProfit).reversed()).limit(20).collect(Collectors.toList());
        return Response.success(list);
    }
    
    private static Date setDefaultDate(Date beginDate, Date endDate) {
        return beginDate == null
                ? endDate == null ? DateUtils.addDays(new Date(),-30) : DateUtils.addDays(endDate,-30)
                : beginDate;
    }
    
}
