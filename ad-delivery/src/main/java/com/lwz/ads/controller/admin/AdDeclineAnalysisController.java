package com.lwz.ads.controller.admin;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lwz.ads.bean.PageResponse;
import com.lwz.ads.bean.Response;
import com.lwz.ads.bean.admin.AdDeclineAnalysis;
import com.lwz.ads.mapper.AuthUserAdMapper;
import com.lwz.ads.mapper.entity.Advertisement;
import com.lwz.ads.mapper.entity.Channel;
import com.lwz.ads.mapper.entity.Company;
import com.lwz.ads.service.UserCodeService;
import com.lwz.ads.service.impl.AdvertisementReportServiceImpl;
import com.lwz.ads.service.impl.AdvertisementServiceImpl;
import com.lwz.ads.service.impl.ChannelServiceImpl;
import com.lwz.ads.service.impl.CompanyServiceImpl;
import com.lwz.ads.util.DateUtils;
import com.lwz.ads.util.ExcelUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 广告下跌分析控制器
 * @author liweizhou 2025-01-10
 */
@RestController
@Slf4j
@RequestMapping("/admin/api/decline")
public class AdDeclineAnalysisController {
    
    @Autowired
    private AdvertisementReportServiceImpl advertisementReportService;
    
    @Autowired
    private AdvertisementServiceImpl advertisementService;
    
    @Autowired
    private ChannelServiceImpl channelService;
    
    @Autowired
    private CompanyServiceImpl companyService;
    
    @Autowired
    private UserCodeService userCodeService;

    @Autowired
    private AuthUserAdMapper authUserAdMapper;

    /**
     * 广告下跌分析查询
     */
    @RequestMapping("analysis")
    public PageResponse<AdDeclineAnalysis> analysis(@DateTimeFormat(pattern = "yyyy-MM-dd") Date beforeStartDate,
                                                    @DateTimeFormat(pattern = "yyyy-MM-dd") Date beforeEndDate,
                                                    @DateTimeFormat(pattern = "yyyy-MM-dd") Date afterStartDate,
                                                    @DateTimeFormat(pattern = "yyyy-MM-dd") Date afterEndDate,
                                                    Long[] companyIds, Long[] adIds, Long[] channelIds,
                                                    String adName,
                                                    @RequestParam(defaultValue = "50") Integer minClickThreshold,
                                                    @RequestParam(defaultValue = "5") Integer minConvertThreshold,
                                                    @RequestParam(defaultValue = "1") Integer page,
                                                    @RequestParam(defaultValue = "100") Integer size,
                                                    String column, String order){
        
        log.info("decline analysis beforeStartDate:{} beforeEndDate:{} afterStartDate:{} afterEndDate:{} companyIds:{} adIds:{} channelIds:{} minClickThreshold:{} minConvertThreshold:{} page:{} size:{}",
                beforeStartDate, beforeEndDate, afterStartDate, afterEndDate, companyIds, adIds, channelIds, minClickThreshold, minConvertThreshold, page, size);
        
        IPage<AdDeclineAnalysis> pageInfo = advertisementReportService.getBaseMapper()
                .listAdDeclineAnalysis(new Page<>(page, size),
                        beforeStartDate, beforeEndDate, afterStartDate, afterEndDate,
                        Optional.ofNullable(companyIds).map(ids->Stream.of(ids).filter(id->id!=null&&id>0).distinct().collect(Collectors.toList())).orElse(null),
                        Optional.ofNullable(adIds).map(ids->Stream.of(ids).filter(id->id!=null&&id>0).distinct().collect(Collectors.toList())).orElse(null),
                        Optional.ofNullable(channelIds).map(ids->Stream.of(ids).filter(id->id!=null&&id>0).distinct().collect(Collectors.toList())).orElse(null),
                        adName,
                        minClickThreshold,
                        minConvertThreshold,
                        column != null ? toDbColumn(column) : null, "descending".equals(order) ? "desc" : "ascending".equals(order) ? "asc" : null
                );
        
        return PageResponse.success(pageInfo.getCurrent(),pageInfo.getSize(),pageInfo.getTotal(), pageInfo.getRecords());
    }
    
