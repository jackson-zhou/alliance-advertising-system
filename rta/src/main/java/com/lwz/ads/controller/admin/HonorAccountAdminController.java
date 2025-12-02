package com.lwz.ads.controller.admin;

import com.lwz.ads.mapper.HonorAccountMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * @author liweizhou 2025/5/11
 */
@Slf4j
@RestController
@RequestMapping("/admin/api/honor")
@RequiredArgsConstructor
public class HonorAccountAdminController {

    private final HonorAccountMapper honorAccountMapper;



}
