package com.lwz.ads.controller;

import com.google.protobuf.TextFormat;
import com.lwz.ads.bean.rta.*;
import com.lwz.ads.gen.BaiduRta;
import com.lwz.ads.gen.QttRta;
import com.lwz.ads.gen.SigmobRta;
import com.lwz.ads.service.rta.sigmob.SigmobRtaRequest;
import com.lwz.ads.gen.XiMaRtaApi;
import com.lwz.ads.service.RtaService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

/**
 * @author liweizhou 2024/8/21
 */
@Slf4j
@RestController
public class RtaController {

    @Autowired
    private RtaService rtaService;

    @Value("${app.version:unknown}")
    private String appVersion;

    @Value("${app.build.time:unknown}")
    private String buildTime;

    @RequestMapping("/rta/xm")
    public XiaomiResp rtaxm(@RequestBody XiaomiRtaReq rtaReq){
        try {
            return rtaService.executeRtaXm(rtaReq);
        } catch (Exception e) {
            log.error("rtaxm kjb fail. rtaReq:{} err:{}", rtaReq, e.getMessage(), e);
            XiaomiResp resp = new XiaomiResp(500, "服务异常");
            XiaomiRtaResp rtaResp = new XiaomiRtaResp();
            rtaResp.setId(rtaReq.getId());
            rtaResp.setBidId(rtaReq.getId());
            resp.setBidResp(rtaResp);
            return resp;
        }
    }

    @RequestMapping(value={"/rta/baidu", "/rta/baidu/{rtaId}"}, consumes="application/x-protobuf", produces="application/x-protobuf")
    public BaiduRta.RtaApiResponse rtaBaidu(@PathVariable(required = false) String rtaId, @RequestBody BaiduRta.RtaApiRequest rtaReq) {
        try {
            return rtaService.executeRtaBaidu(rtaId, rtaReq);
        } catch (Exception e) {
            log.error("executeRtaBaidu fail. rtaReq:{} err:{}", TextFormat.shortDebugString(rtaReq), e.getMessage(), e);
            return BaiduRta.RtaApiResponse.newBuilder()
                    .setQid(rtaReq.getQid())
                    .setRes(BaiduRta.ResType.NONE)
                    .build();
        }
    }

    @RequestMapping("/rta/hw")
    public HwRtaResp rtahw(@RequestBody HwRtaReq rtaReq) {
        try {
            return rtaService.executeRtaHuawei(rtaReq, null);
        } catch (Exception e) {
            log.error("rtahw err:{}", e.getMessage(), e);
            return HwRtaResp.result(false);
        }
    }

    @RequestMapping("/rta/hw/ks")
    public HwRtaResp rtahwks(@RequestBody HwRtaReq rtaReq) {
        try {
            return rtaService.executeRtaHuawei(rtaReq, "ks");
        } catch (Exception e) {
            log.error("rtahw err:{}", e.getMessage(), e);
            return HwRtaResp.result(false);
        }
    }

    @RequestMapping({"/rta/honor"})
    public HonorRtaResp rtaHonor(@RequestBody HonorRtaReq rtaReq){
        try {
            return rtaService.executeRtaHonor(rtaReq);
        } catch (Exception e) {
            log.error("rtaHonor err:{}", e.getMessage(), e);
            return HonorRtaResp.result(false);
        }
    }

    @RequestMapping({"/rta/wifi"})
    public Integer rtaWifi(WifiRtaReq rtaReq){
        try {
            return rtaService.executeRtaWifi(rtaReq);
        } catch (Exception e) {
            log.error("rtaWifi err:{}", e.getMessage(), e);
            return 0;
        }
    }

    @RequestMapping({"/rta/wifi/v2"})
    public WifiV2RtaResp rtaWifiV2(WifiV2RtaReq rtaReq){
        try {
            return rtaService.executeRtaWifiV2(rtaReq);
        } catch (Exception e) {
            log.error("rtaWifi err:{}", e.getMessage(), e);
            return WifiV2RtaResp.error(500, "error");
        }
    }

