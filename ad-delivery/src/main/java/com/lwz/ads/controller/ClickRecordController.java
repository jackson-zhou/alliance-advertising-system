package com.lwz.ads.controller;

import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lwz.ads.bean.PageResponse;
import com.lwz.ads.bean.export.ClickRecordExport;
import com.lwz.ads.mapper.entity.Advertisement;
import com.lwz.ads.mapper.entity.Channel;
import com.lwz.ads.mapper.entity.ClickRecord;
import com.lwz.ads.service.impl.AdvertisementServiceImpl;
import com.lwz.ads.service.impl.ChannelServiceImpl;
import com.lwz.ads.service.impl.ClickRecordServiceImpl;
import com.lwz.ads.service.impl.CompanyServiceImpl;
import com.lwz.ads.util.DateUtils;
import com.lwz.ads.util.ExcelUtil;
import com.lwz.ads.util.IPUtils;
import com.lwz.ads.util.RedisUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.DigestUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @author liweizhou 2020/6/8
 */
@Slf4j
@RestController
@RequestMapping({"/clickRecord","/admin/api/clickRecord"})
public class ClickRecordController {

    public static final String SEARCH_CLICK_RECORD = "search_click_record";

    @Autowired
    private ClickRecordServiceImpl clickRecordService;

    @Autowired
    private CompanyServiceImpl companyService;

    @Autowired
    private ChannelServiceImpl channelService;

    @Autowired
    private AdvertisementServiceImpl advertisementService;

    @Autowired
    private RedisUtils redisUtils;

    @GetMapping
    public PageResponse<JSONObject> list(Long adId, String adName, Long channelId, String mac, String date, String ip, String id,
                                   HttpServletRequest request,
                                   @RequestParam(defaultValue = "1") long pageIndex,
                                   @RequestParam(defaultValue = "10") long pageSize) {
        String requestIp = IPUtils.getRealIp(request);
        log.info("list adId:{} adName:{} channelId:{} mac:{} date:{} ip:{}", adId, adName, channelId, mac, date, requestIp);

//        if (!IPUtils.isLocalhost(requestIp)) {
//            return PageResponse.empty();
//        }

        final String queryDate;
        if (StringUtils.isEmpty(date)) {
            queryDate = DateUtils.yyyyMMdd.format(LocalDate.now());
        } else {
            queryDate = date.replaceAll("[^0-9]", "");
        }

        if (StringUtils.hasLength(id)) {
            ClickRecord clickRecord = clickRecordService.getBaseMapper().selectByIdWithDate(id, queryDate);
            if (clickRecord == null) {
                return PageResponse.empty();
            }
            JSONObject item = buildItem(clickRecord, null, null);
            redisUtils.execute(redis->{
                redis.delete(SEARCH_CLICK_RECORD);
                redis.opsForHash().put(SEARCH_CLICK_RECORD, clickRecord.getId(), queryDate);
            });
            return PageResponse.success(1, 1, 1, Arrays.asList(item));
        }

        if (adId == null && StringUtils.isEmpty(adName) && StringUtils.isEmpty(id)) {
            return PageResponse.empty(400, "请提供广告ID或广告名称");
        }

        Page<ClickRecord> page = new Page<>(pageIndex, pageSize);

        String macMd5 = StringUtils.hasText(mac) ? DigestUtils.md5DigestAsHex(mac.getBytes()) : null;
        IPage<ClickRecord> pageInfo = clickRecordService.getBaseMapper().selectPageWithDate(page, adId, adName, channelId, mac, macMd5, ip, queryDate);

        List<Long> channelIds = pageInfo.getRecords().stream().map(ClickRecord::getChannelId).distinct().collect(Collectors.toList());
        List<Channel> channels = channelIds.isEmpty() ? Collections.emptyList() : channelService.listByIds(channelIds);
        Map<Long, String> channelNameMap = channels.stream().collect(Collectors.toMap(Channel::getId, Channel::getChannelName));
        List<Long> adIds = pageInfo.getRecords().stream().map(ClickRecord::getAdId).distinct().collect(Collectors.toList());
        Map<Long, String> adNameMap = adIds.isEmpty() ? Collections.emptyMap() : advertisementService.listByIds(adIds).stream().collect(Collectors.toMap(Advertisement::getId, Advertisement::getAdName));

        List<JSONObject> list = pageInfo.getRecords().stream()
                .map(item -> buildItem(item, channelNameMap.get(item.getChannelId()), adNameMap.get(item.getAdId())))
                .collect(Collectors.toList());

        redisUtils.execute(redis->{
            redis.delete(SEARCH_CLICK_RECORD);
            Map<String, String> map = pageInfo.getRecords().stream().collect(Collectors.toMap(ClickRecord::getId, c -> queryDate));
            redis.opsForHash().putAll(SEARCH_CLICK_RECORD, map);
        });

        return PageResponse.success(pageInfo.getCurrent(), pageInfo.getSize(), pageInfo.getTotal(), list);
    }

