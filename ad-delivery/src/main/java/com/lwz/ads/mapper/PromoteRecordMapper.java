package com.lwz.ads.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lwz.ads.mapper.entity.PromoteRecord;
import org.apache.ibatis.annotations.CacheNamespace;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * <p>
 * 广告投放 Mapper 接口
 * </p>
 *
 * @author lwz
 * @since 2020-01-30
 */
@CacheNamespace(flushInterval = 60000)
public interface PromoteRecordMapper extends BaseMapper<PromoteRecord> {

    @Select("select * from promote_record where promote_status = 0")
    @Options(useCache = false)
    List<PromoteRecord> listCreatingPromote();

    @Select("select * from promote_record where ad_id = #{adId}")
    PromoteRecord getByAdId(Long adId);
    
}
