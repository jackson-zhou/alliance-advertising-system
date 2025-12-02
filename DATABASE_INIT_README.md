# 数据库初始化说明

## 概述

项目使用两个独立的数据库：
- **ads**: 主数据库，存储广告、渠道、点击记录等业务数据
- **almonds**: 认证数据库，存储用户信息和文档管理数据

## 初始化脚本文件

| 文件名 | 说明 | 用途 |
|--------|------|------|
| `database_init_all.sql` | 完整初始化脚本 | 一键初始化所有数据库（推荐） |
| `database_init_ads.sql` | ads 数据库初始化 | 仅初始化 ads 数据库 |
| `database_init_almonds.sql` | almonds 数据库初始化 | 仅初始化 almonds 数据库 |

## 使用方法

### 方式一：一键初始化（推荐）

```bash
mysql -u root -p < database_init_all.sql
```

### 方式二：分别初始化

```bash
# 初始化 ads 数据库
mysql -u root -p < database_init_ads.sql

# 初始化 almonds 数据库
mysql -u root -p < database_init_almonds.sql
```

### 方式三：指定数据库初始化

```bash
# 初始化 ads 数据库
mysql -u root -p ads < database_init_ads.sql

# 初始化 almonds 数据库
mysql -u root -p almonds < database_init_almonds.sql
```

## 数据库表结构

### ads 数据库表

| 表名 | 说明 | 备注 |
|------|------|------|
| `channel` | 渠道表 | 存储渠道配置信息（包含 json_data 字段用于存储回调模板配置） |
| `companies` | 广告主表 | 存储广告主信息 |
| `ads` | 广告表 | 存储广告信息 |
| `click_record` | 点击记录表 | 按日分表，格式为 `click_record_YYYYMMDD` |
| `convert_record` | 转化记录表 | 存储转化记录信息 |
| `notes` | 注意事项表 | 存储各种实体的注意事项（支持 Markdown） |
| `auth_user_ad` | 用户广告授权关联表 | 存储用户和广告的授权关系 |

### almonds 数据库表

| 表名 | 说明 | 备注 |
|------|------|------|
| `t_s_base_user` | 用户表 | JEECG 系统用户表 |
| `documents` | 文档管理表 | 存储广告主和媒体的对接文档 |

## 测试数据

初始化脚本包含以下测试数据：

### ads 数据库
- 3 个测试渠道（微博、抖音、百度）
- 2 个测试广告主
- 4 个测试广告

### almonds 数据库
- 3 个测试用户（admin、boss、user）
  - 默认密码：`c44a471bd78cc6c2fea32b9fe028d30a`
  - **注意**：生产环境请务必修改默认密码！

## 注意事项

1. **密码安全**：测试用户的默认密码在生产环境中必须修改
2. **点击记录表**：`click_record` 表是按日分表的，初始化脚本只创建模板表，实际使用时系统会自动创建 `click_record_YYYYMMDD` 格式的分表
3. **字符集**：所有数据库和表都使用 `utf8mb4` 字符集，支持完整的 Unicode 字符（包括 emoji）
4. **备份**：在生产环境执行初始化前，请先备份现有数据

## 验证初始化结果

执行以下 SQL 验证初始化是否成功：

```sql
-- 查看 ads 数据库的表
SHOW TABLES FROM ads;

-- 查看 almonds 数据库的表
SHOW TABLES FROM almonds;

-- 查看各表的数据量
USE ads;
SELECT 'channel' as table_name, COUNT(*) as count FROM channel
UNION ALL SELECT 'companies', COUNT(*) FROM companies
UNION ALL SELECT 'ads', COUNT(*) FROM ads;

USE almonds;
SELECT 't_s_base_user' as table_name, COUNT(*) as count FROM t_s_base_user;
```

## 环境变量配置

数据库连接支持通过环境变量配置：

- `DB_HOST`: 数据库主机地址（默认: localhost）
- `DB_PORT`: 数据库端口（默认: 3306）
- `DB_NAME_ADS`: ads 数据库名（默认: ads）
- `DB_NAME_ALMONDS`: almonds 数据库名（默认: almonds）
- `DB_USERNAME`: 数据库用户名（默认: root）
- `DB_PASSWORD`: 数据库密码（**必须通过环境变量设置**）

## 故障排查

### 问题：执行脚本时报错 "Access denied"

**解决方案**：确保数据库用户有足够的权限
```sql
GRANT ALL PRIVILEGES ON ads.* TO 'your_user'@'localhost';
GRANT ALL PRIVILEGES ON almonds.* TO 'your_user'@'localhost';
FLUSH PRIVILEGES;
```

### 问题：表已存在错误

**解决方案**：脚本使用 `CREATE TABLE IF NOT EXISTS`，不会覆盖现有表。如需重新初始化，请先删除数据库：
```sql
DROP DATABASE IF EXISTS ads;
DROP DATABASE IF EXISTS almonds;
```

### 问题：字符集错误

**解决方案**：确保 MySQL 版本支持 utf8mb4（MySQL 5.5.3+）
```sql
SHOW VARIABLES LIKE 'character_set%';
```

