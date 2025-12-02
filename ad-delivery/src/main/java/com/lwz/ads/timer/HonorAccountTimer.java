package com.lwz.ads.timer;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.lwz.ads.mapper.HonorAccountMapper;
import com.lwz.ads.mapper.entity.HonorAccount;
import com.lwz.ads.service.HonorAPIService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * @author liweizhou 2025/2/18
 */
@Component
public class HonorAccountTimer {

    @Autowired
    private HonorAccountMapper honorAccountMapper;

    @Autowired
    private HonorAPIService honorAPIService;

    @Scheduled(fixedDelay = 5000)
    public void enableAccount() {
        List<HonorAccount> honorAccounts = honorAccountMapper.listWaitEnable();
        for (HonorAccount account : honorAccounts) {
            if (honorAPIService.changeStatus(account.getAccountId(), 1)) {
                honorAccountMapper.updateStatus(account.getId(), 4);
            }
        }
    }

    @Scheduled(fixedDelay = 5000)
    public void disableAccount() {
        List<HonorAccount> honorAccounts = honorAccountMapper.listWaitDisable();
        for (HonorAccount account : honorAccounts) {
            if (honorAPIService.changeStatus(account.getAccountId(), 0)) {
                honorAccountMapper.updateStatus(account.getId(), 2);
            }
        }
    }

    @Scheduled(cron = "32 * * * * *")
    public void initAccount() {
        List<HonorAccount> honorAccounts = honorAccountMapper.listWaitInit();
        for (HonorAccount account : honorAccounts) {
            String accountName = honorAPIService.getAccountName(account.getAccountId());
            if (StringUtils.hasLength(accountName)) {
                honorAccountMapper.updateName(account.getId(), accountName);
            }
        }
        List<HonorAccount> allAccounts = honorAccountMapper.listAll();
        for (HonorAccount account : allAccounts) {
            JSONObject balance = honorAPIService.getAccountBalance(account.getAccountId());
            if (balance != null) {
                honorAccountMapper.updateBalance(account.getId(), balance.getDoubleValue("cashBalance"), balance.getDoubleValue("rebateBalance"));
            }
        }
    }

    @Scheduled(fixedDelay = 5000)
    public void rechargeAccount() {
        long currentTime = System.currentTimeMillis();
        List<HonorAccount> honorAccounts = honorAccountMapper.listWaitRecharge();
        for (HonorAccount account : honorAccounts) {
            double maxRecharge = 500D;
            Double waitRecharge = account.getWaitRecharge();
            if (waitRecharge > maxRecharge) {
                honorAccountMapper.updateRechargeStatus(account.getId(), 0);
                continue;
            }

            if (account.getStatus() != 2 || currentTime - account.getUpdateTime().getTime() < 3600_000 * 3) {
                honorAccountMapper.updateRechargeStatus(account.getId(), 3);
                continue;
            }

            JSONObject balance = honorAPIService.getAccountBalance(account.getAccountId());
            if (balance == null) {
                return;
            }
            double cashBalance = balance.getDoubleValue("cashBalance");

            if (cashBalance < maxRecharge) {
                if (honorAPIService.rechargeAccount(account.getAccountId(), maxRecharge, true)) {
                    honorAccountMapper.updateRechargeStatus(account.getId(), 1);
                } else {
                    honorAccountMapper.updateRechargeStatus(account.getId(), 4);
                }
            } else {
                if (honorAPIService.rechargeAccount(account.getAccountId(), maxRecharge - waitRecharge, false)) {
                    honorAccountMapper.updateRechargeStatus(account.getId(), 2);
                    honorAccountMapper.incrRecharge(account.getId(), waitRecharge);
                } else {
                    honorAccountMapper.updateRechargeStatus(account.getId(), 5);
                }
            }
        }
    }

    /**
     * 扫描priceStatus=1的HonorAccount, 调用batchQueryAdGroups方法, 获取到adGroupId列表,
     * 调用editAdGroupBid设置价格adPrice, 设置完后更新priceStatus
     */
    @Scheduled(fixedDelay = 5000)
    public void setAdGroupPrice() {
        List<HonorAccount> honorAccounts = honorAccountMapper.listWaitSetPrice();
        for (HonorAccount account : honorAccounts) {
            try {
                // 获取账户下的广告分组列表
                JSONObject jsonData = honorAPIService.batchQueryAdGroups(account.getAccountId());
                if (jsonData.getIntValue("code") != 0) {
                    // API调用失败，更新状态为设置失败
                    honorAccountMapper.updatePriceStatus(account.getId(), 3);
                    continue;
                }

                // 解析广告分组ID列表
                JSONArray data = jsonData.getJSONObject("data").getJSONArray("data");
                if (data == null || data.isEmpty()) {
                    // 没有广告分组，更新状态为设置成功
                    honorAccountMapper.updatePriceStatus(account.getId(), 2);
                    continue;
                }

                // 提取所有广告分组ID
                List<String> adGroupIds = new ArrayList<>(data.size());
                for (int i = 0; i < data.size(); i++) {
                    String adGroupId = data.getJSONObject(i).getString("adGroupId");
                    adGroupIds.add(adGroupId);
                }

                // 批量设置广告分组出价
                if (honorAPIService.editAdGroupBid(account.getAccountId(), adGroupIds, account.getAdPrice())) {
                    // 设置成功，更新状态
                    honorAccountMapper.updatePriceStatus(account.getId(), 2);
                } else {
                    // 设置失败，更新状态
                    honorAccountMapper.updatePriceStatus(account.getId(), 3);
                }
            } catch (Exception e) {
                // 发生异常，更新状态为设置失败
                honorAccountMapper.updatePriceStatus(account.getId(), 3);
            }
        }
    }
}
