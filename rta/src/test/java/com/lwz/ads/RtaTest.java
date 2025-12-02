package com.lwz.ads;

import com.google.protobuf.ByteString;
import com.google.protobuf.TextFormat;
import com.lwz.ads.bean.RtaException;
import com.lwz.ads.gen.*;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.DigestUtils;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.UUID;

/**
 * @author liweizhou 2024/8/21
 */
public class RtaTest {
    
    @Test
    public void testBaidu() throws Exception {
        HttpHeaders protobufHeaders = new HttpHeaders();
        MediaType protobuf = new MediaType("application", "x-protobuf");
        protobufHeaders.setContentType(protobuf);
        protobufHeaders.setAccept(Arrays.asList(protobuf));
        
        RestTemplate restTemplate = new RestTemplate();
        
        BaiduRta.RtaApiRequest rtaReq = BaiduRta.RtaApiRequest.newBuilder()
                .setQid(123)
                .setOsType(BaiduRta.OsType.ANDROID)
                .setDeviceIdMd5("")
                .setSignTime(System.currentTimeMillis())
                .setToken("token")
                .setDeviceInfo(BaiduRta.DeviceInfo.newBuilder().setOaid(ByteString.copyFromUtf8("e2ee3fc6a4b607b9")).build())
                .build();
        
        HttpEntity<byte[]> entity = new HttpEntity<>(rtaReq.toByteArray(), protobufHeaders);
        
        System.out.println(TextFormat.shortDebugString(rtaReq));
        
        // 测试URL，实际使用时请替换为测试环境地址
        String testBaseUrl = System.getProperty("test.base.url", "http://localhost:8080");
        ResponseEntity<byte[]> resp = restTemplate.postForEntity(testBaseUrl + "/rta/baidu/xima", entity, byte[].class);
        
        BaiduRta.RtaApiResponse rtaResp = BaiduRta.RtaApiResponse.parseFrom(resp.getBody());
        
        System.out.println(rtaResp);
    }

    @Test
    public void testWeibo() throws Exception {
        RestTemplate restTemplate = new RestTemplate();
        
        HttpHeaders weiboHeader = new HttpHeaders();
        MediaType protobuf = new MediaType("application", "x-protobuf");
        weiboHeader.setContentType(protobuf);
        weiboHeader.setAccept(Arrays.asList(protobuf));
        
        String rtaId = "200011";
        String token = "377503e10a25a4681ec023d3c9c5b0e4";
        long seconds = System.currentTimeMillis() / 1000;
        String sign = DigestUtils.md5DigestAsHex((rtaId + token + seconds).getBytes(StandardCharsets.UTF_8));
        weiboHeader.set("RtaID", rtaId);
        weiboHeader.set("Sign", sign);
        weiboHeader.set("Time", String.valueOf(seconds));
        
        WeiboRta.Device.Builder device = WeiboRta.Device.newBuilder()
                .setOaidMd5("acabd9329ce9c8d8396c24978b679ba9");
        
        WeiboRta.RtaRequest.Builder req = WeiboRta.RtaRequest.newBuilder()
                .setId(UUID.randomUUID().toString())
                .setOs(WeiboRta.OS.OS_ANDROID)
                .setDevice(device)
                .addAdInfo(WeiboRta.AdInfo.newBuilder().setFid("292").setDeliverId(rtaId))
                ;
        String rtaUrl = "https://rta.biz.weibo.com/rtaApi";
        HttpEntity<byte[]> entity = new HttpEntity<>(req.build().toByteArray(), weiboHeader);
        ResponseEntity<byte[]> resp = restTemplate.postForEntity(rtaUrl, entity, byte[].class);
        WeiboRta.RtaResponseInfo rtaResp = WeiboRta.RtaResponseInfo.parseFrom(resp.getBody());
    }
    
    @Test
    public void testKuai() throws Exception {
        String secretKey = "265b749132fe9e813b2fca16a7208d09";
        String id = UUID.randomUUID().toString();
        long requestTime = System.currentTimeMillis();
        String sign = DigestUtils.md5DigestAsHex((id + requestTime + secretKey).getBytes());
        
        KuaiRta.RtaRequest.Device.Builder device = KuaiRta.RtaRequest.Device.newBuilder();
        device.setOaidMd5("acabd9329ce9c8d8396c24978b679ba9");
        
        KuaiRta.RtaRequest.Builder rtaRequest = KuaiRta.RtaRequest.newBuilder()
                .setRequestId(id)
                .setChannel("懋诚华迅")
                .setRequestTime(requestTime)
                .setSign(sign)
                .setDevice(device)
                .addPromotionType("kwai_laxin")
                .addPromotionType("kwai_lite_laxin");
        
        // String rtaUrl = companyJson.getString("rta_url");
        String rtaUrl = "https://promotion-partner.kuaishou.com/rest/n/rta/kjb";
        
        HttpHeaders protobufHeaders = new HttpHeaders();
        MediaType protobuf = new MediaType("application", "x-protobuf");
        protobufHeaders.setContentType(protobuf);
        protobufHeaders.setAccept(Arrays.asList(protobuf));
        HttpEntity<byte[]> entity = new HttpEntity<>(rtaRequest.build().toByteArray(), protobufHeaders);
        RestTemplate restTemplate = new RestTemplate();
        ResponseEntity<byte[]> resp = restTemplate.postForEntity(rtaUrl, entity, byte[].class);
        
        MediaType contentType = resp.getHeaders().getContentType();
        if (MediaType.APPLICATION_JSON.equals(contentType)) {
            throw new RtaException("RTA请求失败");
        }
        
        KuaiRta.RtaResponse rtaResponse = KuaiRta.RtaResponse.parseFrom(resp.getBody());
    }
    
