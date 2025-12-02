package com.lwz.ads.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lwz.ads.bean.CountSum;
import com.lwz.ads.constant.Const;
import com.lwz.ads.constant.ConvertType;
import com.lwz.ads.mapper.AdvertisementReportMapper;
import com.lwz.ads.mapper.entity.Advertisement;
import com.lwz.ads.mapper.entity.AdvertisementReport;
import com.lwz.ads.mapper.entity.PromoteRecord;
import com.lwz.ads.service.IAdvertisementReportService;
import com.lwz.ads.util.Convert;
import com.lwz.ads.util.DateUtils;
import com.lwz.ads.util.RedisUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * <p>
 * 广告报表, 按日汇总 服务实现类
 * </p>
 *
 * @author lwz
 * @since 2020-01-30
 */
@Slf4j
@Service
public class AdvertisementReportServiceImpl extends ServiceImpl<AdvertisementReportMapper, AdvertisementReport> implements IAdvertisementReportService {

    @Autowired
    private ClickRecordServiceImpl clickRecordService;

    @Autowired
    private ConvertRecordServiceImpl convertRecordService;

    @Autowired
    private PromoteRecordServiceImpl promoteRecordService;
    
    @Autowired
    private AdvertisementServiceImpl advertisementService;

    @Autowired
    private RedisUtils redisUtils;

    @Override
    public void updateReportWithRedis() {

        calculateRedisReport();

    }

