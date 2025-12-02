package com.lwz.ads.test;

import com.lwz.ads.gen.XiMaRtaApi;
import com.lwz.ads.service.rta.RtaRealReq;
import com.lwz.ads.service.rta.RtaIdResult;
import com.lwz.ads.service.rta.RtaSrcResult;
import com.lwz.ads.service.rta.ad.XiMaAdHandler;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.protobuf.ProtobufHttpMessageConverter;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.util.DigestUtils;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;

/**
 * 喜马拉雅RTA接口测试
 * @author liweizhou
 */
public class XiMaRtaTest {

    // 喜马拉雅RTA配置
    private static final String XIMALAYA_RTA_URL = "https://growth.ximalaya.com/growth-ad-feeds-rta-web/rta/std";
    private static final String SECRET_KEY = "ry3X6xvMY8I6CyDYJjdG";
    private static final String CHANNEL = "maochenghuaxun";
    private static final String RTA_ID = "101";

    public static void main(String[] args) {
        System.out.println("=== 喜马拉雅RTA接口测试 ===");
        
        // 测试protobuf格式
        System.out.println("\n=== 测试protobuf格式请求 ===");
        testXiMaRtaWithProtobuf();
        
        // 测试处理器
        System.out.println("\n=== 测试XiMaAdHandler ===");
        testXiMaAdHandler();
    }

    public static void testXiMaRtaWithProtobuf() {
        System.out.println("=== 测试protobuf格式请求 ===");
        try {
            RestTemplate restTemplate = new RestTemplate();
            // 仅使用Protobuf转换器，移除Jackson，避免其参与响应判定与日志
            List<HttpMessageConverter<?>> converters = restTemplate.getMessageConverters();
            converters.removeIf(c -> c instanceof MappingJackson2HttpMessageConverter);
            converters.add(0, new ProtobufHttpMessageConverter());
            
            // 构建protobuf请求
            XiMaRtaApi.Req request = buildProtobufRequest();
            
            // 设置请求头 - 使用protobuf格式
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(new MediaType("application", "x-protobuf"));
            headers.setAccept(Collections.singletonList(new MediaType("application", "x-protobuf")));
            
            // 发送请求
            HttpEntity<XiMaRtaApi.Req> entity = new HttpEntity<>(request, headers);
            String url = XIMALAYA_RTA_URL + "/" + CHANNEL;
            
            System.out.println("请求格式: application/x-protobuf");
            System.out.println("请求参数: " + request.toString());
            System.out.println("请求URL: " + url);
            
            // 发送请求
            ResponseEntity<XiMaRtaApi.Resp> response = restTemplate.postForEntity(url, entity, XiMaRtaApi.Resp.class);
            
            System.out.println("响应状态: " + response.getStatusCode());
            System.out.println("响应内容: " + response.getBody());
            
        } catch (Exception e) {
            System.err.println("请求失败: " + e.getMessage());
            e.printStackTrace();
        }
    }


    /**
     * 构建protobuf请求参数
     */
    private static XiMaRtaApi.Req buildProtobufRequest() {
        XiMaRtaApi.Req.Builder builder = XiMaRtaApi.Req.newBuilder();
        
        // 必填字段
        String reqId = "test_" + System.currentTimeMillis();
        builder.setId(reqId);
        builder.setRequestTime(System.currentTimeMillis());
        builder.addRtaIds(RTA_ID);
        builder.setOsType(XiMaRtaApi.OsType.ANDROID);
        builder.setChannel(CHANNEL);
        
        // 设备ID字段 - 使用测试数据
        builder.setOaid("39e4e7fe5903609dedc380abbe74cf15");

        // 生成签名
        String sign = generateProtobufSign(builder);
        builder.setSign(sign);
        
        return builder.build();
    }

    /**
     * 生成protobuf签名
     * 签名规则：md5(id+requestTime+channel+secretKey)
     */
    private static String generateProtobufSign(XiMaRtaApi.Req.Builder builder) {
        String id = builder.getId();
        long requestTime = builder.getRequestTime();
        String channel = builder.getChannel();
        
        String signString = id + requestTime + channel + SECRET_KEY;
        return DigestUtils.md5DigestAsHex(signString.getBytes(StandardCharsets.UTF_8));
    }


    public static void testXiMaAdHandler() {
        System.out.println("=== 测试XiMaAdHandler ===");
        
        try {
            XiMaAdHandler handler = new XiMaAdHandler();
            
            // 创建测试请求
            RtaRealReq rtaRealReq = new RtaRealReq();
            rtaRealReq.setReqId("test_handler_" + System.currentTimeMillis());

            rtaRealReq.setOaid("60938ef2716b980c12c2c287c6b2eeb8");
            
            // 调用处理器
            RtaSrcResult result = handler.requestRtaResult(rtaRealReq, new RestTemplate());
            
            System.out.println("处理器结果: " + result);
            
        } catch (Exception e) {
            System.err.println("处理器测试失败: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
