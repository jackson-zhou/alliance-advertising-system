package com.admanager.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 广告投放校验服务
 * 用于校验广告投放详情中的 trace_url、expose_url 和 deep_link 参数
 */
@Service
public class AdPromotionValidationService {

    private final JdbcTemplate adsJdbcTemplate;

    public AdPromotionValidationService(@Qualifier("adsJdbcTemplate") JdbcTemplate adsJdbcTemplate) {
        this.adsJdbcTemplate = adsJdbcTemplate;
    }

    /**
     * 校验结果类
     */
    public static class ValidationResult {
        private boolean valid;
        private List<ValidationError> errors;

        public ValidationResult() {
            this.errors = new ArrayList<>();
        }

        public boolean isValid() {
            return valid;
        }

        public void setValid(boolean valid) {
            this.valid = valid;
        }

        public List<ValidationError> getErrors() {
            return errors;
        }

        public void setErrors(List<ValidationError> errors) {
            this.errors = errors;
        }

        public void addError(ValidationError error) {
            this.errors.add(error);
            this.valid = false;
        }
    }

    /**
     * 校验错误信息类
     */
    public static class ValidationError {
        private String field;
        private String paramName;
        private String expectedValue;
        private String actualValue;
        private String errorMessage;
        private String errorPosition; // URL 编码后的错误值位置，用于前端标红

        public ValidationError() {
        }

        public ValidationError(String field, String paramName, String expectedValue, String actualValue,
                String errorMessage) {
            this.field = field;
            this.paramName = paramName;
            this.expectedValue = expectedValue;
            this.actualValue = actualValue;
            this.errorMessage = errorMessage;
        }

        // Getters and Setters
        public String getField() {
            return field;
        }

        public void setField(String field) {
            this.field = field;
        }

        public String getParamName() {
            return paramName;
        }

        public void setParamName(String paramName) {
            this.paramName = paramName;
        }

        public String getExpectedValue() {
            return expectedValue;
        }

        public void setExpectedValue(String expectedValue) {
            this.expectedValue = expectedValue;
        }

        public String getActualValue() {
            return actualValue;
        }

        public void setActualValue(String actualValue) {
            this.actualValue = actualValue;
        }

        public String getErrorMessage() {
            return errorMessage;
        }

        public void setErrorMessage(String errorMessage) {
            this.errorMessage = errorMessage;
        }

        public String getErrorPosition() {
            return errorPosition;
        }

        public void setErrorPosition(String errorPosition) {
            this.errorPosition = errorPosition;
        }
    }

    /**
     * 执行校验
     *
     * @param companyId 广告主ID
     * @param channelId 媒体ID
     * @param traceUrl  监测链接
     * @param exposeUrl 曝光链接
     * @param deepLink  Deep Link
     * @return 校验结果
     */
    public ValidationResult validate(Long companyId, Long channelId, String traceUrl, String exposeUrl,
            String deepLink) {
        ValidationResult result = new ValidationResult();
        result.setValid(true);

        try {
            // 1. 查询 company 的 json_data
            String companyType = null;
            if (companyId != null) {
                String companyJsonData = getCompanyJsonData(companyId);
                if (StringUtils.hasText(companyJsonData)) {
                    try {
                        JSONObject companyJson = JSON.parseObject(companyJsonData);
                        companyType = companyJson.getString("type");
                    } catch (Exception e) {
                        System.err.println("解析 company json_data 失败: " + e.getMessage());
                    }
                }
            }

            // 2. 查询 channel 的 json_data
            String channelType = null;
            if (channelId != null) {
                String channelJsonData = getChannelJsonData(channelId);
                if (StringUtils.hasText(channelJsonData)) {
                    try {
                        JSONObject channelJson = JSON.parseObject(channelJsonData);
                        channelType = channelJson.getString("type");
                    } catch (Exception e) {
                        System.err.println("解析 channel json_data 失败: " + e.getMessage());
                    }
                }
            }

            if ("shangou".equals(companyType)) {
                checkShangouParams(companyType, channelType, traceUrl, exposeUrl, deepLink, result);
            }

        } catch (Exception e) {
            System.err.println("校验过程发生异常: " + e.getMessage());
            e.printStackTrace();
            ValidationError error = new ValidationError();
            error.setField("system");
            error.setErrorMessage("校验过程发生异常: " + e.getMessage());
            result.addError(error);
        }

        return result;
    }

