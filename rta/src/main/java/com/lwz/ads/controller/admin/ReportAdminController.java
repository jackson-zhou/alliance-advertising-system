package com.lwz.ads.controller.admin;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lwz.ads.bean.PageResponse;
import com.lwz.ads.bean.Response;
import com.lwz.ads.bean.admin.AdReport;
import com.lwz.ads.bean.admin.AdReportOpen;
import com.lwz.ads.mapper.AuthUserAdMapper;
import com.lwz.ads.mapper.entity.Advertisement;
import com.lwz.ads.mapper.entity.Channel;
import com.lwz.ads.mapper.entity.Company;
import com.lwz.ads.service.SysConfigLoader;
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
 * @author liweizhou 2024/3/4
 */
@RestController
@Slf4j
@RequestMapping("/admin/api/report")
public class ReportAdminController {
    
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
    private SysConfigLoader sysConfigLoader;

    @Autowired
    private AuthUserAdMapper authUserAdMapper;

    @RequestMapping("adReportOpen")
    public PageResponse<AdReportOpen> adReportOpen(@CookieValue("JSESSIONID") String JSessionId,
                                                   @DateTimeFormat(pattern = "yyyy-MM-dd") Date beginDate,
                                                   @DateTimeFormat(pattern = "yyyy-MM-dd") Date endDate,
                                                   Long[] companyIds, Long[] adIds, Long[] channelIds,
                                                   String adName,
                                                   @RequestParam(defaultValue = "1") Integer page,
                                                   @RequestParam(defaultValue = "100") Integer size,
                                                   String column, String order){
        
        String userCode = userCodeService.getUserCode(JSessionId);
        List<Long> authAds = authUserAdMapper.listAdByUserCode(userCode);
        if (!authAds.isEmpty()) {
            adIds = authAds.toArray(new Long[]{});
        }
        
        log.info("adReportOpen beginDate:{} endDate:{} companyIds:{} adIds:{} channelIds:{} page:{} size:{} userCode:{}", beginDate, endDate, companyIds, adIds, channelIds, page, size, userCode);
        
        IPage<AdReportOpen> pageInfo = advertisementReportService.getBaseMapper()
                .listAdReportOpen(new Page<>(page, size),
                        beginDate, endDate,
                        Optional.ofNullable(companyIds).map(ids->Stream.of(ids).filter(id->id!=null&&id>0).distinct().collect(Collectors.toList())).orElse(null),
                        Optional.ofNullable(adIds).map(ids->Stream.of(ids).filter(id->id!=null&&id>0).distinct().collect(Collectors.toList())).orElse(null),
                        Optional.ofNullable(channelIds).map(ids->Stream.of(ids).filter(id->id!=null&&id>0).distinct().collect(Collectors.toList())).orElse(null),
                        adName,
                        column != null ? toDbColumn(column) : null, "descending".equals(order) ? "desc" : "ascending".equals(order) ? "asc" : null
                );
        
        return PageResponse.success(pageInfo.getCurrent(),pageInfo.getSize(),pageInfo.getTotal(), pageInfo.getRecords());
    }
    
    @RequestMapping("adReport")
    public PageResponse<AdReport> adReport(@CookieValue("JSESSIONID") String JSessionId,
                                           @DateTimeFormat(pattern = "yyyy-MM-dd") Date beginDate,
                                           @DateTimeFormat(pattern = "yyyy-MM-dd") Date endDate,
                                           Long[] companyIds, Long[] adIds, Long[] channelIds,
                                           String adName,
                                           @RequestParam(defaultValue = "1") Integer page,
                                           @RequestParam(defaultValue = "100") Integer size,
                                           String column, String order){
        
        String userCode = userCodeService.getUserCode(JSessionId);
        List<Long> authAds = authUserAdMapper.listAdByUserCode(userCode);
        if (!authAds.isEmpty()) {
            adIds = authAds.toArray(new Long[]{});
        }
        
        log.info("adReport beginDate:{} endDate:{} companyIds:{} adIds:{} channelIds:{} page:{} size:{} column:{} order:{} userCode:{}", beginDate, endDate, companyIds, adIds, channelIds, page, size, column, order, userCode);
        
        IPage<AdReport> pageInfo = advertisementReportService.getBaseMapper()
                .listAdReport(new Page<>(page, size),
                        beginDate, endDate,
                        Optional.ofNullable(companyIds).map(ids->Stream.of(ids).filter(id->id!=null&&id>0).distinct().collect(Collectors.toList())).orElse(null),
                        Optional.ofNullable(adIds).map(ids->Stream.of(ids).filter(id->id!=null&&id>0).distinct().collect(Collectors.toList())).orElse(null),
                        Optional.ofNullable(channelIds).map(ids->Stream.of(ids).filter(id->id!=null&&id>0).distinct().collect(Collectors.toList())).orElse(null),
                        adName,
                        column != null ? toDbColumn(column) : null, "descending".equals(order) ? "desc" : "ascending".equals(order) ? "asc" : null
                );
        
        return PageResponse.success(pageInfo.getCurrent(),pageInfo.getSize(),pageInfo.getTotal(), pageInfo.getRecords());
    }
    
