package com.lwz.ads.controller;

import com.lwz.ads.bean.Response;
import com.lwz.ads.bean.admin.ClickStatResp;
import com.lwz.ads.controller.admin.ClickStatAdminController;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.time.LocalDateTime;

/**
 * @author liweizhou 2024/8/29
 */
@ExtendWith(SpringExtension.class)
@SpringBootTest
@ActiveProfiles("dev")
public class ClickStatAdminControllerTest {

    @Autowired
    private ClickStatAdminController clickStatAdminController;

    @Test
    public void testClickStat() {
        LocalDateTime endTime = LocalDateTime.now();
        LocalDateTime beginTime = endTime.minusHours(1);
        
        Response<ClickStatResp> response = clickStatAdminController.clickStat(
            beginTime, endTime, null, null, 10);
        
        System.out.println("Response: " + response);
        
        if (response.getData() != null) {
            ClickStatResp data = response.getData();
            System.out.println("Duration: " + data.getDuration());
            System.out.println("Click Counts: " + (data.getClickCounts() != null ? data.getClickCounts().size() : 0));
            System.out.println("Click Limits: " + (data.getClickLimits() != null ? data.getClickLimits().size() : 0));
            System.out.println("Top Click Ads: " + (data.getTopClickAds() != null ? data.getTopClickAds().size() : 0));
            System.out.println("Top Limit Ads: " + (data.getTopLimitAds() != null ? data.getTopLimitAds().size() : 0));
        }
    }
}
