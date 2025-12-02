package com.lwz.ads.controller.admin;

import com.lwz.ads.bean.Response;
import com.lwz.ads.bean.admin.*;
import com.lwz.ads.mapper.*;
import com.lwz.ads.mapper.entity.*;
import com.lwz.ads.service.UserTokenService;
import com.lwz.ads.util.Convert;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @author liweizhou 2024/5/6
 */
@RestController
@Slf4j
@RequestMapping("/admin/api/finance")
public class FinanceAdminController {
    
    @Autowired
    private FinanceReportAdMapper financeReportAdMapper;
    
    @Autowired
    private FinanceReportChannelMapper financeReportChannelMapper;
    
    @Autowired
    private AdvertisementReportMapper advertisementReportMapper;
    
    @Autowired
    private AdvertisementMapper advertisementMapper;
    
    @Autowired
    private ChannelMapper channelMapper;
    
    @Autowired
    private CompanyMapper companyMapper;
    
    @Autowired
    private UserTokenService userTokenService;
    
    @RequestMapping("/monthFinance")
    public Response<List<FinanceMonthVo>> monthFinance(int year, String userCode, String token) {
        if (!userTokenService.checkToken(userCode, token)) {
            return Response.fail(403, "请验证密码");
        }
        LocalDate now = LocalDate.now();
        if (year < 2024 || year > now.getYear()) {
            return Response.success();
        }
        List<FinanceMonthVo> list = new ArrayList<>();
        for (int month = 1; month <= 12; month++) {
            if (year > now.getYear() || year == now.getYear() && month >= now.getMonthValue()) {
                list.add(null);
                continue;
            }
            int yearMonth = year * 100 + month;
            Double income = financeReportAdMapper.sumIncome(yearMonth);
            if (income == null) {
                initMonthFinance(yearMonth, year, month);
            }
            income = financeReportAdMapper.sumIncome(yearMonth);
            if (income == null) {
                list.add(null);
                continue;
            }
            Double expend = financeReportChannelMapper.sumExpend(yearMonth);
            Double actualIncome = financeReportAdMapper.sumActualIncome(yearMonth);
            Double actualExpend = financeReportChannelMapper.sumActualExpend(yearMonth);
            FinanceMonthVo monthVo = new FinanceMonthVo();
            monthVo.setMonth(year + "年" + month + "月");
            monthVo.setIncome(income);
            monthVo.setExpend(expend);
            double profit = income - expend;
            monthVo.setProfit(String.format("%.2f", profit));
            monthVo.setActualIncome(actualIncome);
            monthVo.setActualExpend(actualExpend);
            double actualProfit = actualIncome - actualExpend;
            monthVo.setActualProfit(String.format("%.2f", actualProfit));
            monthVo.setSettleRate(String.format("%.2f", profit / actualProfit * 100));
            list.add(monthVo);
        }
        return Response.success(list);
    }
    
    private void initMonthFinance(int yearMonth, int year, int month) {
        String begin = year + "-" + month + "-1";
        String end = year + "-" + (month + 1) + "-1";
        List<AdMonthSum> adMonthSums = advertisementReportMapper.sumAdMonth(begin, end);
        List<ChannelMonthSum> channelMonthSums = advertisementReportMapper.sumChannelMonth(begin, end);
        for (AdMonthSum adMonthSum : adMonthSums) {
            FinanceReportAd item = getFinanceReportAd(yearMonth, adMonthSum);
            financeReportAdMapper.insert(item);
        }
        for (ChannelMonthSum channelMonthSum : channelMonthSums) {
            FinanceReportChannel item = getFinanceReportChannel(yearMonth, channelMonthSum);
            financeReportChannelMapper.insert(item);
        }
    }
    
    private static FinanceReportAd getFinanceReportAd(int yearMonth, AdMonthSum adMonthSum) {
        FinanceReportAd item = new FinanceReportAd();
        item.setMonth(yearMonth);
        item.setAdId(adMonthSum.getAdId());
        item.setCompanyId(adMonthSum.getCompanyId());
        item.setConvertSum(Convert.toLong(adMonthSum.getInConvert()));
        item.setInPrice(adMonthSum.getInPrice());
        item.setActualConvert(Convert.toLong(adMonthSum.getInConvert()));
        item.setActualPrice(adMonthSum.getInPrice());
        item.setStatus(0);
        item.setUpdateTime(new Date());
        item.setUpdateUser("admin");
        return item;
    }
    