    private void calculateRedisReport() {
        Map<Long, AdvertisementReport> updateMap = new HashMap<>();
        LocalDateTime now = LocalDateTime.now();
        LocalDate nowDate = now.toLocalDate();
        String today = now.format(DateUtils.yyyyMMdd);

        redisUtils.execute(redis -> {
            redis.opsForHash().entries(String.format(Const.CLICK_DAY_AMOUNT, today)).forEach((pid, clickSum) -> {
                String[] arr = pid.toString().split("_");
                long adId = Convert.toLong(arr[0]);
                long channelId = Convert.toLong(arr[1]);
                Long reportId = getReportId(nowDate, adId, channelId);
                updateMap.compute(reportId, (id, report) -> Optional.ofNullable(report)
                        .orElseGet(() -> new AdvertisementReport().setId(reportId).setUpdateTime(now))
                        .setClickSum(Convert.toInt(clickSum)));
            });

            redis.opsForHash().entries(String.format(Const.CONVERT_DAY_AMOUNT, today)).forEach((pid, convertSum) -> {
                String[] arr = pid.toString().split("_");
                long adId = Convert.toLong(arr[0]);
                long channelId = Convert.toLong(arr[1]);
                Long reportId = getReportId(nowDate, adId, channelId);
                updateMap.compute(reportId, (id, report) -> Optional.ofNullable(report)
                        .orElseGet(() -> new AdvertisementReport().setId(reportId).setUpdateTime(now))
                        .setSrcConvertSum(Convert.toInt(convertSum)));
            });

            redis.opsForHash().entries(String.format(Const.CONVERT_DAY_ACTUAL_AMOUNT, today)).forEach((pid, actualConvertSum) -> {
                String[] arr = pid.toString().split("_");
                long adId = Convert.toLong(arr[0]);
                long channelId = Convert.toLong(arr[1]);
                Long reportId = getReportId(nowDate, adId, channelId);
                updateMap.compute(reportId, (id, report) -> Optional.ofNullable(report)
                        .orElseGet(() -> new AdvertisementReport().setId(reportId).setUpdateTime(now))
                        .setConvertSum(Convert.toInt(actualConvertSum)));
            });

            for (ConvertType convertType : ConvertType.values()) {
                redis.opsForHash().entries(String.format(Const.CONVERT_TYPE_DAY_AMOUNT, convertType.bit, today)).forEach((pid, convertTypeSum) -> {
                    String[] arr = pid.toString().split("_");
                    long adId = Convert.toLong(arr[0]);
                    long channelId = Convert.toLong(arr[1]);
                    Long reportId = getReportId(nowDate, adId, channelId);
                    AdvertisementReport item = updateMap.compute(reportId, (id, report) -> Optional.ofNullable(report)
                            .orElseGet(() -> new AdvertisementReport().setId(reportId).setUpdateTime(now)));
                    switch (convertType) {
                        case activate: item.setSrcConvertActivate(Convert.toInt(convertTypeSum)); break;
                        case register: item.setSrcConvertRegister(Convert.toInt(convertTypeSum)); break;
                        case day1: item.setSrcConvertDay1(Convert.toInt(convertTypeSum)); break;
                        case pay: item.setSrcConvertPay(Convert.toInt(convertTypeSum)); break;
                        case wake: item.setSrcConvertWake(Convert.toInt(convertTypeSum)); break;
                        case day7: item.setSrcConvertDay7(Convert.toInt(convertTypeSum)); break;
                        case order: item.setSrcConvertOrder(Convert.toInt(convertTypeSum)); break;
                        case submit: item.setSrcConvertSubmit(Convert.toInt(convertTypeSum)); break;
                        case diy: item.setSrcConvertDiy(Convert.toInt(convertTypeSum)); break;
                        case recall: item.setSrcConvertRecall(Convert.toInt(convertTypeSum)); break;
                    }
                });
            }
            
            for (ConvertType convertType : ConvertType.values()) {
                redis.opsForHash().entries(String.format(Const.CONVERT_TYPE_ACTUAL_DAY_AMOUNT, convertType.bit, today)).forEach((pid, convertTypeSum) -> {
                    String[] arr = pid.toString().split("_");
                    long adId = Convert.toLong(arr[0]);
                    long channelId = Convert.toLong(arr[1]);
                    Long reportId = getReportId(nowDate, adId, channelId);
                    AdvertisementReport item = updateMap.compute(reportId, (id, report) -> Optional.ofNullable(report)
                            .orElseGet(() -> new AdvertisementReport().setId(reportId).setUpdateTime(now)));
                    switch (convertType) {
                        case activate: item.setConvertActivate(Convert.toInt(convertTypeSum)); break;
                        case register: item.setConvertRegister(Convert.toInt(convertTypeSum)); break;
                        case day1: item.setConvertDay1(Convert.toInt(convertTypeSum)); break;
                        case pay: item.setConvertPay(Convert.toInt(convertTypeSum)); break;
                        case wake: item.setConvertWake(Convert.toInt(convertTypeSum)); break;
                        case day7: item.setConvertDay7(Convert.toInt(convertTypeSum)); break;
                        case order: item.setConvertOrder(Convert.toInt(convertTypeSum)); break;
                        case submit: item.setConvertSubmit(Convert.toInt(convertTypeSum)); break;
                        case diy: item.setConvertDiy(Convert.toInt(convertTypeSum)); break;
                        case recall: item.setConvertRecall(Convert.toInt(convertTypeSum)); break;
                    }
                });
            }

            redis.keys(String.format(Const.CLICK_DAY_ACTUAL_AMOUNT, today, "*")).forEach(key -> {
                String pid = key.substring(key.lastIndexOf(":") + 1);
                String[] arr = pid.toString().split("_");
                long adId = Convert.toLong(arr[0]);
                long channelId = Convert.toLong(arr[1]);
                Long reportId = getReportId(nowDate, adId, channelId);
                updateMap.compute(reportId, (id, report) -> Optional.ofNullable(report)
                        .orElseGet(() -> new AdvertisementReport().setId(reportId).setUpdateTime(now))
                        .setDeduplicateClickSum(Convert.toInt(redis.opsForSet().size(key))));
            });
        });

        if (updateMap.size() > 0) {
            updateBatchById(updateMap.values());
            log.info("updateTodayReport updateSize:{}", updateMap.size());
        }
    }

    @Override
    public void updateReportWithMySQL(LocalDate date) {

        calculateMySQLReport(date);

    }

