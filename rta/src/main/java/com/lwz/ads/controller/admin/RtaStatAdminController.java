package com.lwz.ads.controller.admin;

import com.lwz.ads.bean.Response;
import com.lwz.ads.bean.admin.RtaChartVo;
import com.lwz.ads.constant.RtaAd;
import com.lwz.ads.constant.RtaChannel;
import com.lwz.ads.mapper.RtaStatMinuteMapper;
import com.lwz.ads.mapper.entity.RtaStatMinute;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @author liweizhou 2024/10/17
 */
@RestController
@RequestMapping("/admin/api/rta")
public class RtaStatAdminController {
    
    @Autowired
    private RtaStatMinuteMapper rtaStatMinuteMapper;

    @RequestMapping("chart")
    public Response<List<RtaChartVo>> chart(@DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime beginTime,
                                            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime,
                                            RtaAd ad, RtaChannel channel){
        
        List<RtaStatMinute> list = rtaStatMinuteMapper.listRtaStat(ad.name(), channel.name(), beginTime, endTime);
        List<RtaChartVo> result = list.stream().map(item -> {
            RtaChartVo vo = new RtaChartVo();
            vo.setStatTime(item.getStatTime());
            vo.setRtaCount(item.getRtaCount());
            vo.setReqCount(item.getReqCount());
            vo.setSuccessCount(item.getSuccessCount());
            if (item.getReqCount() > 0) {
                vo.setReqCost(item.getReqCost() / item.getReqCount());
                vo.setSuccessRate(item.getSuccessCount() * 100D / item.getReqCount());
            }
            if (item.getRtaCount() > 0) {
                vo.setErrorRate((item.getRtaCount() - item.getReqCount()) * 100D / item.getRtaCount());
                vo.setCacheRate(item.getCacheCount() * 100D  / item.getRtaCount());
            }
            return vo;
        }).collect(Collectors.toList());
        return Response.success(result);
    }

}