    /**
     * 校验 URL 中的 click_id 参数
     */
    private void validateClickId(String url, String expectedValue, String fieldName, ValidationResult result) {
        if (!StringUtils.hasText(url)) {
            return;
        }
        try {
            // 解析 URL 参数
            String clickIdValue = extractUrlParam(url, "click_id");
            if (clickIdValue == null) {
                // 如果没有 click_id 参数，不算错误（可能不需要）
                return;
            }

            // 首先检查原始值是否等于期望值（期望URL中存储的是原始值，不是编码值）
            if (!expectedValue.equals(clickIdValue)) {
                // 如果原始值不匹配，尝试解码后比较
                String decodedValue;
                try {
                    decodedValue = URLDecoder.decode(clickIdValue, StandardCharsets.UTF_8.name());
                } catch (Exception e) {
                    decodedValue = clickIdValue;
                }
                
                // 如果解码后的值等于期望值，说明原始值是编码的，这是错误的
                if (expectedValue.equals(decodedValue)) {
                    ValidationError error = new ValidationError();
                    error.setField(fieldName);
                    error.setParamName("click_id");
                    error.setExpectedValue(expectedValue);
                    error.setActualValue(decodedValue);
                    error.setErrorMessage(String.format("%s 中的 click_id 参数值必须是 %s（不能是编码格式）",
                            fieldName.equals("trace_url") ? "媒体监测链接" : "媒体曝光链接", expectedValue));
                    error.setErrorPosition(clickIdValue); // 保存原始编码值用于前端标红
                    result.addError(error);
                } else {
                    // 解码后的值也不匹配，说明值本身错误
                    ValidationError error = new ValidationError();
                    error.setField(fieldName);
                    error.setParamName("click_id");
                    error.setExpectedValue(expectedValue);
                    error.setActualValue(decodedValue);
                    error.setErrorMessage(String.format("%s 中的 click_id 参数值必须是 %s",
                            fieldName.equals("trace_url") ? "媒体监测链接" : "媒体曝光链接", expectedValue));
                    error.setErrorPosition(clickIdValue); // 保存原始编码值用于前端标红
                    result.addError(error);
                }
            }
            // 如果原始值等于期望值，说明格式正确，不报错
        } catch (Exception e) {
            System.err.println("校验 click_id 失败: " + e.getMessage());
        }
    }