    private void calculateMySQLReport(LocalDate date) {
        Map<Long, AdvertisementReport> updateMap = new HashMap<>();
        LocalDateTime now = LocalDateTime.now();

        List<CountSum> clickSumList = clickRecordService.getBaseMapper().countClickSum(date.format(DateUtils.yyyyMMdd));
        clickSumList.forEach(countSum -> {
            Long reportId = getReportId(date, countSum.getAdId(), countSum.getChannelId());
            updateMap.compute(reportId, (id, report) -> Optional.ofNullable(report)
                    .orElseGet(() -> new AdvertisementReport().setId(reportId).setUpdateTime(now))
                    .setClickSum(countSum.getCount()));
        });

        List<CountSum> deClickSumList = clickRecordService.getBaseMapper().countDeduplicateClickSum(date.format(DateUtils.yyyyMMdd));
        deClickSumList.forEach(countSum -> {
            Long reportId = getReportId(date, countSum.getAdId(), countSum.getChannelId());
            updateMap.compute(reportId, (id, report) -> Optional.ofNullable(report)
                    .orElseGet(() -> new AdvertisementReport().setId(reportId).setUpdateTime(now))
                    .setDeduplicateClickSum(countSum.getCount()));
        });

        List<CountSum> srcConvertSumList = convertRecordService.getBaseMapper().countSrcConvertSum(date.atStartOfDay(), date.atStartOfDay().plusDays(1));
        srcConvertSumList.forEach(countSum -> {
            Long reportId = getReportId(date, countSum.getAdId(), countSum.getChannelId());
            updateMap.compute(reportId, (id, report) -> Optional.ofNullable(report)
                    .orElseGet(() -> new AdvertisementReport().setId(reportId).setUpdateTime(now))
                    .setSrcConvertSum(countSum.getCount())
                    .setSrcConvertActivate(countSum.getActivate())
                    .setSrcConvertRegister(countSum.getRegister())
                    .setSrcConvertDay1(countSum.getDay1())
                    .setSrcConvertPay(countSum.getPay())
                    .setSrcConvertWake(countSum.getWake())
                    .setSrcConvertDay7(countSum.getDay7())
                    .setSrcConvertOrder(countSum.getOrder())
                    .setSrcConvertSubmit(countSum.getSubmit())
                    .setSrcConvertDiy(countSum.getDiy())
            );
        });

        List<CountSum> convertSumList = convertRecordService.getBaseMapper().countConvertSum(date.atStartOfDay(), date.atStartOfDay().plusDays(1));
        convertSumList.forEach(countSum -> {
            Long reportId = getReportId(date, countSum.getAdId(), countSum.getChannelId());
            updateMap.compute(reportId, (id, report) -> Optional.ofNullable(report)
                    .orElseGet(() -> new AdvertisementReport().setId(reportId).setUpdateTime(now))
                    .setConvertSum(countSum.getCount())
                    .setConvertActivate(countSum.getActivate())
                    .setConvertRegister(countSum.getRegister())
                    .setConvertDay1(countSum.getDay1())
                    .setConvertPay(countSum.getPay())
                    .setConvertWake(countSum.getWake())
                    .setConvertDay7(countSum.getDay7())
                    .setConvertOrder(countSum.getOrder())
                    .setConvertSubmit(countSum.getSubmit())
                    .setConvertDiy(countSum.getDiy())
            );
        });

        if (updateMap.size() > 0) {
            updateBatchById(updateMap.values());
            log.info("updateYesterdayReport updateSize:{}", updateMap.size());
        }
    }


    private Long getReportId(LocalDate adDate, Long adId, Long channelId) {
        AdvertisementReport report = lambdaQuery()
                .eq(AdvertisementReport::getAdId, adId)
                .eq(AdvertisementReport::getChannelId, channelId)
                .eq(AdvertisementReport::getAdDate, adDate).one();
        if (report != null) {
            return report.getId();
        }
        PromoteRecord promoteRecord = promoteRecordService.lambdaQuery().eq(PromoteRecord::getAdId, adId).one();
        Advertisement ad = advertisementService.getById(adId);
        AdvertisementReport save = new AdvertisementReport()
                .setAdDate(adDate)
                .setAdId(adId)
                .setChannelId(channelId)
                .setCompanyId(ad.getCompanyId())
                .setAdCreator(promoteRecord.getAdCreator())
                .setChannelCreator(promoteRecord.getChannelCreator())
                .setInPrice(promoteRecord.getInPrice())
                .setOutPrice(promoteRecord.getOutPrice())
                .setUpdateTime(LocalDateTime.now());
        save(save);
        return save.getId();
    }
}