    /**
     * 导出下跌分析数据
     */
    @RequestMapping("export")
    public void export(@CookieValue("JSESSIONID") String JSessionId,
                      @DateTimeFormat(pattern = "yyyy-MM-dd") Date beforeStartDate,
                      @DateTimeFormat(pattern = "yyyy-MM-dd") Date beforeEndDate,
                      @DateTimeFormat(pattern = "yyyy-MM-dd") Date afterStartDate,
                      @DateTimeFormat(pattern = "yyyy-MM-dd") Date afterEndDate,
                      Long[] companyIds, Long[] adIds, Long[] channelIds,
                      String adName,
                      @RequestParam(defaultValue = "50") Integer minClickThreshold,
                      @RequestParam(defaultValue = "5") Integer minConvertThreshold,
                      String column, String order,
                      HttpServletResponse response) throws IOException {
        
        String userCode = userCodeService.getUserCode(JSessionId);
        List<Long> authAds = authUserAdMapper.listAdByUserCode(userCode);
        if (!authAds.isEmpty()) {
            adIds = authAds.toArray(new Long[]{});
        }
        
        log.info("decline export beforeStartDate:{} beforeEndDate:{} afterStartDate:{} afterEndDate:{} companyIds:{} adIds:{} channelIds:{} minClickThreshold:{} minConvertThreshold:{} userCode:{}", 
                beforeStartDate, beforeEndDate, afterStartDate, afterEndDate, companyIds, adIds, channelIds, minClickThreshold, minConvertThreshold, userCode);
        
        IPage<AdDeclineAnalysis> pageInfo = advertisementReportService.getBaseMapper()
                .listAdDeclineAnalysis(new Page<>(1, 1000),
                        beforeStartDate, beforeEndDate, afterStartDate, afterEndDate,
                        Optional.ofNullable(companyIds).map(ids->Stream.of(ids).filter(id->id!=null&&id>0).distinct().collect(Collectors.toList())).orElse(null),
                        Optional.ofNullable(adIds).map(ids->Stream.of(ids).filter(id->id!=null&&id>0).distinct().collect(Collectors.toList())).orElse(null),
                        Optional.ofNullable(channelIds).map(ids->Stream.of(ids).filter(id->id!=null&&id>0).distinct().collect(Collectors.toList())).orElse(null),
                        adName,
                        minClickThreshold,
                        minConvertThreshold,
                        column != null ? toDbColumn(column) : null, "descending".equals(order) ? "desc" : "ascending".equals(order) ? "asc" : null
                );
        
        String fileName = "广告下跌分析-" + LocalDateTime.now().format(DateUtils.yyyyMMdd_HHmmss);
        ExcelUtil.writeExcel(response, fileName, pageInfo.getRecords(), AdDeclineAnalysis.class);
    }
    
    private static String toDbColumn(String column) {
        StringBuilder sb = new StringBuilder();
        for (char c : column.toCharArray()) {
            if (c >= 'A' && c <= 'Z') {
                sb.append("_").append(Character.toLowerCase(c));
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
    
    @RequestMapping("adList")
    public Response adList(String userCode){
        List<Long> authAds = authUserAdMapper.listAdByUserCode(userCode);
        if (!authAds.isEmpty()) {
            return Response.success(advertisementService.listByIds(authAds));
        }
        return Response.success(advertisementService.lambdaQuery().ge(Advertisement::getStatus, 1).orderByDesc(Advertisement::getId).list());
    }
    
    @RequestMapping("channelList")
    public Response channelList(String userCode){
        List<Long> authAds = authUserAdMapper.listAdByUserCode(userCode);
        if (!authAds.isEmpty()) {
            return Response.success(Collections.emptyList());
        }
        return Response.success(channelService.lambdaQuery().ge(Channel::getStatus, 1).list());
    }
    
    @RequestMapping("companyList")
    public Response companyList(String userCode){
        List<Long> authAds = authUserAdMapper.listAdByUserCode(userCode);
        if (!authAds.isEmpty()) {
            return Response.success(Collections.emptyList());
        }
        return Response.success(companyService.lambdaQuery().ge(Company::getStatus, 1).list());
    }
    
}
