package com.lwz.ads.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lwz.ads.mapper.entity.FinanceReportChannel;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface FinanceReportChannelMapper extends BaseMapper<FinanceReportChannel> {
    
    @Select("select round(sum(convert_sum * out_price), 2) from finance_report_channel where month = #{month}")
    Double sumExpend(int month);
    
    @Select("select round(sum(actual_convert * actual_price), 2) from finance_report_channel where month = #{month}")
    Double sumActualExpend(int month);
    
    @Select("select * from finance_report_channel where month = #{month} and ad_id = #{adId}")
    List<FinanceReportChannel> listChannelFinance(@Param("month") int month, @Param("adId") Long adId);
}