    /**
     * 校验 deep link 中的 clickid 参数
     */
    private void validateDeepLinkClickid(String deepLink, String expectedValue, ValidationResult result) {
        if (!StringUtils.hasText(deepLink)) {
            return;
        }
        try {
            System.out.println("[校验 deep link] 开始校验 deepLink: " + deepLink);
            System.out.println("[校验 deep link] 期望值: " + expectedValue);

            // 解析 deep link 参数
            String clickidValue = extractDeepLinkParam(deepLink, "clickid");
            System.out.println("[校验 deep link] 提取到的 clickidValue: " + clickidValue);

            if (clickidValue == null) {
                // 如果没有 clickid 参数，不算错误（可能不需要）
                System.out.println("[校验 deep link] 未找到 clickid 参数，跳过校验");
                return;
            }

            // 解码 URL 编码（如果已经被 decodeDeepLinkParam 解码过，这里可能不需要再次解码）
            String decodedValue;
            try {
                decodedValue = URLDecoder.decode(clickidValue, StandardCharsets.UTF_8.name());
            } catch (Exception e) {
                // 如果解码失败，使用原值
                decodedValue = clickidValue;
            }

            System.out.println("[校验 deep link] 解码后的值: " + decodedValue);
            System.out.println("[校验 deep link] 比较: expectedValue=" + expectedValue + ", decodedValue=" + decodedValue);

            // 比较值
            if (!expectedValue.equals(decodedValue)) {
                System.out.println("[校验 deep link] 校验失败，值不匹配");
                ValidationError error = new ValidationError();
                error.setField("deep_link");
                error.setParamName("clickid");
                error.setExpectedValue(expectedValue);
                error.setActualValue(decodedValue);
                error.setErrorMessage(String.format("deep link 中的 clickid 参数值必须是 %s", expectedValue));
                error.setErrorPosition(clickidValue); // 保存原始编码值用于前端标红
                result.addError(error);
            } else {
                System.out.println("[校验 deep link] 校验通过");
            }
        } catch (Exception e) {
            System.err.println("校验 deep link clickid 失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * 从 URL 中提取参数值
     */
    private String extractUrlParam(String url, String paramName) {
        try {
            // 处理普通 URL
            if (url.contains("?")) {
                String queryString = url.substring(url.indexOf("?") + 1);
                String[] params = queryString.split("&");
                for (String param : params) {
                    if (param.contains("=")) {
                        String[] keyValue = param.split("=", 2);
                        if (keyValue.length == 2 && paramName.equals(keyValue[0])) {
                            return keyValue[1];
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("提取 URL 参数失败: " + e.getMessage());
        }
        return null;
    }

    /**
     * 从 deep link 中提取参数值
     * Deep link 格式可能是:
     * tbopen://m.taobao.com/tbopen/index.html?&action=ali.open.nav&h5Url=https%3A%2F%2F...&clickid=__CLICKID__
     * 或者 clickid 可能在 h5Url 参数的值中（URL 编码），使用 ~ 分隔：clickid~__CLICKID__
     */
    private String extractDeepLinkParam(String deepLink, String paramName) {
        try {
            System.out.println("[提取参数] 开始提取参数: " + paramName + ", deepLink: " + deepLink);

            // 首先尝试在直接参数中查找（使用 = 分隔）
            Pattern pattern = Pattern.compile("[&?]" + Pattern.quote(paramName) + "=([^&]*)");
            Matcher matcher = pattern.matcher(deepLink);
            if (matcher.find()) {
                String value = matcher.group(1);
                System.out.println("[提取参数] 在直接参数中找到: " + value);
                return value;
            }

            // 如果没有找到，尝试在 h5Url 参数的值中查找（URL 编码的，使用 ~ 分隔）
            // 查找 h5Url 参数的值
            Pattern h5UrlPattern = Pattern.compile("[&?]h5Url=([^&]*)");
            Matcher h5UrlMatcher = h5UrlPattern.matcher(deepLink);
            if (h5UrlMatcher.find()) {
                String h5UrlValue = h5UrlMatcher.group(1);
                System.out.println("[提取参数] 找到 h5Url 参数值: " + h5UrlValue);

                // 解码 h5Url 的值
                String decodedH5Url = URLDecoder.decode(h5UrlValue, StandardCharsets.UTF_8.name());
                System.out.println("[提取参数] 解码后的 h5Url: " + decodedH5Url);

                // 在解码后的 h5Url 中查找 clickid~ 或 clickid=
                // 注意：需要匹配 clickid~ 或 clickid=，后面跟值，直到遇到 & 或 ~ 或字符串结束
                // 例如：clickid~__CLICKID__ 或 clickid=__CLICKID__
                Pattern clickidPattern = Pattern.compile(paramName + "[~=]([^&~]*)");
                Matcher clickidMatcher = clickidPattern.matcher(decodedH5Url);
                if (clickidMatcher.find()) {
                    String value = clickidMatcher.group(1);
                    System.out.println("[提取参数] 在 h5Url 中找到: " + value);
                    return value;
                }

                // 如果没找到，尝试查找 clickid%7E（URL编码的 ~）
                Pattern clickidEncodedPattern = Pattern.compile(paramName + "%7E([^&%]*)");
                Matcher clickidEncodedMatcher = clickidEncodedPattern.matcher(decodedH5Url);
                if (clickidEncodedMatcher.find()) {
                    String value = clickidEncodedMatcher.group(1);
                    System.out.println("[提取参数] 在 h5Url 中找到（编码格式）: " + value);
                    return value;
                }
            }

            System.out.println("[提取参数] 未找到参数: " + paramName);
        } catch (Exception e) {
            System.err.println("提取 deep link 参数失败: " + e.getMessage());
            e.printStackTrace();
        }
        return null;
    }

    /**
     * 查询 company 的 json_data
     */
    private String getCompanyJsonData(Long companyId) {
        try {
            String sql = "SELECT json_data FROM ads.company WHERE id = ?";
            List<Map<String, Object>> results = adsJdbcTemplate.queryForList(sql, companyId);
            if (!results.isEmpty() && results.get(0).get("json_data") != null) {
                return results.get(0).get("json_data").toString();
            }
        } catch (Exception e) {
            System.err.println("查询 company json_data 失败: " + e.getMessage());
        }
        return null;
    }

    /**
     * 查询 channel 的 json_data
     */
    private String getChannelJsonData(Long channelId) {
        try {
            String sql = "SELECT json_data FROM ads.channel WHERE id = ?";
            List<Map<String, Object>> results = adsJdbcTemplate.queryForList(sql, channelId);
            if (!results.isEmpty() && results.get(0).get("json_data") != null) {
                return results.get(0).get("json_data").toString();
            }
        } catch (Exception e) {
            System.err.println("查询 channel json_data 失败: " + e.getMessage());
        }
        return null;
    }

    /**
     * 修复 URL 中的 click_id 参数
     *
     * @param url            URL（trace_url 或 expose_url）
     * @param expectedValue  期望的 click_id 值
     * @return 修复后的 URL
     */
    public String fixUrl(String url, String expectedValue) {
        if (!StringUtils.hasText(url) || !StringUtils.hasText(expectedValue)) {
            return url;
        }

        try {
            // 检查 URL 中是否包含 click_id 参数
            Pattern pattern = Pattern.compile("([&?]click_id=)([^&]*)");
            Matcher matcher = pattern.matcher(url);

            if (matcher.find()) {
                // 找到 click_id 参数，直接替换为期望值（原始值，不编码）
                // URL参数值应该是原始格式，浏览器会自动处理编码
                String replacement = matcher.group(1) + expectedValue;
                return matcher.replaceFirst(Matcher.quoteReplacement(replacement));
            }

            // 如果没有找到 click_id 参数，尝试添加（在第一个 ? 后面）
            if (url.contains("?")) {
                return url + "&click_id=" + expectedValue;
            } else {
                return url + "?click_id=" + expectedValue;
            }
        } catch (Exception e) {
            System.err.println("修复 URL 失败: " + e.getMessage());
            e.printStackTrace();
            return url;
        }
    }

    /**
     * 根据期望值修复 deep link 中的 clickid 参数
     *
     * @param deepLink      Deep Link
     * @param expectedValue 期望的 clickid 值
     * @return 修复后的 deep link
     */
    public String fixDeepLinkByExpectedValue(String deepLink, String expectedValue) {
        if (!StringUtils.hasText(deepLink) || !StringUtils.hasText(expectedValue)) {
            return deepLink;
        }

        try {
            System.out.println("[修复] 开始修复 deep link，期望的 clickid: " + expectedValue);

            // 首先检查 clickid 是否在 h5Url 参数值内（使用 ~ 分隔）
            Pattern h5UrlPattern = Pattern.compile("([&?]h5Url=)([^&]*)");
            Matcher h5UrlMatcher = h5UrlPattern.matcher(deepLink);

            if (h5UrlMatcher.find()) {
                System.out.println("[修复] 找到 h5Url 参数");
                String h5UrlPrefix = h5UrlMatcher.group(1);
                String h5UrlValue = h5UrlMatcher.group(2);

                try {
                    // 解码 h5Url 的值
                    String decodedH5Url = URLDecoder.decode(h5UrlValue, StandardCharsets.UTF_8.name());
                    System.out.println("[修复] 解码后的 h5Url: " + decodedH5Url);

                    // 查找 clickid~ 或 clickid=
                    Pattern clickidPattern = Pattern.compile("clickid[~=]([^&~]*)");
                    Matcher clickidMatcher = clickidPattern.matcher(decodedH5Url);

                    if (clickidMatcher.find()) {
                        String oldClickid = clickidMatcher.group(1);
                        System.out.println("[修复] 在 h5Url 中找到 clickid: " + oldClickid);

                        // 替换 clickid 的值（保持原有的分隔符 ~ 或 =）
                        String newDecodedH5Url = clickidMatcher.replaceFirst(
                                "clickid" + decodedH5Url.charAt(clickidMatcher.start() + 7) + expectedValue);

                        System.out.println("[修复] 替换后的 h5Url: " + newDecodedH5Url);

                        // 重新编码 h5Url 的值
                        String newH5UrlValue = URLEncoder.encode(newDecodedH5Url, StandardCharsets.UTF_8.name());
                        System.out.println("[修复] 编码后的 h5Url: " + newH5UrlValue);

                        // 替换整个 h5Url 参数
                        String replacement = h5UrlPrefix + newH5UrlValue;
                        return h5UrlMatcher.replaceFirst(Matcher.quoteReplacement(replacement));
                    }
                } catch (Exception e) {
                    System.err.println("[修复] 处理 h5Url 失败: " + e.getMessage());
                    e.printStackTrace();
                }
            }

            // 如果没有在 h5Url 中找到，检查直接在 URL 参数中的 clickid（使用 = 分隔）
            Pattern directPattern = Pattern.compile("([&?])clickid=([^&]*)");
            Matcher directMatcher = directPattern.matcher(deepLink);

            if (directMatcher.find()) {
                System.out.println("[修复] 在直接参数中找到 clickid，替换为: " + expectedValue);
                String replacement = directMatcher.group(1) + "clickid=" + expectedValue;
                return directMatcher.replaceFirst(replacement);
            }

            System.out.println("[修复] 未找到 clickid 参数，无需修复");
            return deepLink;
        } catch (Exception e) {
            System.err.println("修复 deep link 失败: " + e.getMessage());
            e.printStackTrace();
            return deepLink;
        }
    }

    /**
     * 修复 deep link 中的 clickid 参数
     *
     * @param deepLink  Deep Link
     * @param companyId 广告主ID
     * @param channelId 媒体ID
     * @return 修复后的 deep link
     */
    public String fixDeepLink(String deepLink, Long companyId, Long channelId) {
        if (!StringUtils.hasText(deepLink) || channelId == null) {
            return deepLink;
        }

        try {
            // 查询 channel 的 json_data
            String channelJsonData = getChannelJsonData(channelId);
            if (!StringUtils.hasText(channelJsonData)) {
                return deepLink;
            }

            JSONObject channelJson = JSON.parseObject(channelJsonData);
            String channelType = channelJson.getString("type");

            String expectedClickid = null;
            if ("qutoutiao".equals(channelType)) {
                // 需要检查 company type 是否为 shangou
                if (companyId != null) {
                    String companyJsonData = getCompanyJsonData(companyId);
                    if (StringUtils.hasText(companyJsonData)) {
                        try {
                            JSONObject companyJson = JSON.parseObject(companyJsonData);
                            String companyType = companyJson.getString("type");
                            if ("shangou".equals(companyType)) {
                                expectedClickid = "__SID__";
                            }
                        } catch (Exception e) {
                            System.err.println("解析 company json_data 失败: " + e.getMessage());
                        }
                    }
                }
            } else if ("huawei".equals(channelType)) {
                expectedClickid = "__HWPPSLOGID__";
            } else if ("wyy".equals(channelType)) {
                expectedClickid = "__CLICKID__";
            }

            if (expectedClickid == null) {
                return deepLink;
            }

            System.out.println("[修复] 开始修复 deep link，期望的 clickid: " + expectedClickid);

            // 首先检查 clickid 是否在 h5Url 参数值内（使用 ~ 分隔）
            Pattern h5UrlPattern = Pattern.compile("([&?]h5Url=)([^&]*)");
            Matcher h5UrlMatcher = h5UrlPattern.matcher(deepLink);

            if (h5UrlMatcher.find()) {
                System.out.println("[修复] 找到 h5Url 参数");
                String h5UrlPrefix = h5UrlMatcher.group(1);
                String h5UrlValue = h5UrlMatcher.group(2);

                try {
                    // 解码 h5Url 的值
                    String decodedH5Url = URLDecoder.decode(h5UrlValue, StandardCharsets.UTF_8.name());
                    System.out.println("[修复] 解码后的 h5Url: " + decodedH5Url);

                    // 查找 clickid~ 或 clickid=
                    Pattern clickidPattern = Pattern.compile("clickid[~=]([^&~]*)");
                    Matcher clickidMatcher = clickidPattern.matcher(decodedH5Url);

                    if (clickidMatcher.find()) {
                        String oldClickid = clickidMatcher.group(1);
                        System.out.println("[修复] 在 h5Url 中找到 clickid: " + oldClickid);

                        // 替换 clickid 的值（保持原有的分隔符 ~ 或 =）
                        // 使用正则替换更安全
                        String newDecodedH5Url = clickidMatcher.replaceFirst(
                                "clickid" + decodedH5Url.charAt(clickidMatcher.start() + 7) + expectedClickid);

                        System.out.println("[修复] 替换后的 h5Url: " + newDecodedH5Url);

                        // 重新编码 h5Url 的值
                        String newH5UrlValue = URLEncoder.encode(newDecodedH5Url, StandardCharsets.UTF_8.name());
                        System.out.println("[修复] 编码后的 h5Url: " + newH5UrlValue);

                        // 替换整个 h5Url 参数
                        String replacement = h5UrlPrefix + newH5UrlValue;
                        return h5UrlMatcher.replaceFirst(Matcher.quoteReplacement(replacement));
                    }
                } catch (Exception e) {
                    System.err.println("[修复] 处理 h5Url 失败: " + e.getMessage());
                    e.printStackTrace();
                }
            }

            // 如果没有在 h5Url 中找到，检查直接在 URL 参数中的 clickid（使用 = 分隔）
            Pattern directPattern = Pattern.compile("([&?])clickid=([^&]*)");
            Matcher directMatcher = directPattern.matcher(deepLink);

            if (directMatcher.find()) {
                System.out.println("[修复] 在直接参数中找到 clickid，替换为: " + expectedClickid);
                String replacement = directMatcher.group(1) + "clickid=" + expectedClickid;
                return directMatcher.replaceFirst(replacement);
            }

            System.out.println("[修复] 未找到 clickid 参数，无需修复");
            return deepLink;
        } catch (Exception e) {
            System.err.println("修复 deep link 失败: " + e.getMessage());
            e.printStackTrace();
            return deepLink;
        }
    }

    /**
     * 校验公司类型为 "shangou" 时的参数
     *
     * @param companyType 公司类型
     * @param channelType 媒体类型
     * @param traceUrl    监测链接
     * @param exposeUrl   曝光链接
     * @param deepLink    Deep Link
     * @param result      校验结果
     */
    private void checkShangouParams(String companyType, String channelType, String traceUrl, String exposeUrl,
            String deepLink, ValidationResult result) {
        switch (channelType) {
            case "qutoutiao":
                // 校验 trace_url 中的 click_id
                validateClickId(traceUrl, "{sid}", "trace_url", result);
                validateClickId(exposeUrl, "{sid}", "expose_url", result);
                // 校验 deep_link 中的 clickid
                validateDeepLinkClickid(deepLink, "__SID__", result);
                break;
            case "huawei":
                validateDeepLinkClickid(deepLink, "__HWPPSLOGID__", result);
                break;
            case "wyy":
                validateDeepLinkClickid(deepLink, "__CLICKID__", result);
                break;
            case "kuai":
                // 校验 trace_url 中的 click_id
                validateClickId(traceUrl, "{llsid}", "trace_url", result);
                validateClickId(exposeUrl, "{llsid}", "expose_url", result);
                // 校验 deep_link 中的 clickid
                validateDeepLinkClickid(deepLink, "__LLSID__", result);
                break;
            default:
                break;
        }
    }
}