    private static FinanceReportChannel getFinanceReportChannel(int yearMonth, ChannelMonthSum channelMonthSum) {
        FinanceReportChannel item = new FinanceReportChannel();
        item.setMonth(yearMonth);
        item.setAdId(channelMonthSum.getAdId());
        item.setChannelId(channelMonthSum.getChannelId());
        item.setConvertSum(Convert.toLong(channelMonthSum.getOutConvert()));
        item.setOutPrice(channelMonthSum.getOutPrice());
        item.setActualConvert(Convert.toLong(channelMonthSum.getOutConvert()));
        item.setActualPrice(channelMonthSum.getOutPrice());
        item.setStatus(0);
        item.setUpdateTime(new Date());
        item.setUpdateUser("admin");
        return item;
    }
    
    @RequestMapping("/listAdFinance")
    public Response<List<FinanceAdVo>> listAdFinance(int year, int month, Long[] companyIds, Long[] adIds, String contactName, String userCode, String token) {
        if (!userTokenService.checkToken(userCode, token)) {
            return Response.fail(403, "无权限");
        }
        if (year < 2024 || year > LocalDate.now().getYear()) {
            return Response.success();
        }
        int yearMonth = year * 100 + month;
        List<FinanceReportAd> financeReportAds = financeReportAdMapper.listAdFinance(yearMonth, companyIds, adIds);
        if (financeReportAds.isEmpty()) {
            return Response.success();
        }
        String contact = StringUtils.hasText(contactName) ? contactName.trim() : null;
        Map<Long, String> adNameMap = advertisementMapper.selectBatchIds(financeReportAds.stream().map(FinanceReportAd::getAdId).collect(Collectors.toList()))
                .stream().collect(Collectors.toMap(Advertisement::getId, Advertisement::getAdName));
        Map<Long, Company> companyMap = companyMapper.selectBatchIds(financeReportAds.stream().map(FinanceReportAd::getCompanyId).distinct().collect(Collectors.toList()))
                .stream().collect(Collectors.toMap(Company::getId, Function.identity()));
        List<FinanceAdVo> list = financeReportAds.stream()
                .filter(finance->{
                    if (contact != null && companyMap.containsKey(finance.getCompanyId())) {
                        return companyMap.get(finance.getCompanyId()).getContactName().contains(contact);
                    }
                    return true;
                })
                .map(finance -> {
                    FinanceAdVo item = new FinanceAdVo();
                    item.setId(finance.getId());
                    item.setMonth(year + "年" + month + "月");
                    item.setCompanyId(finance.getCompanyId());
                    Company company = companyMap.get(finance.getCompanyId());
                    if (company != null) {
                        item.setCompanyName(company.getCompanyName());
                        item.setContactName(company.getContactName());;
                    }
                    item.setAdId(finance.getAdId());
                    item.setAdName(adNameMap.get(finance.getAdId()));
                    item.setConvertSum(finance.getConvertSum());
                    item.setInPrice(finance.getInPrice());
                    item.setIncome(Double.valueOf(String.format("%.2f", finance.getConvertSum() * finance.getInPrice())));
                    item.setActualConvert(finance.getActualConvert());
                    item.setActualPrice(finance.getActualPrice());
                    item.setActualIncome(Double.valueOf(String.format("%.2f", finance.getActualConvert() * finance.getActualPrice())));
                    item.setStatus(finance.getStatus());
                    item.setUpdateTime(finance.getUpdateTime());
                    item.setUpdateUser(finance.getUpdateUser());
                    return item;
                }).collect(Collectors.toList());
        return Response.success(list);
    }
    