    /**
     * 趣头条 RTA 接口
     * URL 格式：/rta/qtt/{rtaId}
     * 支持的 rtaId：tatata, xmly, baidu, gaode, shan_gou
     */
    @RequestMapping(value="/rta/qtt/{rtaId}", consumes="application/x-protobuf", produces="application/x-protobuf")
    public QttRta.RTAResponse rtaQtt(
            @PathVariable String rtaId,
            @RequestBody QttRta.RTARequest req,
            @RequestHeader(value = "Connection", required = false) String connection) {
        try {
            // 使用包装类封装请求信息
            QttRtaExRequest extReq = new QttRtaExRequest(req, rtaId);
            
            log.info("rtaQtt reqId:{} connection:{} originalRtaId:{} pathRtaId:{}", 
                    req.getReqId(), connection, req.getRtaId(), rtaId);
            
            return rtaService.executeRtaQtt(extReq);
        } catch (Exception e) {
            log.error("rtaQtt rtaId:{} err:{}", rtaId, e.getMessage(), e);
            return QttRta.RTAResponse.newBuilder().setSuccess(true).setStatusCode(QttRta.StatusCode.BID_ABANDON).build();
        }
    }

    @RequestMapping(value="/rta/vivo", consumes="application/x-protobuf", produces="application/x-protobuf")
    public com.lwz.ads.gen.VivoRta.Response rtaVivo(@RequestBody com.lwz.ads.gen.VivoRta.Request req) {
        try {
            return rtaService.executeRtaVivo(req);
        } catch (Exception e) {
            log.error("rtaVivo err:{}", e.getMessage(), e);
            return com.lwz.ads.gen.VivoRta.Response.newBuilder().setCode(0).setIsPutin(false).build();
        }
    }

    @RequestMapping({"/rta/ali"})
    public AliRtaResp rtaAli(@RequestBody AliRtaReq rtaReq, String rtaId){
        try {
            return rtaService.executeRtaAli(rtaReq, rtaId);
        } catch (Exception e) {
            log.error("rtaAli err:{}", e.getMessage(), e);
            return new AliRtaResp();
        }
    }

    @RequestMapping({"/rta/youku"})
    public YoukuRtaResp rtaYouku(@RequestBody YoukuRtaReq rtaReq){
        try {
            return rtaService.executeRtaYouku(rtaReq);
        } catch (Exception e) {
            log.error("rtaYouku err:{}", e.getMessage(), e);
            return YoukuRtaResp.fail(rtaReq.getReqId());
        }
    }

    @RequestMapping({"/rta/oppo"})
    public OppoRtaResp rtaOppo(@RequestBody OppoRtaReq rtaReq){
        try {
            return rtaService.executeRtaOppo(rtaReq);
        } catch (Exception e) {
            log.error("rtaOppo err:{}", e.getMessage(), e);
            return OppoRtaResp.error(rtaReq != null ? rtaReq.getRequest_id() : null, "error");
        }
    }

    @RequestMapping({"/rta/wangyiyunyinyue"})
    public WangYiYunYinYueRtaResp rtaWangYiYunYinYue(@RequestBody WangYiYunYinYueRtaReq rtaReq){
            try {
                log.info("rtaWangYiYunYinYue /rta/wangyiyunyinyue req:{}", rtaReq);
                return rtaService.executeRtaWangYiYunYinYue(rtaReq);
        } catch (Exception e) {
            log.error("rtaWangYiYunYinYue err:{}", e.getMessage(), e);
            return WangYiYunYinYueRtaResp.error(rtaReq != null ? rtaReq.getReq_id() : "", 500, "服务异常");
        }
    }

