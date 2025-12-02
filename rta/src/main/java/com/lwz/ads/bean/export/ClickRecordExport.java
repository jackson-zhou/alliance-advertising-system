package com.lwz.ads.bean.export;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * @author liweizhou 2024/11/20
 */
@Data
@ColumnWidth(15)
public class ClickRecordExport {
    
    @ExcelProperty("ID")
    @ColumnWidth(40)
    private String id;
    
    @ExcelProperty("广告ID")
    private String adId;
    
    @ExcelProperty("渠道ID")
    private String channelId;
    
    @ExcelProperty("创建时间")
    @ColumnWidth(20)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;
    
    @ExcelProperty("MAC")
    private String mac;
    
    @ExcelProperty("IP")
    private String ip;
    
    @ExcelProperty("状态")
    private String status;
}
