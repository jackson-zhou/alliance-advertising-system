package com.lwz.ads.util;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.write.builder.ExcelWriterBuilder;
import com.alibaba.excel.write.metadata.WriteSheet;
import org.apache.poi.ss.usermodel.*;
import org.springframework.http.HttpHeaders;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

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
    
    /**
     * 带统计行的Excel导出
     */
    public static <T> void writeExcelWithSummary(HttpServletResponse response, String fileName,
                                                   List<T> data, Class<T> clazz,
                                                   Function<List<T>, Map<Integer, Object>> calculator) throws IOException {
        
        response.setContentType("application/vnd.ms-excel");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, String.format("attachment; filename=%s.xlsx", URLEncoder.encode(fileName, "UTF-8")));
        
        // 使用EasyExcel写入数据
        ExcelWriter writer = EasyExcel.write(response.getOutputStream(), clazz).build();
        WriteSheet sheet = EasyExcel.writerSheet(0).build();
        writer.write(data, sheet);
        
        // 获取Sheet对象添加统计行
        Sheet poiSheet = writer.writeContext().writeWorkbookHolder().getWorkbook().getSheetAt(0);
        Row summaryRow = poiSheet.createRow(data.size() + 1);
        
        // 计算统计值
        Map<Integer, Object> summary = calculator.apply(data);
        
        // 写入统计行（第一列显示"统计"）
        Cell cell0 = summaryRow.createCell(0);
        cell0.setCellValue("统计");
        
        // 填充统计数据
        summary.forEach((col, value) -> {
            if (value != null) {
                Cell cell = summaryRow.createCell(col);
                if (value instanceof Number) {
                    cell.setCellValue(((Number) value).doubleValue());
                } else {
                    cell.setCellValue(value.toString());
                }
            }
        });
        
        writer.finish();
    }
    
}
