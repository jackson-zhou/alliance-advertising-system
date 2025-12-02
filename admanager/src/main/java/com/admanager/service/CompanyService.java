package com.admanager.service;

import com.admanager.entity.Company;
import com.admanager.repository.CompanyRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 公司服务层
 */
@Service
public class CompanyService {
    
    @Autowired
    private CompanyRepository companyRepository;
    
    /**
     * 根据ID获取公司
     */
    public Company getById(Long id) {
        return companyRepository.findById(id).orElse(null);
    }
    
    /**
     * 根据公司ID获取公司
     */
    public Company findByCompanyId(String companyId) {
        return companyRepository.findByCompanyId(companyId);
    }
    
    /**
     * 保存公司
     */
    public Company save(Company company) {
        return companyRepository.save(company);
    }
}