    @RequestMapping(value="/rta/sigmob", method=RequestMethod.GET, produces="application/x-protobuf")
    public SigmobRta.SigmobRtaResponse rtaSigmob(
            @RequestParam(required = false) String requestId,
            @RequestParam(required = false) String idfa,
            @RequestParam(required = false) String imei_md5,
            @RequestParam(name = "imeiMd5", required = false) String imeiMd5,
            @RequestParam(required = false) String oaid,
            @RequestParam(required = false) String oaid_md5,
            @RequestParam(name = "oaidMd5", required = false) String oaidMd5,
            @RequestParam(required = false) String caid,
            @RequestParam(required = false) String rtaid,
            @RequestParam Map<String, String> customParams){
        try {
            // 构建SigmobRtaRequest对象（使用POJO，因为请求不是protobuf）
            SigmobRtaRequest rtaReq = new SigmobRtaRequest();
            rtaReq.setRequestId(requestId);
            rtaReq.setIdfa(idfa);
            rtaReq.setImeiMd5(imei_md5 != null ? imei_md5 : imeiMd5);
            rtaReq.setOaid(oaid);
            rtaReq.setOaidMd5(oaid_md5 != null ? oaid_md5 : oaidMd5);
            rtaReq.setCaid(caid);
            rtaReq.setRtaid(rtaid);
            
            // 设置自定义参数（排除已处理的参数）
            if (customParams != null) {
                for (Map.Entry<String, String> entry : customParams.entrySet()) {
                    String key = entry.getKey();
                    if (!"requestId".equals(key) && !"idfa".equals(key) && 
                        !"imei_md5".equals(key) && !"imeiMd5".equals(key) && !"oaid".equals(key) && 
                        !"oaid_md5".equals(key) && !"oaidMd5".equals(key) && !"caid".equals(key) && 
                        !"rtaid".equals(key)) {
                        rtaReq.setCustomParam(key, entry.getValue());
                    }
                }
            }
            
            return rtaService.executeRtaSigmob(rtaReq);
        } catch (Exception e) {
            log.error("rtaSigmob err:{}", e.getMessage(), e);
            return SigmobRta.SigmobRtaResponse.newBuilder()
                    .setMatched(false)
                    .build();
        }
    }

    @RequestMapping({"/rta/huichuan/{rtaId}"})  
    public HuichuanRtaResp rtaHuichuan(@RequestBody HuichuanRtaReq rtaReq, @PathVariable String rtaId){
        try {
            rtaReq.setRtaid(rtaId);
            return rtaService.executeRtaHuichuan(rtaReq);
        } catch (Exception e) {
            log.error("rtaHuichuan err:{}", e.getMessage(), e);
            return HuichuanRtaResp.fail();
        }
    }

    /**
     * 喜马拉雅 RTA 接口
     * 根据文档要求：150ms内返回结果，使用protobuf格式
     */
    @RequestMapping(value="/rta/ximalaya", consumes="application/x-protobuf", produces="application/x-protobuf")
    public XiMaRtaApi.Response rtaXimalaya(@RequestBody XiMaRtaApi.Request rtaReq) {
        try {
            return rtaService.executeRtaXimalaya(rtaReq);
        } catch (Exception e) {
            log.error("rtaXimalaya err:{}", e.getMessage(), e);
            // 返回错误响应
            return XiMaRtaApi.Response.newBuilder()
                    .setReqId(rtaReq != null ? rtaReq.getReqId() : "")
                    .setStatusCode(1) // 非0表示错误
                    .build();
        }
    }

    /**
     * 获取应用版本信息
     */
    @RequestMapping("/_version")
    public Map<String, Object> getVersion() {
        Map<String, Object> versionInfo = new HashMap<>();
        versionInfo.put("app", "ads-rta-interface");
        versionInfo.put("version", appVersion);
        versionInfo.put("buildTime", buildTime);
        versionInfo.put("currentTime", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        versionInfo.put("status", "running");
        return versionInfo;
    }

}
