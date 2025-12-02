package com.admanager.repository;

import com.admanager.entity.Company;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 公司数据访问接口
 */
@Repository
public interface CompanyRepository extends JpaRepository<Company, Long> {
    
    /**
     * 根据公司ID查找公司
     */
    Company findByCompanyId(String companyId);
    
    /**
     * 根据状态查找公司列表
     */
    List<Company> findByStatus(String status);
    
    /**
     * 根据用户代码查找公司列表（模拟原系统接口）
     */
    @Query("SELECT c FROM Company c WHERE c.companyId = :userCode")
    List<Company> findByUserCode(@Param("userCode") String userCode);
    
    /**
     * 根据公司名称模糊查询
     */
    List<Company> findByCompanyNameContaining(String companyName);
    
    /**
     * 根据联系人模糊查询
     */
    List<Company> findByContactPersonContaining(String contactPerson);
}