    @Test
    public void testKfy() throws Exception {
        String secretKey = "9d2f5h1j3l";
        String reqId = UUID.randomUUID().toString();
        long requestTime = System.currentTimeMillis();
        String sign = DigestUtils.md5DigestAsHex((reqId + requestTime + secretKey).getBytes());

        KfyRta.RtaRequest.Device.Builder device = KfyRta.RtaRequest.Device.newBuilder();
        device.setOaid("a7f54e6e-9278-4c14-b584-75b4e3026973");

        KfyRta.RtaRequest.Builder rtaRequest = KfyRta.RtaRequest.newBuilder()
                .setRequestId(reqId)
                .setChannel("BJYASJ")
                .setRequestTime(requestTime)
                .setSign(sign)
                .setDevice(device);
        rtaRequest.addPromotionType("kwai_laxin");
        rtaRequest.addPromotionType("kwai_laxin_vvvv");

        String rtaUrl = "https://promotion-partner.kuaishou.com/rest/n/rta/common/kfy";

        HttpHeaders protobufHeaders = new HttpHeaders();
        MediaType protobuf = new MediaType("application", "x-protobuf");
        protobufHeaders.setContentType(protobuf);
        protobufHeaders.setAccept(Arrays.asList(protobuf));
        HttpEntity<byte[]> entity = new HttpEntity<>(rtaRequest.build().toByteArray(), protobufHeaders);
        RestTemplate restTemplate = new RestTemplate();
        ResponseEntity<byte[]> resp = restTemplate.postForEntity(rtaUrl, entity, byte[].class);

        MediaType contentType = resp.getHeaders().getContentType();
        if (MediaType.APPLICATION_JSON.equals(contentType)) {
            throw new RtaException(resp.getBody()==null?"RTA请求失败":new String(resp.getBody()));
        }

        KfyRta.RtaResponse rtaResponse = KfyRta.RtaResponse.parseFrom(resp.getBody());
    }

    @Test
    public void testQtt() throws Exception {
        QttRta.RTARequest.Builder rtaReq = QttRta.RTARequest.newBuilder();
        rtaReq.setReqId(UUID.randomUUID().toString());
        rtaReq.setDevice(QttRta.Device.newBuilder()
                .addDevId(QttRta.DeviceId.newBuilder()
                        .setId(UUID.randomUUID().toString())
                        .setType(QttRta.DeviceIdType.OAID)
                        .setIsMd5(true)
                        .build())
                .build());

        // 测试URL，实际使用时请替换为测试环境地址
        String testBaseUrl = System.getProperty("test.base.url", "http://localhost:8080");
        String rtaUrl = testBaseUrl + "/rta/qtt/baidu";

        HttpHeaders protobufHeaders = new HttpHeaders();
        MediaType protobuf = new MediaType("application", "x-protobuf");
        protobufHeaders.setContentType(protobuf);
        protobufHeaders.setAccept(Arrays.asList(protobuf));
        HttpEntity<byte[]> entity = new HttpEntity<>(rtaReq.build().toByteArray(), protobufHeaders);
        RestTemplate restTemplate = new RestTemplate();
        ResponseEntity<byte[]> resp = restTemplate.postForEntity(rtaUrl, entity, byte[].class);
    }

    @Test
    public void testYouku() throws Exception {
        RestTemplate restTemplate = new RestTemplate();
        
        HttpHeaders youkuHeader = new HttpHeaders();
        // 优酷RTA使用application/octet-stream，不是protobuf
        youkuHeader.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        youkuHeader.setAccept(Arrays.asList(MediaType.APPLICATION_OCTET_STREAM));
        
        String secretKey = "ed63004f911a475f8b63dea717f414ea";
        String requestId = "rx2P8IZEFjNJ3ugtAvXBm5ozRqCMyh4D"; // 使用文档中的测试requestId
        long requestTime = System.currentTimeMillis();
        String imeiMd5 = "555cc8293bda4e439ec2d64ecf1fe776"; // 使用文档中的测试设备ID
        
        // 生成验签sign - 按照文档说明：将不为空的值按顺序拼接，然后URL编码，再MD5
        StringBuilder sb = new StringBuilder();
        sb.append(imeiMd5); // imeiMd5不为空
        sb.append(requestTime);
        sb.append(requestId);
        sb.append(secretKey);
        
        String sign;
        try {
            String encodedStr = java.net.URLEncoder.encode(sb.toString(), "UTF-8");
            sign = DigestUtils.md5DigestAsHex(encodedStr.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new RuntimeException("URL编码失败", e);
        }
        
        YoukuRta.YoukuRtaRequest.Builder req = YoukuRta.YoukuRtaRequest.newBuilder()
                .setRequestId(requestId)
                .setChannelId(301) // 测试渠道ID
                .setOsType(YoukuRta.OSType.ANDROID)
                .setImeiMd5(imeiMd5)
                .setRequestTime(requestTime)
                .setSign(sign)
                .setTest(1); // 测试模式
        
        String rtaUrl = "https://pre-youku-dsp.youku.com/openv2/bid";
        HttpEntity<byte[]> entity = new HttpEntity<>(req.build().toByteArray(), youkuHeader);
        ResponseEntity<byte[]> resp = restTemplate.postForEntity(rtaUrl, entity, byte[].class);
        
        System.out.println("请求参数: " + req.build());
        System.out.println("响应状态: " + resp.getStatusCode());
        System.out.println("响应头: " + resp.getHeaders());
        
        if (resp.getBody() != null && resp.getBody().length > 0) {
            YoukuRta.YoukuRtaResponse rtaResp = YoukuRta.YoukuRtaResponse.parseFrom(resp.getBody());
            System.out.println("优酷RTA响应: " + rtaResp);
        } else {
            System.out.println("响应体为空或null");
        }
    }
}
