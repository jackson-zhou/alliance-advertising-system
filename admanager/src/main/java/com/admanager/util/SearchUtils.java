package com.admanager.util;

import java.util.ArrayList;
import java.util.List;

/**
 * 搜索工具类
 * 提供通用的多关键词搜索功能
 * 支持：
 * - 空格分隔：OR关系（如："快手 拉新" -> 包含"快手" OR 包含"拉新"）
 * - +号分隔：AND关系（如："快手+拉新" -> 包含"快手" AND 包含"拉新"）
 * - 混合使用：空格分隔的组之间是OR，组内+号分隔的是AND（如："快手 拉新+新版本" -> 包含"快手" OR (包含"拉新" AND 包含"新版本")）
 */
public class SearchUtils {
    
    /**
     * 为字段多关键词搜索构建SQL条件和参数
     * 支持空格分隔（OR）和+号分隔（AND）的多个关键词
     * @param searchValue 搜索关键词（可能包含多个空格分隔的关键词，或+号分隔的关键词）
     * @param sql 用于追加SQL条件的StringBuilder
     * @param params 用于添加参数的List
     * @param fieldName 字段名（如 "company_name", "channel_name", "ad_name" 等，支持表别名如 "a.ad_name"）
     */
    public static void appendMultiKeywordCondition(String searchValue, StringBuilder sql, List<Object> params, String fieldName) {
        if (searchValue == null || searchValue.trim().isEmpty()) {
            return;
        }
        
        String trimmed = searchValue.trim();
        
        // 如果包含+号，先按空格分割成组，每组内按+号分割
        if (trimmed.contains("+")) {
            // 按空格分割成组（OR关系）
            String[] groups = trimmed.split("\\s+");
            List<String> validGroups = new ArrayList<>();
            for (String group : groups) {
                if (group != null && !group.trim().isEmpty()) {
                    validGroups.add(group.trim());
                }
            }
            
            if (validGroups.isEmpty()) {
                return;
            }
            
            if (validGroups.size() == 1) {
                // 只有一个组，检查是否包含+号
                String group = validGroups.get(0);
                if (group.contains("+")) {
                    // 按+号分割，使用AND
                    String[] andKeywords = group.split("\\+");
                    List<String> validAndKeywords = new ArrayList<>();
                    for (String keyword : andKeywords) {
                        if (keyword != null && !keyword.trim().isEmpty()) {
                            validAndKeywords.add(keyword.trim());
                        }
                    }
                    
                    if (validAndKeywords.isEmpty()) {
                        return;
                    }
                    
                    if (validAndKeywords.size() == 1) {
                        sql.append(" AND ").append(fieldName).append(" LIKE ?");
                        params.add("%" + validAndKeywords.get(0) + "%");
                    } else {
                        // 多个AND关键词
                        sql.append(" AND (");
                        for (int i = 0; i < validAndKeywords.size(); i++) {
                            if (i > 0) {
                                sql.append(" AND ");
                            }
                            sql.append(fieldName).append(" LIKE ?");
                            params.add("%" + validAndKeywords.get(i) + "%");
                        }
                        sql.append(")");
                    }
                } else {
                    // 单个关键词
                    sql.append(" AND ").append(fieldName).append(" LIKE ?");
                    params.add("%" + group + "%");
                }
            } else {
                // 多个组，组之间用OR连接
                sql.append(" AND (");
                boolean firstGroup = true;
                for (String group : validGroups) {
                    if (!firstGroup) {
                        sql.append(" OR ");
                    }
                    firstGroup = false;
                    
                    if (group.contains("+")) {
                        // 组内按+号分割，使用AND
                        String[] andKeywords = group.split("\\+");
                        List<String> validAndKeywords = new ArrayList<>();
                        for (String keyword : andKeywords) {
                            if (keyword != null && !keyword.trim().isEmpty()) {
                                validAndKeywords.add(keyword.trim());
                            }
                        }
                        
                        if (!validAndKeywords.isEmpty()) {
                            if (validAndKeywords.size() == 1) {
                                sql.append(fieldName).append(" LIKE ?");
                                params.add("%" + validAndKeywords.get(0) + "%");
                            } else {
                                sql.append("(");
                                for (int i = 0; i < validAndKeywords.size(); i++) {
                                    if (i > 0) {
                                        sql.append(" AND ");
                                    }
                                    sql.append(fieldName).append(" LIKE ?");
                                    params.add("%" + validAndKeywords.get(i) + "%");
                                }
                                sql.append(")");
                            }
                        }
                    } else {
                        // 组内单个关键词
                        sql.append(fieldName).append(" LIKE ?");
                        params.add("%" + group + "%");
                    }
                }
                sql.append(")");
            }
        } else {
            // 不包含+号，按空格分割，使用OR（原有逻辑）
            String[] keywords = trimmed.split("\\s+");
            List<String> validKeywords = new ArrayList<>();
            for (String keyword : keywords) {
                if (keyword != null && !keyword.trim().isEmpty()) {
                    validKeywords.add(keyword.trim());
                }
            }
            
            if (validKeywords.isEmpty()) {
                return;
            }
            
            // 如果只有一个关键词，使用单个LIKE（保持向后兼容）
            if (validKeywords.size() == 1) {
                sql.append(" AND ").append(fieldName).append(" LIKE ?");
                params.add("%" + validKeywords.get(0) + "%");
            } else {
                // 多个关键词，使用OR连接
                sql.append(" AND (");
                for (int i = 0; i < validKeywords.size(); i++) {
                    if (i > 0) {
                        sql.append(" OR ");
                    }
                    sql.append(fieldName).append(" LIKE ?");
                    params.add("%" + validKeywords.get(i) + "%");
                }
                sql.append(")");
            }
        }
    }
    
