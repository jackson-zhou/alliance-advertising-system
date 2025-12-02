package com.lwz.ads.mapper;

import com.lwz.ads.mapper.entity.HonorAccount;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * @author liweizhou 2025/2/18
 */
public interface HonorAccountMapper {

    @Select("select * from honor_account where status = 3")
    List<HonorAccount> listWaitEnable();

    @Select("select * from honor_account where status = 1")
    List<HonorAccount> listWaitDisable();

    @Select("select * from honor_account where account_name is null")
    List<HonorAccount> listWaitInit();

    @Select("select * from honor_account where recharge_status = 1 limit 1")
    List<HonorAccount> listWaitRecharge();

    @Select("select * from honor_account")
    List<HonorAccount> listAll();

    @Update("update honor_account set status = #{status} where id = #{id}")
    void updateStatus(Integer id, int status);

    @Update("update honor_account set account_name = #{accountName} where id = #{id}")
    void updateName(Integer id, String accountName);

    @Update("update honor_account set cash_balance = #{cashBalance}, rebate_balance = #{rebateBalance} where id = #{id}")
    void updateBalance(Integer id, double cashBalance, double rebateBalance);

    @Update("update honor_account set recharge_status = #{status} where id = #{id}")
    void updateRechargeStatus(Integer id, int status);

    @Update("update honor_account set total_recharge = total_recharge + #{recharge} where id = #{id}")
    void incrRecharge(Integer id, Double recharge);

    @Select("select * from honor_account where price_status = 1 limit 5")
    List<HonorAccount> listWaitSetPrice();

    @Update("update honor_account set price_status = #{status} where id = #{id}")
    void updatePriceStatus(Integer id, int status);

}
