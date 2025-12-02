package com.lwz.ads.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lwz.ads.bean.admin.*;
import com.lwz.ads.mapper.entity.AdvertisementReport;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.Date;
import java.util.List;

/**
 * <p>
 * 广告报表, 按日汇总 Mapper 接口
 * </p>
 *
 * @author lwz
 * @since 2020-01-30
 */
public interface AdvertisementReportMapper extends BaseMapper<AdvertisementReport> {
    
    IPage<AdReportOpen> listAdReportOpen(Page<AdReportOpen> page,
                                         @Param("beginDate") Date beginDate, @Param("endDate") Date endDate,
                                         @Param("companyIds") List<Long> companyIds,
                                         @Param("adIds") List<Long> adIds,
                                         @Param("channelIds") List<Long> channelIds,
                                         @Param("adName") String adName,
                                         @Param("column") String column,
                                         @Param("order") String order);
    
    IPage<AdReport> listAdReport(Page<AdReport> page,
                                 @Param("beginDate") Date beginDate, @Param("endDate") Date endDate,
                                 @Param("companyIds") List<Long> companyIds,
                                 @Param("adIds") List<Long> adIds,
                                 @Param("channelIds") List<Long> channelIds,
                                 @Param("adName") String adName,
                                 @Param("column") String column,
                                 @Param("order") String order);
    
    List<DateChartVo> listChart(@Param("beginDate") Date beginDate, @Param("endDate") Date endDate,
                                @Param("companyIds") List<Long> companyIds,
                                @Param("adIds") List<Long> adIds,
                                @Param("channelIds") List<Long> channelIds);

    IPage<AdDeclineAnalysis> listAdDeclineAnalysis(Page<AdDeclineAnalysis> page,
                                                   @Param("beforeStartDate") Date beforeStartDate,
                                                   @Param("beforeEndDate") Date beforeEndDate,
                                                   @Param("afterStartDate") Date afterStartDate,
                                                   @Param("afterEndDate") Date afterEndDate,
                                                   @Param("companyIds") List<Long> companyIds,
                                                   @Param("adIds") List<Long> adIds,
                                                   @Param("channelIds") List<Long> channelIds,
                                                   @Param("adName") String adName,
                                                   @Param("minClickThreshold") Integer minClickThreshold,
                                                   @Param("minConvertThreshold") Integer minConvertThreshold,
                                                   @Param("column") String column,
                                                   @Param("order") String order);
    
    List<AdChartVo> listAdChart(@Param("beginDate") Date beginDate, @Param("endDate") Date endDate,
                                @Param("companyIds") List<Long> companyIds,
                                @Param("adIds") List<Long> adIds,
                                @Param("channelIds") List<Long> channelIds);
    
    List<ChannelChartVo> listChannelChart(@Param("beginDate") Date beginDate, @Param("endDate") Date endDate,
                                          @Param("companyIds") List<Long> companyIds,
                                          @Param("adIds") List<Long> adIds,
                                          @Param("channelIds") List<Long> channelIds);
    
    List<AdMonthSum> sumAdMonth(@Param("begin") String begin, @Param("end") String end);
    
    List<ChannelMonthSum> sumChannelMonth(@Param("begin") String begin, @Param("end") String end);
    
    List<ChartStat> statByAd(LocalDate monthBegin, LocalDate monthEnd, List<Long> adIds, List<Long> channelIds);
    
    List<ChartStat> statByChannel(LocalDate monthBegin, LocalDate monthEnd, List<Long> adIds, List<Long> channelIds);
    
}
