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
import java.util.*;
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
        ExcelUtil.writeExcelWithSummary(response, fileName, pageInfo.getRecords(), 
                AdReportOpen.class, this::calculateAdReportOpenSummary);
    }
    
    private Map<Integer, Object> calculateAdReportOpenSummary(List<AdReportOpen> data) {
        Map<Integer, Object> summary = new java.util.HashMap<>();
        
        // 参考前端 getSummaries 逻辑（514-562行）
        // 求和列
        long clickSum = data.stream().mapToLong(item -> item.getClickSum() != null ? item.getClickSum() : 0).sum();
        long deduplicateClickSum = data.stream().mapToLong(item -> item.getDeduplicateClickSum() != null ? item.getDeduplicateClickSum() : 0).sum();
        long convertSum = data.stream().mapToLong(item -> item.getConvertSum() != null ? item.getConvertSum() : 0).sum();
        long activate = data.stream().mapToLong(item -> item.getConvertActivate() != null ? item.getConvertActivate() : 0).sum();
        long register = data.stream().mapToLong(item -> item.getConvertRegister() != null ? item.getConvertRegister() : 0).sum();
        long day1 = data.stream().mapToLong(item -> item.getConvertDay1() != null ? item.getConvertDay1() : 0).sum();
        long pay = data.stream().mapToLong(item -> item.getConvertPay() != null ? item.getConvertPay() : 0).sum();
        long wake = data.stream().mapToLong(item -> item.getConvertWake() != null ? item.getConvertWake() : 0).sum();
        long day7 = data.stream().mapToLong(item -> item.getConvertDay7() != null ? item.getConvertDay7() : 0).sum();
        long order = data.stream().mapToLong(item -> item.getConvertOrder() != null ? item.getConvertOrder() : 0).sum();
        long diy = data.stream().mapToLong(item -> item.getConvertDiy() != null ? item.getConvertDiy() : 0).sum();
        
        // AdReportOpen实际导出列索引
        summary.put(7, clickSum);          // col 6 = 点击
        summary.put(8, deduplicateClickSum); // col 7 = 去重
        summary.put(9, convertSum);        // col 8 = 转化
        summary.put(10, activate);        // col 9 = 激活
        summary.put(11, register);         // col 10 = 注册
        summary.put(12, day1);            // col 11 = 次留
        summary.put(13, pay);              // col 12 = 付费
        summary.put(14, wake);             // col 13 = 唤醒
        summary.put(15, day7);             // col 14 = 周留
        summary.put(16, order);            // col 15 = 下单
        summary.put(17, diy);              // col 16 = 关键行为
        
        // 比率计算
        double convertRate = deduplicateClickSum != 0 ? Math.round(convertSum * 10000.0 / deduplicateClickSum) / 100.0 : 0;
        double activateRateVal = deduplicateClickSum != 0 ? Math.round(activate * 10000.0 / deduplicateClickSum) / 100.0 : 0;
        double registerRate = activate != 0 ? Math.round(register * 10000.0 / activate) / 100.0 : 0;
        double day1Rate = activate != 0 ? Math.round(day1 * 10000.0 / activate) / 100.0 : 0;
        double payRate = activate != 0 ? Math.round(pay * 10000.0 / activate) / 100.0 : 0;
        
        summary.put(18, convertRate);      // col 17 = 转化率
        summary.put(19, activateRateVal);  // col 18 = 激活率
        summary.put(20, registerRate);     // col 19 = 注册率
        summary.put(21, day1Rate);         // col 20 = 次留率
        summary.put(22, payRate);         // col 21 = 付费率
        
        return summary;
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
        ExcelUtil.writeExcelWithSummary(response, fileName, pageInfo.getRecords(), 
                AdReport.class, this::calculateAdReportSummary);
    }
    
    private Map<Integer, Object> calculateAdReportSummary(List<AdReport> data) {
        Map<Integer, Object> summary = new java.util.HashMap<>();
        
        // 求和列
        long clickSum = data.stream().mapToLong(item -> item.getClickSum() != null ? item.getClickSum() : 0).sum();
        long deduplicateClickSum = data.stream().mapToLong(item -> item.getDeduplicateClickSum() != null ? item.getDeduplicateClickSum() : 0).sum();
        long srcConvertSum = data.stream().mapToLong(item -> item.getSrcConvertSum() != null ? item.getSrcConvertSum() : 0).sum();
        long srcActivate = data.stream().mapToLong(item -> item.getSrcConvertActivate() != null ? item.getSrcConvertActivate() : 0).sum();
        long srcRegister = data.stream().mapToLong(item -> item.getSrcConvertRegister() != null ? item.getSrcConvertRegister() : 0).sum();
        long srcDay1 = data.stream().mapToLong(item -> item.getSrcConvertDay1() != null ? item.getSrcConvertDay1() : 0).sum();
        long srcPay = data.stream().mapToLong(item -> item.getSrcConvertPay() != null ? item.getSrcConvertPay() : 0).sum();
        double income = data.stream().mapToDouble(item -> item.getIncome() != null ? item.getIncome() : 0).sum();
        double expend = data.stream().mapToDouble(item -> item.getExpend() != null ? item.getExpend() : 0).sum();
        double profit = data.stream().mapToDouble(item -> item.getProfit() != null ? item.getProfit() : 0).sum();
        long srcWake = data.stream().mapToLong(item -> item.getSrcConvertWake() != null ? item.getSrcConvertWake() : 0).sum();
        long srcDay7 = data.stream().mapToLong(item -> item.getSrcConvertDay7() != null ? item.getSrcConvertDay7() : 0).sum();
        long srcOrder = data.stream().mapToLong(item -> item.getSrcConvertOrder() != null ? item.getSrcConvertOrder() : 0).sum();
        long srcDiy = data.stream().mapToLong(item -> item.getSrcConvertDiy() != null ? item.getSrcConvertDiy() : 0).sum();
        
        // 注意：EasyExcel的列索引从0开始，但Excel列是从1开始（A=1, B=2...）
        // 所以我们在写入时要用 colIndex + 1
        
        summary.put(7, clickSum);      // col 6 = 点击
        summary.put(8, deduplicateClickSum);  // col 7 = 去重
        summary.put(9, srcConvertSum);  // col 8 = 原转化
        summary.put(10, srcActivate);   // col 9 = 原激活
        summary.put(11, srcRegister);   // col 10 = 原注册
        summary.put(12, srcDay1);       // col 11 = 原次留
        summary.put(13, srcPay);        // col 12 = 原付费
        summary.put(14, srcWake);       // col 13 = 原唤醒
        summary.put(15, srcDay7);       // col 14 = 原周留
        summary.put(16, srcOrder);      // col 15 = 原下单
        summary.put(17, srcDiy);        // col 16 = 原关键行为
        
        // 比率计算
        double convertRate = deduplicateClickSum != 0 ? Math.round(srcConvertSum * 10000.0 / deduplicateClickSum) / 100.0 : 0;
        double activateRateVal = deduplicateClickSum != 0 ? Math.round(srcActivate * 10000.0 / deduplicateClickSum) / 100.0 : 0;
        double registerRate = srcActivate != 0 ? Math.round(srcRegister * 10000.0 / srcActivate) / 100.0 : 0;
        double day1Rate = srcActivate != 0 ? Math.round(srcDay1 * 10000.0 / srcActivate) / 100.0 : 0;
        double payRate = srcActivate != 0 ? Math.round(srcPay * 10000.0 / srcActivate) / 100.0 : 0;
        
        summary.put(18, convertRate);      // col 17 = 转化率
        summary.put(19, activateRateVal);   // col 18 = 激活率
        summary.put(20, registerRate);      // col 19 = 注册率
        summary.put(21, day1Rate);          // col 20 = 次留率
        summary.put(22, payRate);           // col 21 = 付费率
        
        return summary;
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
        List<Advertisement> result = advertisementService.lambdaQuery().ge(Advertisement::getStatus, 1).orderByDesc(Advertisement::getId).list();
        List<Map<String, Object>> listMap = result.stream().map(ad -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", ad.getId());
            map.put("adName", ad.getAdName());
            map.put("traceStatus", ad.getTraceStatus());
            return map;
        }).collect(Collectors.toList());
        return Response.success(listMap);
    }
    
    @RequestMapping("channelList")
    public Response channelList(String userCode){
        List<Long> authAds = authUserAdMapper.listAdByUserCode(userCode);
        if (!authAds.isEmpty()) {
            return Response.success(Collections.emptyList());
        }
        List<Channel> list = channelService.lambdaQuery().ge(Channel::getStatus, 1).list();
        List<Map<String, Object>> listMap = list.stream().map(channel -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", channel.getId());
            map.put("channelName", channel.getChannelName());
            return map;
        }).collect(Collectors.toList());
        return Response.success(listMap);
    }
    
    @RequestMapping("companyList")
    public Response companyList(String userCode){
        List<Long> authAds = authUserAdMapper.listAdByUserCode(userCode);
        if (!authAds.isEmpty()) {
            return Response.success(Collections.emptyList());
        }
        List<Company> list = companyService.lambdaQuery().ge(Company::getStatus, 1).list();
        List<Map<String, Object>> listMap = list.stream().map(company -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", company.getId());
            map.put("companyName", company.getCompanyName());
            return map;
        }).collect(Collectors.toList());
        return Response.success(listMap);
    }
    
}