    /**
     * 为字段多关键词搜索构建SQL条件和参数（子查询版本）
     * 用于子查询场景，如：ad_id IN (SELECT id FROM table WHERE field LIKE ?)
     * 支持空格分隔（OR）和+号分隔（AND）的多个关键词
     * @param searchValue 搜索关键词（可能包含多个空格分隔的关键词，或+号分隔的关键词）
     * @param sql 用于追加SQL条件的StringBuilder
     * @param params 用于添加参数的List
     * @param tableName 表名（如 "ads.ad_promotion"）
     * @param fieldName 字段名（如 "ad_name"）
     * @param idFieldName ID字段名（如 "id"）
     */
    public static void appendMultiKeywordSubqueryCondition(String searchValue, StringBuilder sql, List<Object> params, 
                                                          String tableName, String fieldName, String idFieldName) {
        if (searchValue == null || searchValue.trim().isEmpty()) {
            return;
        }
        
        String trimmed = searchValue.trim();
        
        // 构建子查询
        sql.append(" AND ").append(idFieldName).append(" IN (SELECT ").append(idFieldName).append(" FROM ").append(tableName).append(" WHERE ");
        
        // 如果包含+号，先按空格分割成组，每组内按+号分割
        if (trimmed.contains("+")) {
            // 按空格分割成组（OR关系）
            String[] groups = trimmed.split("\\s+");
            List<String> validGroups = new ArrayList<>();
            for (String group : groups) {
                if (group != null && !group.trim().isEmpty()) {
                    validGroups.add(group.trim());
                }
            }
            
            if (validGroups.isEmpty()) {
                sql.append("1=0)"); // 没有有效关键词，返回空结果
                return;
            }
            
            if (validGroups.size() == 1) {
                // 只有一个组，检查是否包含+号
                String group = validGroups.get(0);
                if (group.contains("+")) {
                    // 按+号分割，使用AND
                    String[] andKeywords = group.split("\\+");
                    List<String> validAndKeywords = new ArrayList<>();
                    for (String keyword : andKeywords) {
                        if (keyword != null && !keyword.trim().isEmpty()) {
                            validAndKeywords.add(keyword.trim());
                        }
                    }
                    
                    if (validAndKeywords.isEmpty()) {
                        sql.append("1=0)"); // 没有有效关键词，返回空结果
                        return;
                    }
                    
                    if (validAndKeywords.size() == 1) {
                        sql.append(fieldName).append(" LIKE ?");
                        params.add("%" + validAndKeywords.get(0) + "%");
                    } else {
                        // 多个AND关键词
                        for (int i = 0; i < validAndKeywords.size(); i++) {
                            if (i > 0) {
                                sql.append(" AND ");
                            }
                            sql.append(fieldName).append(" LIKE ?");
                            params.add("%" + validAndKeywords.get(i) + "%");
                        }
                    }
                } else {
                    // 单个关键词
                    sql.append(fieldName).append(" LIKE ?");
                    params.add("%" + group + "%");
                }
            } else {
                // 多个组，组之间用OR连接
                sql.append("(");
                boolean firstGroup = true;
                for (String group : validGroups) {
                    if (!firstGroup) {
                        sql.append(" OR ");
                    }
                    firstGroup = false;
                    
                    if (group.contains("+")) {
                        // 组内按+号分割，使用AND
                        String[] andKeywords = group.split("\\+");
                        List<String> validAndKeywords = new ArrayList<>();
                        for (String keyword : andKeywords) {
                            if (keyword != null && !keyword.trim().isEmpty()) {
                                validAndKeywords.add(keyword.trim());
                            }
                        }
                        
                        if (!validAndKeywords.isEmpty()) {
                            if (validAndKeywords.size() == 1) {
                                sql.append(fieldName).append(" LIKE ?");
                                params.add("%" + validAndKeywords.get(0) + "%");
                            } else {
                                sql.append("(");
                                for (int i = 0; i < validAndKeywords.size(); i++) {
                                    if (i > 0) {
                                        sql.append(" AND ");
                                    }
                                    sql.append(fieldName).append(" LIKE ?");
                                    params.add("%" + validAndKeywords.get(i) + "%");
                                }
                                sql.append(")");
                            }
                        }
                    } else {
                        // 组内单个关键词
                        sql.append(fieldName).append(" LIKE ?");
                        params.add("%" + group + "%");
                    }
                }
                sql.append(")");
            }
        } else {
            // 不包含+号，按空格分割，使用OR（原有逻辑）
            String[] keywords = trimmed.split("\\s+");
            List<String> validKeywords = new ArrayList<>();
            for (String keyword : keywords) {
                if (keyword != null && !keyword.trim().isEmpty()) {
                    validKeywords.add(keyword.trim());
                }
            }
            
            if (validKeywords.isEmpty()) {
                sql.append("1=0)"); // 没有有效关键词，返回空结果
                return;
            }
            
            if (validKeywords.size() == 1) {
                // 单个关键词
                sql.append(fieldName).append(" LIKE ?");
                params.add("%" + validKeywords.get(0) + "%");
            } else {
                // 多个关键词，使用OR连接
                sql.append("(");
                for (int i = 0; i < validKeywords.size(); i++) {
                    if (i > 0) {
                        sql.append(" OR ");
                    }
                    sql.append(fieldName).append(" LIKE ?");
                    params.add("%" + validKeywords.get(i) + "%");
                }
                sql.append(")");
            }
        }
        
        sql.append(")");
    }
}

