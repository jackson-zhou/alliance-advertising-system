package com.admanager.service;

import com.admanager.entity.Channel;
import com.admanager.entity.ClickRecord;
import com.admanager.entity.ConvertRecord;
import com.admanager.enums.ClickStatusEnum;
import com.admanager.enums.ConvertStatusEnum;
import com.admanager.repository.ClickRecordRepository;
import com.admanager.repository.ConvertRecordRepository;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.web.util.UriUtils;

import java.net.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 转化记录服务层
 * 模仿 ad-delivery 项目的转化逻辑
 */
@Service
public class ConvertRecordService {
    private static final Logger log = LoggerFactory.getLogger(ConvertRecordService.class);
    
    @Autowired
    private ConvertRecordRepository convertRecordRepository;
    
    @Autowired
    private ClickRecordRepository clickRecordRepository;
    
    @Autowired
    private ChannelService channelService;
    
    @Autowired
    private RestTemplate restTemplate;
    
    /**
     * 处理转化回调
     * 模仿 ad-delivery 的 processConvertCallback 逻辑
     */
    public ConvertRecord processConvertCallback(String clickId, String date, Map<String, Object> request) {
        try {
            // 1. 验证参数
            if (!isValidConvertParams(clickId, date)) {
                throw new IllegalArgumentException("无效的转化参数");
            }
            
            // 打印 request 参数
            System.out.println("=== Request 参数 ===");
            System.out.println("ClickId: " + clickId);
            System.out.println("Date: " + date);
            System.out.println("Request: " + request);
            System.out.println("====================");
            
            // 2. 查找点击记录
            ClickRecord clickRecord = clickRecordRepository.findById(clickId, date);
            if (clickRecord == null) {
                throw new IllegalArgumentException("点击记录不存在");
            }
            
            // 打印 clickRecord 的详细信息用于调试
            System.out.println("=== ClickRecord 详情 ===");
            System.out.println("ID: " + clickRecord.getId());
            System.out.println("AdId: " + clickRecord.getAdId());
            System.out.println("ChannelId: " + clickRecord.getChannelId());
            System.out.println("IP: " + clickRecord.getIp());
            System.out.println("MAC: " + clickRecord.getMac());
            System.out.println("Param: " + clickRecord.getParam());
            System.out.println("ClickUrl: " + clickRecord.getClickUrl());
            System.out.println("Status: " + clickRecord.getStatus());
            System.out.println("CreateTime: " + clickRecord.getCreateTime());
            System.out.println("=========================");
            
            // 3. 检查转化类型
            Integer convertType = determineConvertType(request);
            System.out.println("Detected convertType: " + convertType);
            if (convertType == null || convertType < 0) {
                System.out.println("无法确定转化类型，跳过处理");
                return null;
            }
            System.out.println("转化类型有效，继续处理");
            
        // 4. 检查是否已存在转化记录
        ConvertRecord existingRecord = convertRecordRepository.findByClickId(clickId);
        System.out.println("ExistingRecord: " + (existingRecord != null ? "存在" : "不存在"));
        
        // 5. 创建或更新转化记录
        ConvertRecord convertRecord;
        if (existingRecord != null) {
            System.out.println("进入更新现有记录分支");
            // 更新现有记录
            convertRecord = updateConvertRecord(existingRecord, clickRecord, request, convertType);
        } else {
            System.out.println("进入创建新记录分支");
            // 创建新记录
            convertRecord = createConvertRecord(clickRecord, request, convertType);
        }
        System.out.println("ConvertRecord 创建/更新完成");
            
            // 6. 保存转化记录
            convertRecord = convertRecordRepository.save(convertRecord);
            
            // 7. 如果是测试转化，立即执行回调
            boolean callbackSuccess = false;
            String callbackError = null;
            if (request.containsKey("testConvert")) {
                try {
                    callbackSuccess = sendCallbackDirectly(convertRecord);
                    if (!callbackSuccess) {
                        callbackError = "回调URL包含占位符或无效";
                    }
                } catch (Exception e) {
                    callbackError = e.getMessage();
                    System.err.println("执行回调异常: " + callbackError);
                }
                
                if (callbackSuccess) {
                    System.out.println("转化成功且回调已发送");
                } else {
                    System.out.println("转化成功但回调失败或跳过: " + callbackError);
                }
            }
            
            return convertRecord;
            
        } catch (Exception e) {
            System.err.println("处理转化回调失败: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("处理转化回调失败: " + e.getMessage(), e);
        }
    }
    
    /**
     * 验证转化参数
     */
    private boolean isValidConvertParams(String clickId, String date) {
        if (!StringUtils.hasText(clickId) || clickId.length() != 32) {
            return false;
        }
        
        if (!StringUtils.hasText(date) || date.length() != 8) {
            return false;
        }
        
        try {
            LocalDateTime.parse(date + "000000", java.time.format.DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
            return true;
        } catch (Exception e) {
            return false;
        }
    }
    
    /**
     * 创建转化记录
     * 模仿 ad-delivery 的 saveConvert 方法
     */
    private ConvertRecord createConvertRecord(ClickRecord clickRecord, Map<String, Object> request, Integer convertType) {
        ConvertRecord convertRecord = new ConvertRecord();
        
        convertRecord.setClickId(clickRecord.getId());
        convertRecord.setClickTime(clickRecord.getCreateTime());
        convertRecord.setChannelId(clickRecord.getChannelId());
        convertRecord.setAdId(clickRecord.getAdId());
        
        // 设置转化类型和状态
        convertRecord.setConvertType(convertType);
        convertRecord.setConvertStatus(ConvertStatusEnum.CONVERTED.getStatus());
        
        // 获取渠道信息
        Channel channel = channelService.getById(clickRecord.getChannelId());
        
        // 构建 jsonData
        JSONObject jsonData = new JSONObject();
        jsonData.put("ip", clickRecord.getIp());
        jsonData.put("mac", clickRecord.getMac());
        
        // 存储请求参数
        Map<String, Object> requestCopy = new HashMap<>(request);
        requestCopy.remove("date");
        requestCopy.remove("reportId");
        requestCopy.remove("testConvert");
        if (!requestCopy.isEmpty()) {
            jsonData.put("request", requestCopy);
        }
        
        // 存储转化类型信息
        if (convertType != null && convertType >= 0) {
            jsonData.put("convertType", convertType);
            // 尝试提取转化 key 和 value
            if (request.containsKey("eventType")) {
                jsonData.put("convertKey", "eventType");
                jsonData.put("convertValue", request.get("eventType"));
            }
        }
        
        // **关键：模仿 ad-delivery 的 callback 提取逻辑**
        String callback = null;
        
        System.out.println("=== 开始提取 callback ===");
        System.out.println("Channel: " + (channel != null ? channel.getChannelName() : "null"));
        System.out.println("Channel ID: " + (channel != null ? channel.getId() : "null"));
        System.out.println("Channel jsonData: " + (channel != null ? channel.getJsonData() : "null"));
        System.out.println("ClickRecord param: " + clickRecord.getParam());
        
        try {
            if (channel != null && StringUtils.hasText(channel.getJsonData())) {
                JSONObject channelJson = JSON.parseObject(channel.getJsonData());
                System.out.println("ChannelJson contains callbackUrl: " + channelJson.containsKey("callbackUrl"));
                
                // 如果 channelJson 有 callbackUrl 配置，存储整个 param_json
                if (channelJson.containsKey("callbackUrl")) {
                    // 将整个 param_json 作为 callback 存储
                    callback = clickRecord.getParam();
                    System.out.println("模式A：使用整个 param_json 作为 callback");
                    
                    // 同时将 clickParam 存储到 jsonData 中
                    if (StringUtils.hasText(clickRecord.getParam())) {
                        jsonData.put("clickParam", clickRecord.getParam());
                    }
                } else {
                    // 否则，从 param_json 中提取单个 callback 字段
                    if (StringUtils.hasText(clickRecord.getParam())) {
                        JSONObject paramJson = JSON.parseObject(clickRecord.getParam());
                        System.out.println("ParamJson: " + paramJson);
                        if (paramJson != null && paramJson.containsKey("callback")) {
                            callback = paramJson.getString("callback");
                            System.out.println("模式B：从 param_json 中提取 callback: " + callback);
                        } else {
                            System.out.println("ParamJson 中没有 callback 字段");
                        }
                    } else {
                        System.out.println("ClickRecord 的 param 为空");
                    }
                }
            } else {
                System.out.println("Channel 或 channelJsonData 为空，尝试从 param 中提取");
                // 如果没有渠道配置，尝试从 param 中提取
                callback = extractCallbackFromParam(clickRecord.getParam());
                System.out.println("从 param 提取的 callback: " + callback);
            }
        } catch (Exception e) {
            System.err.println("解析 channelJson 失败: " + e.getMessage());
            e.printStackTrace();
            // 降级：尝试从 param 中直接提取
            callback = extractCallbackFromParam(clickRecord.getParam());
        }
        
        System.out.println("最终 callback: " + callback);
        System.out.println("=== 提取 callback 结束 ===");
        
        convertRecord.setCallback(callback);
        convertRecord.setJsonData(jsonData.toJSONString());
        
        // 设置创建者信息
        convertRecord.setAdCreator("system");
        convertRecord.setChannelCreator("system");
        
        // 打印最终的 ConvertRecord
        System.out.println("=== 最终 ConvertRecord ===");
        System.out.println("ClickId: " + convertRecord.getClickId());
        System.out.println("Callback: " + convertRecord.getCallback());
        System.out.println("ConvertType: " + convertRecord.getConvertType());
        System.out.println("JsonData: " + convertRecord.getJsonData());
        System.out.println("========================");
        
        return convertRecord;
    }
    
    /**
     * 更新转化记录
     */
    private ConvertRecord updateConvertRecord(ConvertRecord existingRecord, ClickRecord clickRecord, 
                                             Map<String, Object> request, Integer convertType) {
        System.out.println("=== 开始更新 ConvertRecord ===");
        System.out.println("Existing ConvertRecord.callback: " + existingRecord.getCallback());
        System.out.println("Existing ConvertRecord.convertType: " + existingRecord.getConvertType());
        System.out.println("Existing ConvertRecord.jsonData: " + existingRecord.getJsonData());
        
        // 更新转化类型
        existingRecord.setConvertType(convertType);
        
        // 更新转化状态
        existingRecord.setConvertStatus(ConvertStatusEnum.CONVERTED.getStatus());
        
        // **关键：重新提取 callback URL**
        // 如果现有的 callback 为空，需要重新提取
        if (!StringUtils.hasText(existingRecord.getCallback())) {
            System.out.println("现有 callback 为空，重新提取");
            String newCallback = extractCallbackUrlFromClickRecord(clickRecord, existingRecord.getChannelId());
            if (StringUtils.hasText(newCallback)) {
                existingRecord.setCallback(newCallback);
                System.out.println("重新提取的 callback: " + newCallback);
            }
        } else {
            System.out.println("现有的 callback 不为空: " + existingRecord.getCallback());
        }
        
        System.out.println("更新后的 callback: " + existingRecord.getCallback());
        
        // 更新 JSON 数据
        try {
            JSONObject jsonData = StringUtils.hasText(existingRecord.getJsonData()) 
                ? JSON.parseObject(existingRecord.getJsonData())
                : new JSONObject();
            
            // 更新转化类型信息
            jsonData.put("convertType", convertType);
            if (request.containsKey("eventType")) {
                jsonData.put("convertKey", "eventType");
                jsonData.put("convertValue", request.get("eventType"));
            }
            
            // 添加新的请求记录
            Map<String, Object> requestCopy = new HashMap<>(request);
            requestCopy.remove("date");
            requestCopy.remove("reportId");
            requestCopy.remove("testConvert");
            
            Object existingRequest = jsonData.get("request");
            if (existingRequest instanceof List<?>) {
                @SuppressWarnings("unchecked")
                List<Object> requestList = (List<Object>) existingRequest;
                requestList.add(requestCopy);
            } else if (existingRequest != null) {
                jsonData.put("request", Arrays.asList(existingRequest, requestCopy));
            } else {
                jsonData.put("request", requestCopy);
            }
            
            existingRecord.setJsonData(jsonData.toJSONString());
            
        } catch (Exception e) {
            System.err.println("更新 jsonData 失败: " + e.getMessage());
        }
        
        existingRecord.setEditTime(LocalDateTime.now());
        existingRecord.setEditor("system");
        
        return existingRecord;
    }
    
    /**
     * 确定转化类型
     */
    private Integer determineConvertType(Map<String, Object> request) {
        // 从 request 中提取 testConvert 字段（这是前端传来的转化类型）
        if (request.containsKey("testConvert")) {
            return getIntegerValue(request.get("testConvert"));
        }
        
        // 检查各种转化类型标识
        if (request.containsKey("convertType")) {
            return getIntegerValue(request.get("convertType"));
        }
        
        // 检查激活
        if (request.containsKey("activate") || request.containsKey("activation")) {
            return 1;
        }
        
        // 检查注册
        if (request.containsKey("register") || request.containsKey("registration")) {
            return 2;
        }
        
        // 检查次留
        if (request.containsKey("day1") || request.containsKey("retention")) {
            return 3;
        }
        
        // 检查付费
        if (request.containsKey("pay") || request.containsKey("payment")) {
            return 4;
        }
        
        // 检查唤醒
        if (request.containsKey("wake") || request.containsKey("wakeup")) {
            return 0;
        }
        
        // 检查周留
        if (request.containsKey("day7") || request.containsKey("week_retention")) {
            return 5;
        }
        
        // 检查下单
        if (request.containsKey("order") || request.containsKey("purchase")) {
            return 6;
        }
        
        // 检查自定义
        if (request.containsKey("diy") || request.containsKey("custom")) {
            return 8;
        }
        
        return null; // 无法确定类型
    }
    
    /**
     * 从 param 中提取 callback URL
     */
    private String extractCallbackFromParam(String param) {
        if (!StringUtils.hasText(param)) {
            return null;
        }
        
        try {
            // 尝试解析为 JSON
            if (param.trim().startsWith("{")) {
                JSONObject paramJson = JSON.parseObject(param);
                if (paramJson != null && paramJson.containsKey("callback")) {
                    return paramJson.getString("callback");
                }
            }
            
            // 使用正则表达式提取
            Pattern pattern = Pattern.compile(
                "\"callback[_\"]*[^\"]*\":\\s*\"([^\"]+)\"",
                Pattern.CASE_INSENSITIVE
            );
            Matcher matcher = pattern.matcher(param);
            if (matcher.find()) {
                return matcher.group(1);
            }
        } catch (Exception e) {
            System.err.println("从 param 中提取 callback 失败: " + e.getMessage());
        }
        
        return null;
    }
    
    /**
     * 从点击记录的 clickUrl 中提取 callback 参数
     */
    private String extractCallbackFromClickUrl(String clickUrl) {
        if (!StringUtils.hasText(clickUrl)) {
            return null;
        }
        
        try {
            URI uri = URI.create(clickUrl);
            String query = uri.getQuery();
            if (query != null && query.contains("callback")) {
                Pattern pattern = Pattern.compile(
                    "(?:^|&)callback[=_]([^&]+)",
                    Pattern.CASE_INSENSITIVE
                );
                Matcher matcher = pattern.matcher(query);
                if (matcher.find()) {
                    return URLDecoder.decode(matcher.group(1), StandardCharsets.UTF_8);
                }
            }
        } catch (Exception e) {
            System.err.println("从 clickUrl 中提取 callback 失败: " + e.getMessage());
        }
        
        return null;
    }
    
    /**
     * 异步通知渠道
     */
    @Async("taskExecutor")
    public void asyncNotifyChannel(ConvertRecord convertRecord) {
        notifyChannel(convertRecord);
    }
    
    /**
     * 通知渠道
     */
    public void notifyChannel(ConvertRecord convertRecord) {
        // 检查转化状态
        if (convertRecord.getConvertStatus() != ConvertStatusEnum.CONVERTED.getStatus()) {
            System.out.println("转化状态不是已转化，跳过通知: " + convertRecord.getClickId());
            return;
        }
        
        // 检查是否有回调URL
        if (!StringUtils.hasText(convertRecord.getCallback())) {
            System.out.println("没有回调URL，跳过通知: " + convertRecord.getClickId());
            return;
        }
        
        try {
            // 发送HTTP回调
            boolean success = sendCallback(convertRecord);
            
            if (success) {
                // 更新状态为已通知
                updateNotificationStatus(convertRecord);
                System.out.println("异步通知成功: " + convertRecord.getClickId());
            } else {
                // 增加重试次数
                convertRecordRepository.incrementRetryTimes(convertRecord.getClickId());
                System.out.println("异步通知失败，增加重试次数: " + convertRecord.getClickId());
            }
            
        } catch (Exception e) {
            System.err.println("异步通知异常: " + convertRecord.getClickId() + ", 错误: " + e.getMessage());
            convertRecordRepository.incrementRetryTimes(convertRecord.getClickId());
        }
    }
    
    /**
     * 直接发送回调（用于测试转化）
     * 返回是否成功
     */
    private boolean sendCallbackDirectly(ConvertRecord convertRecord) {
        // 检查转化状态
        if (convertRecord.getConvertStatus() != ConvertStatusEnum.CONVERTED.getStatus()) {
            System.out.println("转化状态不是已转化，跳过通知: " + convertRecord.getClickId());
            return false;
        }
        
        // 检查是否有回调URL
        if (!StringUtils.hasText(convertRecord.getCallback())) {
            System.out.println("没有回调URL，跳过通知: " + convertRecord.getClickId());
            return false;
        }
        
        return sendCallback(convertRecord);
    }
    
    /**
     * 发送HTTP回调
     * 支持两种模式：
     * 1. 模式A：如果渠道配置了 callbackUrl 模板，则动态构建URL
     * 2. 模式B：如果没有配置，直接使用存储的 callback URL
     */
    private boolean sendCallback(ConvertRecord convertRecord) {
        try {
            String finalCallbackUrl = null;
            
            // 尝试获取渠道配置（可选，如果表不存在就跳过）
            try {
                Channel channel = channelService.getById(convertRecord.getChannelId());
                
                if (channel != null && StringUtils.hasText(channel.getJsonData())) {
                    try {
                        JSONObject channelJson = JSON.parseObject(channel.getJsonData());
                        
                        // 模式A：渠道配置了 callbackUrl 模板
                        if (channelJson.containsKey("callbackUrl")) {
                            finalCallbackUrl = buildDynamicCallbackUrl(channelJson, convertRecord);
                        }
                    } catch (Exception e) {
                        System.err.println("解析 channelJson 失败: " + e.getMessage());
                    }
                }
            } catch (Exception e) {
                // Channel 表不存在或查询失败，继续使用默认 callback
                System.err.println("查询 Channel 失败（可能表不存在），使用默认 callback: " + e.getMessage());
            }
            
            // 模式B：没有模板配置或查询失败，使用存储的 callback URL
            if (finalCallbackUrl == null) {
                finalCallbackUrl = convertRecord.getCallback();
            }
            
            if (!StringUtils.hasText(finalCallbackUrl)) {
                System.err.println("无法构建回调URL");
                return false;
            }
            
            // 检查 URL 中是否包含占位符（如 {{ATYPE}}, {{AVALUE}}）
            if (finalCallbackUrl.contains("{{ATYPE}}") || finalCallbackUrl.contains("{{AVALUE}}")) {
                System.out.println("检测到回调 URL 包含占位符，进行替换");
                
                // 从 jsonData 中获取转化类型
                String jsonData = convertRecord.getJsonData();
                if (StringUtils.hasText(jsonData)) {
                    try {
                        JSONObject json = JSON.parseObject(jsonData);
                        Integer convertType = json.getInteger("convertType");
                        
                        if (convertType != null) {
                            // 替换 {{ATYPE}} 为转化类型
                            finalCallbackUrl = finalCallbackUrl.replace("{{ATYPE}}", convertType.toString());
                            
                            // 替换 {{AVALUE}} 为转化类型的字符串值
                            String convertValue = getConvertValueString(convertType);
                            finalCallbackUrl = finalCallbackUrl.replace("{{AVALUE}}", convertValue);
                            
                            System.out.println("替换后的 URL: " + finalCallbackUrl);
                        }
                    } catch (Exception e) {
                        System.err.println("解析转化类型失败: " + e.getMessage());
                    }
                }
            }
            
            // 构建回调参数
            Map<String, Object> callbackParams = buildCallbackParams(convertRecord);
            
            // 发送HTTP请求
            try {
                String response = restTemplate.postForObject(finalCallbackUrl, callbackParams, String.class);
                log.info("回调URL: {}", finalCallbackUrl);
                log.info("回调响应: {}", response);
                return true;
            } catch (Exception e) {
                log.error("发送HTTP回调失败: {}", e.getMessage());
                return false;
            }
            
        } catch (Exception e) {
            log.error("发送回调失败: {}", e.getMessage(), e);
            return false;
        }
    }
    
    /**
     * 构建回调参数
     */
    private Map<String, Object> buildCallbackParams(ConvertRecord convertRecord) {
        Map<String, Object> params = new HashMap<>();
        
        // 基本参数
        params.put("clickId", convertRecord.getClickId());
        params.put("adId", convertRecord.getAdId());
        params.put("channelId", convertRecord.getChannelId());
        params.put("convertType", convertRecord.getConvertType());
        params.put("convertTime", convertRecord.getCreateTime());
        
        // 如果有JSON数据，解析并添加
        if (StringUtils.hasText(convertRecord.getJsonData())) {
            try {
                JSONObject jsonData = JSON.parseObject(convertRecord.getJsonData());
                if (jsonData != null) {
                    params.put("jsonData", jsonData);
                }
            } catch (Exception e) {
                System.err.println("解析JSON数据失败: " + e.getMessage());
            }
        }
        
        return params;
    }
    
    /**
     * 更新通知状态
     */
    private void updateNotificationStatus(ConvertRecord convertRecord) {
        try {
            // 更新转化记录状态为已通知
            convertRecordRepository.updateConvertStatus(convertRecord.getClickId(), 
                ConvertStatusEnum.NOTIFIED.getStatus());
            
            // 更新点击记录状态为已转化
            clickRecordRepository.updateClickStatus(convertRecord.getClickId(), 
                ClickStatusEnum.CONVERTED.getStatus());
            
        } catch (Exception e) {
            System.err.println("更新状态失败: " + e.getMessage());
        }
    }
    
    /**
     * 查询转化记录列表
     */
    public List<ConvertRecord> findConvertRecords(Map<String, Object> params) {
        return convertRecordRepository.findConvertRecords(params);
    }
    
    /**
     * 查询转化记录总数
     */
    public long countConvertRecords(Map<String, Object> params) {
        return convertRecordRepository.countConvertRecords(params);
    }
    
    /**
     * 根据clickId查询转化记录
     */
    public ConvertRecord findByClickId(String clickId) {
        return convertRecordRepository.findByClickId(clickId);
    }
    
    /**
     * 更新转化状态
     */
    public int updateConvertStatus(String clickId, Integer convertStatus) {
        return convertRecordRepository.updateConvertStatus(clickId, convertStatus);
    }
    
    /**
     * 增加重试次数
     */
    public int incrementRetryTimes(String clickId) {
        return convertRecordRepository.incrementRetryTimes(clickId);
    }
    
    /**
     * 安全获取Integer值
     */
    private Integer getIntegerValue(Object value) {
        if (value == null) return null;
        if (value instanceof Integer) return (Integer) value;
        if (value instanceof Number) return ((Number) value).intValue();
        try {
            return Integer.parseInt(value.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }
    
    /**
     * 构建动态回调URL（模式A：使用模板+占位符替换）
     * 模仿 ad-delivery 的 getCallbackUrl 方法
     */
    private String buildDynamicCallbackUrl(JSONObject channelJson, ConvertRecord convertRecord) {
        if (channelJson == null || !channelJson.containsKey("callbackUrl")) {
            return null;
        }
        
        try {
            // 1. 获取模板 URL
            String callbackUrl = channelJson.getString("callbackUrl");
            UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(callbackUrl);
            
            // 2. 解析之前存储的 param_json（存储在 convertRecord.getCallback() 中）
            JSONObject clickJson = JSON.parseObject(convertRecord.getCallback());
            
            // 3. 遍历模板的查询参数，替换占位符
            if (builder.build().getQueryParams() != null) {
                builder.build().getQueryParams().forEach((key, list) -> {
                    if (list != null && !list.isEmpty()) {
                        String value = list.get(0);
                        
                        // 检查是否为占位符格式（如 {__IP__}, {__IMEI__} 等）
                        if (isPlaceholderPattern(value)) {
                            String processedValue = processPlaceholder(key, value, clickJson);
                            if (processedValue != null) {
                                builder.replaceQueryParam(key, processedValue);
                            }
                        }
                    }
                });
            }
            
            return builder.build().toUriString();
            
        } catch (Exception e) {
            System.err.println("构建动态回调URL失败: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }
    
    /**
     * 检查是否为占位符格式
     * 支持格式：{__IP__}, {__TS__}, {__IMEI__} 等
     */
    private boolean isPlaceholderPattern(String value) {
        if (value == null || value.trim().isEmpty()) {
            return false;
        }
        
        value = value.toLowerCase();
        return value.contains("{") && value.contains("}") && (
            value.contains("__ip__") ||
            value.contains("__imei__") ||
            value.contains("__ts__") ||
            value.contains("__tms__") ||
            value.contains("__mac__") ||
            value.contains("__oaid__") ||
            value.contains("__ua__") ||
            value.contains("__callback__") ||
            value.contains("__uuid__")
        );
    }
    
    /**
     * 处理占位符，从 param_json 中提取对应的值
     */
    private String processPlaceholder(String key, String value, JSONObject clickJson) {
        if (clickJson == null) {
            return null;
        }
        
        value = value.toLowerCase();
        
        // 处理各种占位符
        if (value.contains("__ts__")) {
            return String.valueOf(System.currentTimeMillis() / 1000);
        }
        else if (value.contains("__tms__")) {
            return String.valueOf(System.currentTimeMillis());
        }
        else if (value.contains("__uuid__")) {
            return UUID.randomUUID().toString().replaceAll("-", "");
        }
        else if (value.contains("__ip__")) {
            return getParamFromJson(clickJson, key, "ip", "");
        }
        else if (value.contains("__mac__")) {
            return getParamFromJson(clickJson, key, "mac", "");
        }
        else if (value.contains("__imei__")) {
            return getParamFromJson(clickJson, key, "imei", "");
        }
        else if (value.contains("__oaid__")) {
            return getParamFromJson(clickJson, key, "oaid", "");
        }
        else if (value.contains("__ua__") || value.contains("__user_agent__")) {
            String ua = getParamFromJson(clickJson, key, "ua", "");
            return ua != null ? UriUtils.encode(ua, StandardCharsets.UTF_8) : "";
        }
        else if (value.contains("__callback__")) {
            String callback = getParamFromJson(clickJson, key, "callback", "");
            return callback != null ? UriUtils.encode(callback, StandardCharsets.UTF_8) : "";
        }
        else {
            // 通用占位符，从 param_json 中提取对应字段
            String paramKey = value.replace("{", "").replace("}", "").replace("__", "");
            return getParamFromJson(clickJson, key, paramKey, "");
        }
    }
    
    /**
     * 从 JSON 中获取参数值
     * 模仿 ad-delivery 的 getParam 方法
     */
    private String getParamFromJson(JSONObject paramJson, String key, String Key, String def) {
        if (paramJson == null) {
            return def;
        }
        
        // 尝试多种可能的键名
        String value = paramJson.getString(key);
        if (value != null && !value.isEmpty()) {
            return value;
        }
        
        value = paramJson.getString(Key);
        if (value != null && !value.isEmpty()) {
            return value;
        }
        
        // 尝试小写
        value = paramJson.getString(key.toLowerCase());
        if (value != null && !value.isEmpty()) {
            return value;
        }
        
        value = paramJson.getString(Key.toLowerCase());
        if (value != null && !value.isEmpty()) {
            return value;
        }
        
        return def;
    }
    
    /**
     * 从点击记录中提取 callback URL（用于更新时重新提取）
     */
    private String extractCallbackUrlFromClickRecord(ClickRecord clickRecord, Long channelId) {
        System.out.println(">>> extractCallbackUrlFromClickRecord");
        System.out.println("ChannelId: " + channelId);
        System.out.println("ClickRecord param: " + clickRecord.getParam());
        
        String callback = null;
        
        try {
            // 获取渠道信息
            Channel channel = channelService.getById(channelId);
            
            if (channel != null && StringUtils.hasText(channel.getJsonData())) {
                JSONObject channelJson = JSON.parseObject(channel.getJsonData());
                System.out.println("ChannelJson contains callbackUrl: " + channelJson.containsKey("callbackUrl"));
                
                // 如果 channelJson 有 callbackUrl 配置，存储整个 param_json
                if (channelJson.containsKey("callbackUrl")) {
                    // 将整个 param_json 作为 callback 存储
                    callback = clickRecord.getParam();
                    System.out.println("模式A：使用整个 param_json 作为 callback");
                } else {
                    // 否则，从 param_json 中提取单个 callback 字段
                    if (StringUtils.hasText(clickRecord.getParam())) {
                        JSONObject paramJson = JSON.parseObject(clickRecord.getParam());
                        System.out.println("ParamJson: " + paramJson);
                        if (paramJson != null && paramJson.containsKey("callback")) {
                            callback = paramJson.getString("callback");
                            System.out.println("模式B：从 param_json 中提取 callback: " + callback);
                        } else {
                            System.out.println("ParamJson 中没有 callback 字段");
                        }
                    } else {
                        System.out.println("ClickRecord 的 param 为空");
                    }
                }
            } else {
                System.out.println("Channel 或 channelJsonData 为空，尝试从 param 中提取");
                // 如果没有渠道配置，尝试从 param 中提取
                callback = extractCallbackFromParam(clickRecord.getParam());
                System.out.println("从 param 提取的 callback: " + callback);
            }
        } catch (Exception e) {
            System.err.println("解析 channelJson 失败: " + e.getMessage());
            e.printStackTrace();
            // 降级：尝试从 param 中直接提取
            callback = extractCallbackFromParam(clickRecord.getParam());
        }
        
        System.out.println("<<< extractCallbackUrlFromClickRecord, callback: " + callback);
        return callback;
    }
    
    /**
     * 获取转化类型的字符串值
     */
    private String getConvertValueString(Integer convertType) {
        if (convertType == null) {
            return "0";
        }
        
        switch (convertType) {
            case 0: return "wake";
            case 1: return "activate";
            case 2: return "register";
            case 3: return "day1";
            case 4: return "pay";
            case 5: return "day7";
            case 6: return "order";
            case 8: return "diy";
            default: return convertType.toString();
        }
    }
}
