package com.lwz.ads.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lwz.ads.mapper.entity.FinanceReportAd;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface FinanceReportAdMapper extends BaseMapper<FinanceReportAd> {
    
    @Select("select round(sum(convert_sum * in_price), 2) from finance_report_ad where month = #{month}")
    Double sumIncome(int month);
    
    @Select("select round(sum(actual_convert * actual_price), 2) from finance_report_ad where month = #{month}")
    Double sumActualIncome(int month);
    
    List<FinanceReportAd> listAdFinance(int month, Long[] companyIds, Long[] adIds);
    
    @Update("update finance_report_ad set status = status | 2 where month = #{month} and ad_id = #{adId}")
    int updateChannelAllCheck(int month, Long adId);
}