    private static JSONObject buildItem(ClickRecord clickRecord, String channelName, String adName) {
        JSONObject item = new JSONObject();
        item.put("id", clickRecord.getId());
        if (StringUtils.hasLength(adName)) {
            item.put("adId", clickRecord.getAdId()+"-"+ adName);
        } else {
            item.put("adId", clickRecord.getAdId());
        }
        if (StringUtils.hasLength(channelName)) {
            item.put("channelId", clickRecord.getChannelId()+"-"+channelName);
        } else {
            item.put("channelId", clickRecord.getChannelId());
        }
        item.put("createTime", clickRecord.getCreateTime().format(DateUtils.DEFAULT_FORMATTER));
        item.put("mac", clickRecord.getMac());
        item.put("ip", clickRecord.getIp());
        item.put("param", clickRecord.getParamJson());
        item.put("clickResp", clickRecord.getClickResp());
        item.put("clickUrl", clickRecord.getClickUrl());
        item.put("jsonData", clickRecord.getJsonData());
        item.put("status", clickRecord.getClickStatus());
        return item;
    }

    @GetMapping("/export")
    public void export(Long adId, String adName, Long channelId, String mac, String date, String ip, String id,
                      HttpServletRequest request, HttpServletResponse response) throws IOException {
        String requestIp = IPUtils.getRealIp(request);
        log.info("export adId:{} adName:{} channelId:{} mac:{} date:{} ip:{}", adId, adName, channelId, mac, date, requestIp);

        final String queryDate;
        if (StringUtils.isEmpty(date)) {
            queryDate = DateUtils.yyyyMMdd.format(LocalDate.now());
        } else {
            queryDate = date.replaceAll("[^0-9]", "");
        }

        // 检查广告ID或广告名称是否提供
        Advertisement ad = null;
        if (adId != null) {
            ad = advertisementService.getById(adId);
            if (ad == null) {
                response.setStatus(400);
                response.getWriter().write("广告ID不存在");
                return;
            }
        } else if (!StringUtils.hasLength(adName)) {
            response.setStatus(400);
            response.getWriter().write("请提供广告ID或广告名称");
            return;
        }

        // 设置最大导出数量为10000条
        Page<ClickRecord> page = new Page<>(1, 100000);

        String macMd5 = StringUtils.hasText(mac) ? DigestUtils.md5DigestAsHex(mac.getBytes()) : null;
        IPage<ClickRecord> pageInfo = clickRecordService.getBaseMapper().exportPageWithDate(page, adId, adName, channelId, mac, macMd5, ip, queryDate);

        List<Long> channelIds = pageInfo.getRecords().stream().map(ClickRecord::getChannelId).distinct().collect(Collectors.toList());
        List<Channel> channels = channelIds.isEmpty() ? Collections.emptyList() : channelService.listByIds(channelIds);
        Map<Long, String> channelNameMap = channels.stream().collect(Collectors.toMap(Channel::getId, Channel::getChannelName));
        List<Long> adIds = pageInfo.getRecords().stream().map(ClickRecord::getAdId).distinct().collect(Collectors.toList());
        Map<Long, String> adNameMap = advertisementService.listByIds(adIds).stream().collect(Collectors.toMap(Advertisement::getId, Advertisement::getAdName));


        // 转换为导出格式
        List<ClickRecordExport> exportList = pageInfo.getRecords().stream()
                .map(record -> convertToExport(record, channelNameMap.get(record.getChannelId()), adNameMap.get(record.getAdId())))
                .collect(Collectors.toList());

        // 导出Excel
        String fileName = "点击记录-" + LocalDateTime.now().format(DateUtils.yyyyMMdd_HHmmss);
        ExcelUtil.writeExcel(response, fileName, exportList, ClickRecordExport.class);
    }

    private ClickRecordExport convertToExport(ClickRecord clickRecord, String channelName, String adName) {
        ClickRecordExport export = new ClickRecordExport();
        export.setId(clickRecord.getId());

        if (StringUtils.hasLength(adName)) {
            export.setAdId(clickRecord.getAdId() + "-" + adName);
        } else {
            export.setAdId(String.valueOf(clickRecord.getAdId()));
        }

        if (StringUtils.hasLength(channelName)) {
            export.setChannelId(clickRecord.getChannelId() + "-" + channelName);
        } else {
            export.setChannelId(String.valueOf(clickRecord.getChannelId()));
        }

        export.setCreateTime(clickRecord.getCreateTime());
        export.setMac(clickRecord.getMac());
        export.setIp(clickRecord.getIp());

        // 转换状态码为文本
        switch (clickRecord.getClickStatus()) {
            case 0:
                export.setStatus("收到");
                break;
            case 1:
                export.setStatus("未转化");
                break;
            case 2:
                export.setStatus("已转化");
                break;
            case 3:
                export.setStatus("已核减");
                break;
            default:
                export.setStatus("未知");
        }

        return export;
    }
}