    @RequestMapping("/listChannelFinance")
    public Response<List<FinanceChannelVo>> listChannelFinance(int year, int month, Long adId, String userCode, String token) {
        if (!userTokenService.checkToken(userCode, token)) {
            return Response.fail(403, "无权限");
        }
        if (year < 2024 || year > LocalDate.now().getYear()) {
            return Response.success();
        }
        int yearMonth = year * 100 + month;
        List<FinanceReportChannel> financeReportChannels = financeReportChannelMapper.listChannelFinance(yearMonth, adId);
        if (financeReportChannels.isEmpty()) {
            return Response.success();
        }
        Map<Long, String> adNameMap = advertisementMapper.selectBatchIds(financeReportChannels.stream().map(FinanceReportChannel::getAdId).distinct().collect(Collectors.toList()))
                .stream().collect(Collectors.toMap(Advertisement::getId, Advertisement::getAdName));
        Map<Long, Channel> channelMap = channelMapper.selectBatchIds(financeReportChannels.stream().map(FinanceReportChannel::getChannelId).collect(Collectors.toList()))
                .stream().collect(Collectors.toMap(Channel::getId, Function.identity()));
        List<FinanceChannelVo> list = financeReportChannels.stream().map(finance -> {
            FinanceChannelVo item = new FinanceChannelVo();
            item.setId(finance.getId());
            item.setMonth(year + "年" + month + "月");
            item.setAdId(finance.getAdId());
            item.setAdName(adNameMap.get(finance.getAdId()));
            item.setChannelId(finance.getChannelId());
            Channel channel = channelMap.get(finance.getChannelId());
            if (channel != null) {
                item.setChannelName(channel.getChannelName());
                item.setContactName(channel.getContactName());
            }
            item.setConvertSum(finance.getConvertSum());
            item.setOutPrice(finance.getOutPrice());
            item.setExpend(Double.valueOf(String.format("%.2f", finance.getConvertSum() * finance.getOutPrice())));
            item.setActualConvert(finance.getActualConvert());
            item.setActualPrice(finance.getActualPrice());
            item.setActualExpend(Double.valueOf(String.format("%.2f", finance.getActualConvert() * finance.getActualPrice())));
            item.setStatus(finance.getStatus());
            item.setUpdateTime(finance.getUpdateTime());
            item.setUpdateUser(finance.getUpdateUser());
            return item;
        }).collect(Collectors.toList());
        return Response.success(list);
    }
    
    @PostMapping("/saveAdFinance")
    public Response<?> saveAdFinance(String userCode, @RequestBody FinanceAdVo vo) {
        FinanceReportAd adFinance = financeReportAdMapper.selectById(vo.getId());
        if (adFinance == null) {
            return Response.fail(400, "id不存在");
        }
        if (vo.getActualConvert() == null || vo.getActualConvert() < 0) {
            return Response.fail(400, "实际转化≥0");
        }
        if (vo.getActualPrice() == null || vo.getActualPrice() < 0) {
            return Response.fail(400, "实际价格≥0");
        }
        FinanceReportAd update = new FinanceReportAd();
        update.setId(vo.getId());
        update.setActualConvert(vo.getActualConvert());
        update.setActualPrice(vo.getActualPrice());
        update.setStatus(adFinance.getStatus() | 1);
        update.setUpdateTime(new Date());
        update.setUpdateUser(userCode);
        financeReportAdMapper.updateById(update);
        return Response.success();
    }
    
    @PostMapping("/saveChannelFinance")
    public Response<?> saveChannelFinance(String userCode, @RequestBody FinanceChannelVo vo) {
        FinanceReportChannel channelFinance = financeReportChannelMapper.selectById(vo.getId());
        if (channelFinance == null) {
            return Response.fail(400, "id不存在");
        }
        if (vo.getActualConvert() == null || vo.getActualConvert() < 0) {
            return Response.fail(400, "实际转化≥0");
        }
        if (vo.getActualPrice() == null || vo.getActualPrice() < 0) {
            return Response.fail(400, "实际价格≥0");
        }
        FinanceReportChannel update = new FinanceReportChannel();
        update.setId(vo.getId());
        update.setActualConvert(vo.getActualConvert());
        update.setActualPrice(vo.getActualPrice());
        update.setStatus(channelFinance.getStatus() | 1);
        update.setUpdateTime(new Date());
        update.setUpdateUser(userCode);
        financeReportChannelMapper.updateById(update);
        
        List<FinanceReportChannel> financeReportChannels = financeReportChannelMapper.listChannelFinance(channelFinance.getMonth(), channelFinance.getAdId());
        if (financeReportChannels.stream().allMatch(item -> item.getStatus() == 1)) {
            financeReportAdMapper.updateChannelAllCheck(channelFinance.getMonth(), channelFinance.getAdId());
        }
        return Response.success();
    }
    
    @PostMapping("/validate")
    public Response<String> validate(String userCode, String code) {
        String token = userTokenService.genToken(userCode, code);
        if (token == null) {
            return Response.fail(403, "密码有误");
        }
        // TODO: userCode取不到问题
        return Response.success(token);
    }
    
}
