package com.lwz.ads.timer;

import com.lwz.ads.bean.DingTalkRobotMsg;
import com.lwz.ads.constant.Const;
import com.lwz.ads.service.DingTalkRobotService;
import com.lwz.ads.service.impl.PromoteRecordServiceImpl;
import com.lwz.ads.util.RedisUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Slf4j
@Component
public class CreateClickUrlTimer {

    @Autowired
    private PromoteRecordServiceImpl promoteRecordService;

    @Autowired
    private DingTalkRobotService dingTalkRobotService;

    @Autowired
    private RedisUtils redisUtils;

    @Scheduled(fixedDelay = 2000)
    public void createClickUrl() {
        promoteRecordService.getBaseMapper().listCreatingPromote()
                .forEach(promoteRecord -> {
                    try {
                        promoteRecordService.doCreateClickUrl(promoteRecord);
                    } catch (Exception e) {
                        Boolean ret = redisUtils.execute(redis -> {
                            String key = "create_click_url_error:" + promoteRecord.getAdId();
                            return redis.opsForValue().setIfAbsent(key, "1", 1, TimeUnit.MINUTES);
                        });
                        if (ret == Boolean.TRUE) {
                            String content = String.format("告警: 追踪链接有误. 广告ID: %s err: %s", promoteRecord.getAdId(), e.getMessage());
                            dingTalkRobotService.notify(Const.DING_ROBOT_URL, DingTalkRobotMsg.buildText().content(content).build());
                            log.error("doCreateClickUrl error. adId:{} msg:{}", promoteRecord.getAdId(), e.getMessage(), e);
                        }
                    }
                });
    }

}