    @RequestMapping("adReportOpenExport")
    public void adReportOpenExport(@CookieValue("JSESSIONID") String JSessionId,
                                   @DateTimeFormat(pattern = "yyyy-MM-dd") Date beginDate,
                                   @DateTimeFormat(pattern = "yyyy-MM-dd") Date endDate,
                                   Long[] companyIds, Long[] adIds, Long[] channelIds,
                                   String adName,
                                   @RequestParam(defaultValue = "1") Integer page,
                                   @RequestParam(defaultValue = "100") Integer size,
                                   String column, String order,
                                   HttpServletResponse response) throws IOException {
        
        String userCode = userCodeService.getUserCode(JSessionId);
        List<Long> authAds = authUserAdMapper.listAdByUserCode(userCode);
        if (!authAds.isEmpty()) {
            adIds = authAds.toArray(new Long[]{});
        }
        
        log.info("adReportOpenExport beginDate:{} endDate:{} companyIds:{} adIds:{} channelIds:{} page:{} size:{} userCode:{}", beginDate, endDate, companyIds, adIds, channelIds, page, size, userCode);
        
        IPage<AdReportOpen> pageInfo = advertisementReportService.getBaseMapper()
                .listAdReportOpen(new Page<>(1, 1000),
                        beginDate, endDate,
                        Optional.ofNullable(companyIds).map(ids->Stream.of(ids).filter(id->id!=null&&id>0).distinct().collect(Collectors.toList())).orElse(null),
                        Optional.ofNullable(adIds).map(ids->Stream.of(ids).filter(id->id!=null&&id>0).distinct().collect(Collectors.toList())).orElse(null),
                        Optional.ofNullable(channelIds).map(ids->Stream.of(ids).filter(id->id!=null&&id>0).distinct().collect(Collectors.toList())).orElse(null),
                        adName,
                        column != null ? toDbColumn(column) : null, "descending".equals(order) ? "desc" : "ascending".equals(order) ? "asc" : null
                );
        
        String fileName = "广告数据-" + LocalDateTime.now().format(DateUtils.yyyyMMdd_HHmmss);
        ExcelUtil.writeExcel(response, fileName, pageInfo.getRecords(), AdReportOpen.class);
    }
    
    @RequestMapping("adReportExport")
    public void adReportExport(@CookieValue("JSESSIONID") String JSessionId,
                               @DateTimeFormat(pattern = "yyyy-MM-dd") Date beginDate,
                               @DateTimeFormat(pattern = "yyyy-MM-dd") Date endDate,
                               Long[] companyIds, Long[] adIds, Long[] channelIds,
                               String adName,
                               @RequestParam(defaultValue = "1") Integer page,
                               @RequestParam(defaultValue = "100") Integer size,
                               String column, String order,
                               HttpServletResponse response) throws IOException {
        
        String userCode = userCodeService.getUserCode(JSessionId);
        List<Long> authAds = authUserAdMapper.listAdByUserCode(userCode);
        if (!authAds.isEmpty()) {
            adIds = authAds.toArray(new Long[]{});
        }
        
        log.info("adReportExport beginDate:{} endDate:{} companyIds:{} adIds:{} channelIds:{} page:{} size:{} column:{} order:{} userCode:{}", beginDate, endDate, companyIds, adIds, channelIds, page, size, column, order, userCode);
        
        IPage<AdReport> pageInfo = advertisementReportService.getBaseMapper()
                .listAdReport(new Page<>(1, 1000),
                        beginDate, endDate,
                        Optional.ofNullable(companyIds).map(ids->Stream.of(ids).filter(id->id!=null&&id>0).distinct().collect(Collectors.toList())).orElse(null),
                        Optional.ofNullable(adIds).map(ids->Stream.of(ids).filter(id->id!=null&&id>0).distinct().collect(Collectors.toList())).orElse(null),
                        Optional.ofNullable(channelIds).map(ids->Stream.of(ids).filter(id->id!=null&&id>0).distinct().collect(Collectors.toList())).orElse(null),
                        adName,
                        column != null ? toDbColumn(column) : null, "descending".equals(order) ? "desc" : "ascending".equals(order) ? "asc" : null
                );
        
        String fileName = "广告报表-" + LocalDateTime.now().format(DateUtils.yyyyMMdd_HHmmss);
        ExcelUtil.writeExcel(response, fileName, pageInfo.getRecords(), AdReport.class);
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
