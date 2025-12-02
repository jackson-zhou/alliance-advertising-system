# RTA文档导入工具使用说明

## 功能说明

`DocumentImporter` 工具类用于从文档资源目录扫描RTA对接文档，并批量导入到 `documents` 表中。

## 功能特性

1. **自动目录扫描**：扫描指定目录下的所有子目录和文件
2. **智能channel匹配**：根据目录名通过 `channel_name` 字段模糊匹配查找对应的channel
3. **文件类型识别**：
   - `.txt` 文件：如果包含URL链接，作为URL类型文档导入
   - 其他文件（PDF、DOCX、MD等）：作为FILE类型文档导入
4. **重复检查**：自动跳过已存在的文档（相同title + entity_id）
5. **错误处理**：记录所有错误和未匹配的目录

## 使用方法

### 方式1：通过命令行参数运行

```bash
# 使用默认目录
mvn spring-boot:run -Dspring-boot.run.arguments="--import-documents"

# 指定自定义目录
mvn spring-boot:run -Dspring-boot.run.arguments="--import-documents /path/to/documents"
```

### 方式2：运行JAR包时传入参数

```bash
java -jar target/admanager-*.jar --import-documents
```

## 目录名映射规则

工具会尝试以下方式匹配channel：

1. **直接模糊匹配**：目录名在 `channel_name` 中查找
2. **映射表匹配**：如果直接匹配失败，使用内置映射表：
   - `360` → 360
   - `aiqiyi` → 爱奇艺
   - `baidu_channel` / `baidu_ad` → 百度
   - `Bilibili` → B站
   - `eleme` → 饿了么
   - `meituan` → 美团
   - `oppo` → OPPO
   - `vivo` → vivo
   - `xiaomi` → 小米
   - `huawei` → 华为
   - `honor` → 荣耀
   - ... 更多映射规则见代码

## URL提取规则

对于 `.txt` 文件，工具会：
1. 读取文件内容
2. 查找第一个以 `http://` 或 `https://` 开头的URL
3. 如果找到URL，作为URL类型文档导入
4. 如果没有URL，作为普通文件导入

## 输出示例

```
开始导入RTA文档...
扫描目录: ./src/test/resources (可通过环境变量 documents.base.dir 配置)
找到 50 个子目录

处理目录: 360
  ✓ 找到匹配channel: 360借条 (ID: 123)
  找到 2 个文件
  处理文件: 360.txt
    ✓ URL文档导入成功: 360.txt
  处理文件: 广告产品实时转化回调API说明V1.1.docx
    ✓ 文件文档导入成功: 广告产品实时转化回调API说明V1.1.docx (2.5 MB)

处理目录: aiqiyi
  ✓ 找到匹配channel: 爱奇艺 (ID: 456)
  ...

============================================================
导入完成！
成功: 120
失败: 0
跳过: 5

未找到匹配channel的目录 (5 个):
  - unknown_channel1
  - unknown_channel2
  ...
```

## 注意事项

1. **文件大小限制**：单个文件不能超过10MB
2. **重复文档**：如果文档已存在（相同title + entity_id），会自动跳过
3. **数据库连接**：确保应用已正确配置数据库连接
4. **权限要求**：需要对 `ads` 数据库的 `documents` 和 `channel` 表有读写权限

## 错误处理

- 文件过大：跳过并记录警告
- 找不到channel：跳过整个目录，最后汇总显示
- 数据库错误：记录错误信息，继续处理其他文件
- 文件读取错误：记录错误信息，跳过该文件

## 代码位置

- 工具类：`src/main/java/com/admanager/util/DocumentImporter.java`
- 文档表结构：`database_documents_table.sql`

