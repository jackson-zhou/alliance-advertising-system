package com.lwz.ads.service;

import com.lwz.ads.bean.RtaException;
import com.lwz.ads.bean.rta.*;
import com.lwz.ads.gen.BaiduRta;
import com.lwz.ads.gen.QttRta;
import com.lwz.ads.gen.SigmobRta;
import com.lwz.ads.service.rta.sigmob.SigmobRtaRequest;
import com.lwz.ads.gen.VivoRta;
import com.lwz.ads.gen.WeiboRta;
import com.lwz.ads.gen.XiMaRtaApi;

import com.lwz.ads.service.rta.*;
import com.lwz.ads.service.rta.channel.*;
import com.lwz.ads.util.Clock;
import lombok.extern.slf4j.Slf4j;
import okhttp3.ConnectionPool;
import okhttp3.OkHttpClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.OkHttp3ClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * @author liweizhou 2024/8/21
 */
@Slf4j
@Service
public class RtaService {

    public static final RestTemplate xiaomiRestTemplate;

    public static final RestTemplate huaweiRestTemplate;

    public static final RestTemplate honorRestTemplate;

    public static final RestTemplate wifiRestTemplate;

    public static final RestTemplate qttRestTemplate;

    public static final RestTemplate aliRestTemplate;

    public static final RestTemplate baiduRestTemplate;

    public static final RestTemplate youkuRestTemplate;
    public static final RestTemplate oppoRestTemplate;

    public static final RestTemplate wangyiyunyinyueRestTemplate;

    public static final RestTemplate sigmobRestTemplate;

    public static final RestTemplate huichuanRestTemplate;

    public static final RestTemplate ximalayaRestTemplate;

    public static final HttpHeaders protobufHeaders = new HttpHeaders();

    static {
        xiaomiRestTemplate = new RestTemplate(new OkHttp3ClientHttpRequestFactory(new OkHttpClient.Builder()
                .connectionPool(new ConnectionPool(300, 10, TimeUnit.MINUTES))
                .connectTimeout(200, TimeUnit.MILLISECONDS)
                .readTimeout(500, TimeUnit.MILLISECONDS)
                .build()));

        huaweiRestTemplate = new RestTemplate(new OkHttp3ClientHttpRequestFactory(new OkHttpClient.Builder()
                .connectionPool(new ConnectionPool(300, 10, TimeUnit.MINUTES))
                .connectTimeout(200, TimeUnit.MILLISECONDS)
                .readTimeout(90, TimeUnit.MILLISECONDS)
                .build()));

        honorRestTemplate = new RestTemplate(new OkHttp3ClientHttpRequestFactory(new OkHttpClient.Builder()
                .connectionPool(new ConnectionPool(300, 10, TimeUnit.MINUTES))
                .connectTimeout(200, TimeUnit.MILLISECONDS)
                .readTimeout(500, TimeUnit.MILLISECONDS)
                .build()));

        aliRestTemplate = new RestTemplate(new OkHttp3ClientHttpRequestFactory(new OkHttpClient.Builder()
                .connectionPool(new ConnectionPool(300, 10, TimeUnit.MINUTES))
                .connectTimeout(200, TimeUnit.MILLISECONDS)
                .readTimeout(500, TimeUnit.MILLISECONDS)
                .build()));

        wifiRestTemplate = new RestTemplate(new OkHttp3ClientHttpRequestFactory(new OkHttpClient.Builder()
                .connectionPool(new ConnectionPool(200, 10, TimeUnit.MINUTES))
                .connectTimeout(200, TimeUnit.MILLISECONDS)
                .readTimeout(500, TimeUnit.MILLISECONDS)
                .build()));

        qttRestTemplate = new RestTemplate(new OkHttp3ClientHttpRequestFactory(new OkHttpClient.Builder()
                .connectionPool(new ConnectionPool(200, 10, TimeUnit.MINUTES))
                .connectTimeout(200, TimeUnit.MILLISECONDS)
                .readTimeout(90, TimeUnit.MILLISECONDS)
                .build()));

        baiduRestTemplate = new RestTemplate(new OkHttp3ClientHttpRequestFactory(new OkHttpClient.Builder()
                .connectionPool(new ConnectionPool(200, 10, TimeUnit.MINUTES))
                .connectTimeout(200, TimeUnit.MILLISECONDS)
                .readTimeout(500, TimeUnit.MILLISECONDS)
                .build()));

        youkuRestTemplate = new RestTemplate(new OkHttp3ClientHttpRequestFactory(new OkHttpClient.Builder()
                .connectionPool(new ConnectionPool(200, 10, TimeUnit.MINUTES))
                .connectTimeout(200, TimeUnit.MILLISECONDS)
                .readTimeout(500, TimeUnit.MILLISECONDS)
                .build()));

        oppoRestTemplate = new RestTemplate(new OkHttp3ClientHttpRequestFactory(new OkHttpClient.Builder()
                .connectionPool(new ConnectionPool(200, 10, TimeUnit.MINUTES))
                .connectTimeout(200, TimeUnit.MILLISECONDS)
                .readTimeout(500, TimeUnit.MILLISECONDS)
                .build()));

        wangyiyunyinyueRestTemplate = new RestTemplate(new OkHttp3ClientHttpRequestFactory(new OkHttpClient.Builder()
                .connectionPool(new ConnectionPool(200, 10, TimeUnit.MINUTES))
                .connectTimeout(200, TimeUnit.MILLISECONDS)
                .readTimeout(500, TimeUnit.MILLISECONDS)
                .build()));

        sigmobRestTemplate = new RestTemplate(new OkHttp3ClientHttpRequestFactory(new OkHttpClient.Builder()
                .connectionPool(new ConnectionPool(200, 10, TimeUnit.MINUTES))
                .connectTimeout(200, TimeUnit.MILLISECONDS)
                .readTimeout(500, TimeUnit.MILLISECONDS)
                .build()));

        // 超级汇川RTA要求40ms内返回，配置超时时间为35ms
        huichuanRestTemplate = new RestTemplate(new OkHttp3ClientHttpRequestFactory(new OkHttpClient.Builder()
                .connectionPool(new ConnectionPool(300, 10, TimeUnit.MINUTES))
                .connectTimeout(200, TimeUnit.MILLISECONDS)
                .readTimeout(350, TimeUnit.MILLISECONDS)
                .build()));

        // 喜马拉雅RTA要求150ms内返回，配置超时时间为120ms
        ximalayaRestTemplate = new RestTemplate(new OkHttp3ClientHttpRequestFactory(new OkHttpClient.Builder()
                .connectionPool(new ConnectionPool(200, 10, TimeUnit.MINUTES))
                .connectTimeout(200, TimeUnit.MILLISECONDS)
                .readTimeout(120, TimeUnit.MILLISECONDS)
                .build()));

        MediaType protobuf = new MediaType("application", "x-protobuf");
        protobufHeaders.setContentType(protobuf);
        protobufHeaders.setAccept(Arrays.asList(protobuf));
    }

