package com.lwz.ads.util;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.write.builder.ExcelWriterBuilder;
import org.springframework.http.HttpHeaders;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * @author liweizhou 2024/2/19
 */
public class ExcelUtil {
    
    public static <T> void writeExcel(HttpServletResponse response, String excelFileName,
                                      List<T> excelData, Class<T> dataType) throws IOException {
        
        response.setContentType("application/vnd.ms-excel");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, String.format("attachment; filename=%s.xlsx", URLEncoder.encode(excelFileName, "UTF-8")));
        
        ExcelWriterBuilder excel = EasyExcel.write(response.getOutputStream(), dataType);
        excel.sheet().doWrite(excelData);
    }
    
}