    @Autowired
    private WifiChannelHandler wifiChannelHandler;

    public Integer executeRtaWifi(WifiRtaReq rtaReq) {
        return executeRtaTemplate(wifiChannelHandler, rtaReq, wifiRestTemplate);
    }

    @Autowired
    private VivoChannelHandler vivoChannelHandler;

    public VivoRta.Response executeRtaVivo(VivoRta.Request rtaReq) {
        return executeRtaTemplate(vivoChannelHandler, rtaReq, qttRestTemplate);
    }

    @Autowired
    private QuttChannelHandler quttChannelHandler;

    public QttRta.RTAResponse executeRtaQtt(QttRtaExRequest extReq) {
        return executeRtaTemplate(quttChannelHandler, extReq, qttRestTemplate);
    }

    @Autowired
    private AliChannelHandler aliChannelHandler;

    public AliRtaResp executeRtaAli(AliRtaReq rtaReq, String rtaId) {
        rtaReq.setRtaId(rtaId);
        return executeRtaTemplate(aliChannelHandler, rtaReq, aliRestTemplate);
    }

    @Autowired
    private YoukuChannelHandler youkuChannelHandler;

    @Autowired
    private List<RtaAdHandler> rtaAdHandlerList;

    public YoukuRtaResp executeRtaYouku(YoukuRtaReq rtaReq) {
        return executeRtaTemplate(youkuChannelHandler, rtaReq, youkuRestTemplate);
    }

    @Autowired
    private OppoChannelHandler oppoChannelHandler;

    public OppoRtaResp executeRtaOppo(OppoRtaReq rtaReq) {
        return executeRtaTemplate(oppoChannelHandler, rtaReq, oppoRestTemplate);
    }

    @Autowired
    private BaiduChannelHandler baiduChannelHandler;

    public BaiduRta.RtaApiResponse executeRtaBaidu(String rtaId, BaiduRta.RtaApiRequest rtaReq) {
        // 利用废弃的字段来保存rtaId
        rtaReq = rtaReq.toBuilder().setDeviceIdMd5(rtaId).build();
        return executeRtaTemplate(baiduChannelHandler, rtaReq, baiduRestTemplate);
    }

    @Autowired
    private HonorChannelHandler honorChannelHandler;

    public HonorRtaResp executeRtaHonor(HonorRtaReq rtaReq) {
        return executeRtaTemplate(honorChannelHandler, rtaReq, honorRestTemplate);
    }

    @Autowired
    private XiaomiChannelHandler xiaomiChannelHandler;

    public XiaomiResp executeRtaXm(XiaomiRtaReq rtaReq) {
        return executeRtaTemplate(xiaomiChannelHandler, rtaReq, xiaomiRestTemplate);
    }

    @Autowired
    private HuaweiChannelHandler huaweiChannelHandler;

    public HwRtaResp executeRtaHuawei(HwRtaReq rtaReq, String id) {
        rtaReq.setHwId(id);
        return executeRtaTemplate(huaweiChannelHandler, rtaReq, huaweiRestTemplate);
    }

    public <T, R> R executeRtaTemplate(RtaChannelHandler<T, R> channelHandler, T rtaReq, RestTemplate restTemplate) {
        R resp = channelHandler.checkParam(rtaReq);
        if (resp != null) {
            return resp;
        }
        RtaRealReq rtaRealReq = channelHandler.toRtaRealReq(rtaReq);

        List<RtaIdResult> resultList = new ArrayList<>();
        for (RtaAdHandler adHandler : rtaAdHandlerList) {
            if (adHandler.supports(rtaRealReq)) {
                RtaSrcResult result = adHandler.requestRtaResult(rtaRealReq, restTemplate);
                if (result != null && result.getResultList() != null) {
                    resultList.addAll(result.getResultList());
                }
            }
        }

        return channelHandler.toRtaResp(rtaReq, new RtaSrcResult(resultList));
    }

    private boolean weiboMiRta(XiaomiRtaReq rtaReq, Clock clock) throws Exception {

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

        WeiboRta.Device.Builder device = WeiboRta.Device.newBuilder();
        if (rtaReq.getDidType() == 0) {
            device.setImeiMd5(rtaReq.getDid());
        } else if (rtaReq.getDidType() == 1) {
            device.setOaid(rtaReq.getDid());
        } else {
            throw new RtaException("didType未识别");
        }

        WeiboRta.RtaRequest.Builder req = WeiboRta.RtaRequest.newBuilder()
                .setId(rtaReq.getId())
                .setOs(WeiboRta.OS.OS_ANDROID)
                .setDevice(device)
        // .addAdInfo()
        ;

        String rtaUrl = "https://rta.biz.weibo.com/rtaApi";
        HttpEntity<byte[]> entity = new HttpEntity<>(req.build().toByteArray(), weiboHeader);
        ResponseEntity<byte[]> resp = xiaomiRestTemplate.postForEntity(rtaUrl, entity, byte[].class);
        WeiboRta.RtaResponseInfo rtaResp = WeiboRta.RtaResponseInfo.parseFrom(resp.getBody());

        return rtaResp.getCode() == 0 && rtaResp.getResultType() == 0;
    }

    @Autowired
    private WifiV2ChannelHandler wifiV2ChannelHandler;

    public WifiV2RtaResp executeRtaWifiV2(WifiV2RtaReq rtaReq) {
        return executeRtaTemplate(wifiV2ChannelHandler, rtaReq, wifiRestTemplate);
    }

    @Autowired
    private WangYiYunYinYueChannelHandler wangYiYunYinYueChannelHandler;

    public WangYiYunYinYueRtaResp executeRtaWangYiYunYinYue(WangYiYunYinYueRtaReq rtaReq) {
        return executeRtaTemplate(wangYiYunYinYueChannelHandler, rtaReq, wangyiyunyinyueRestTemplate);
    }

    @Autowired
    private SigmobChannelHandler sigmobChannelHandler;

    public SigmobRta.SigmobRtaResponse executeRtaSigmob(SigmobRtaRequest rtaReq) {
        return executeRtaTemplate(sigmobChannelHandler, rtaReq, sigmobRestTemplate);
    }

    @Autowired
    private HuichuanChannelHandler huichuanChannelHandler;

    public HuichuanRtaResp executeRtaHuichuan(HuichuanRtaReq rtaReq) {
        return executeRtaTemplate(huichuanChannelHandler, rtaReq, huichuanRestTemplate);
    }

    @Autowired
    private XimalayaChannelHandler ximalayaChannelHandler;

    public XiMaRtaApi.Response executeRtaXimalaya(XiMaRtaApi.Request rtaReq) {
        return executeRtaTemplate(ximalayaChannelHandler, rtaReq, ximalayaRestTemplate);
    }

}
