# 项目开发规范

## 外链使用规则

### 禁止使用外部CDN链接

本项目禁止在代码中使用任何外部CDN链接（包括但不限于 `https://cdn.jsdelivr.net`, `https://cdnjs.cloudflare.com`, `https://code.jquery.com` 等）。

### 处理方式

#### 1. 发现外链时的处理流程

如果发现代码中使用了外链，必须按以下步骤处理：

```bash
# 步骤1: 识别外链资源
# 检查HTML/CSS/JS文件中的外链

# 步骤2: 下载资源到本地
# 例如：
cd src/main/resources/static/libs/
mkdir -p bootstrap
curl -L https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css -o bootstrap/bootstrap.min.css

# 步骤3: 修改代码中的引用
# 将外链替换为本地路径
# 从: <link href="https://cdn.jsdelivr.net/..." rel="stylesheet">
# 到: <link href="/libs/bootstrap/..." rel="stylesheet">
```

#### 2. 本地资源存放规范

所有下载的本地资源应存放在以下位置：

```
src/main/resources/static/libs/
├── bootstrap/          # Bootstrap框架
│   ├── bootstrap.min.css
│   ├── bootstrap.bundle.min.js
├── bootstrap-icons/   # Bootstrap图标
│   ├── bootstrap-icons.css
│   └── fonts/
│       ├── bootstrap-icons.woff
│       └── bootstrap-icons.woff2
├── jquery/            # jQuery库
│   └── jquery-3.6.0.min.js
└── antd/              # Ant Design
    ├── antd.css
    ├── antd.min.js
    └── reset.css
```

#### 3. 外部JavaScript库处理

```bash
# 下载JavaScript库
curl -L https://cdn.jsdelivr.net/npm/library-name@version/dist/library.min.js \
  -o src/main/resources/static/libs/library-name/library.min.js

# 在HTML中引用
<script src="/libs/library-name/library.min.js"></script>
```

#### 4. 外部CSS库处理

```bash
# 下载CSS库
curl -L https://cdn.jsdelivr.net/npm/library-name@version/dist/library.min.css \
  -o src/main/resources/static/libs/library-name/library.min.css

# 在HTML中引用
<link href="/libs/library-name/library.min.css" rel="stylesheet">
```

#### 5. 字体文件处理

对于包含字体文件的CSS库（如Bootstrap Icons）：

```bash
# 下载CSS文件
curl -L https://cdn.jsdelivr.net/npm/bootstrap-icons@1.10.0/font/bootstrap-icons.css \
  -o src/main/resources/static/libs/bootstrap-icons/bootstrap-icons.css

# 下载字体文件
mkdir -p src/main/resources/static/libs/bootstrap-icons/fonts
curl -L https://cdn.jsdelivr.net/npm/bootstrap-icons@1.10.0/font/fonts/bootstrap-icons.woff \
  -o src/main/resources/static/libs/bootstrap-icons/fonts/bootstrap-icons.woff
curl -L https://cdn.jsdelivr.net/npm/bootstrap-icons@1.10.0/font/fonts/bootstrap-icons.woff2 \
  -o src/main/resources/static/libs/bootstrap-icons/fonts/bootstrap-icons.woff2

# 修改CSS文件中的字体路径
sed -i '' 's|url("fonts/|url("/libs/bootstrap-icons/fonts/|g' \
  src/main/resources/static/libs/bootstrap-icons/bootstrap-icons.css
```

### 允许的例外情况

1. **内部API调用**：项目自身API服务器应使用相对路径或环境变量配置
2. **外部服务集成**：第三方服务API（如认证服务等）可以保留

### 检查清单

在提交代码前，请检查：

- [ ] 所有HTML文件中的 `<link>` 和 `<script>` 标签都使用本地路径
- [ ] 所有CSS文件中的 `@import` 或字体引用都使用本地路径
- [ ] 没有 `https://cdn.*` 或 `https://code.jquery.com` 等外链
- [ ] 已下载的资源文件已提交到版本控制系统

### 如何查找外链

```bash
# 搜索HTML/CSS文件中的外链
grep -r "https://" src/main/resources/templates/
grep -r "https://" src/main/resources/static/

# 搜索常用的CDN域名
grep -r "cdn.jsdelivr.net" .
grep -r "cdnjs.cloudflare.com" .
grep -r "code.jquery.com" .
grep -r "cdnjs.com" .
```

### 已处理的资源清单

| 资源名称 | 本地路径 | 版本 | 状态 |
|---------|---------|------|------|
| Bootstrap | `/libs/bootstrap/` | 5.3.0 | ✅ 已下载 |
| Bootstrap Icons | `/libs/bootstrap-icons/` | 1.10.0 | ✅ 已下载 |
| jQuery | `/libs/jquery/jquery-3.6.0.min.js` | 3.6.0 | ✅ 已下载 |
| Ant Design | `/libs/antd/` | - | ✅ 已存在 |
| Chart.js | `/external/admin/chart/chart.js` | 2.4.0 | ✅ 已存在 |

### 注意事项

1. **版本控制**：下载的资源应记录版本号，方便后续更新
2. **文件大小**：注意检查下载的文件大小是否正常
3. **路径引用**：确保修改后的路径引用在项目部署后能正确访问
4. **构建部署**：确保本地资源文件会被打包到最终的部署文件中

### 更新指南

当需要更新某个库的版本时：

```bash
# 1. 下载新版本
curl -L https://cdn.jsdelivr.net/npm/library-name@new-version/dist/library.min.js \
  -o src/main/resources/static/libs/library-name/library.min.js

# 2. 测试功能是否正常

# 3. 更新本文件中的版本记录

# 4. 提交代码
git add src/main/resources/static/libs/
git commit -m "chore: 更新library-name到new-version版本"
```

---

## 数据库连接信息

### 开发环境

数据库连接信息通过环境变量配置，请参考 `application-dev.yml` 配置文件。

**主数据源（ads - 广告业务数据主库）**：
- 地址: `${DB_HOST:localhost}:${DB_PORT:3306}`
- 数据库: `${DB_NAME_ADS:ads}`
- 用户名: `${DB_USERNAME:root}`
- 密码: `${DB_PASSWORD:changeme}` (通过环境变量设置)
- JDBC URL: `jdbc:p6spy:mysql://${DB_HOST:localhost}:${DB_PORT:3306}/${DB_NAME_ADS:ads}?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true`

**副数据源（almonds - 仅用于用户登录/JPA）**：
- 地址: `${DB_HOST:localhost}:${DB_PORT:3306}`
- 数据库: `${DB_NAME_ALMONDS:almonds}`
- 用户名: `${DB_USERNAME:root}`
- 密码: `${DB_PASSWORD:changeme}` (通过环境变量设置)
- JDBC URL: `jdbc:p6spy:mysql://${DB_HOST:localhost}:${DB_PORT:3306}/${DB_NAME_ALMONDS:almonds}?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true`

**环境变量说明：**
- `DB_HOST`: 数据库主机地址（默认: localhost）
- `DB_PORT`: 数据库端口（默认: 3306）
- `DB_NAME_ADS`: ads数据库名（默认: ads）
- `DB_NAME_ALMONDS`: almonds数据库名（默认: almonds）
- `DB_USERNAME`: 数据库用户名（默认: root）
- `DB_PASSWORD`: 数据库密码（必须通过环境变量设置）

### 关键表说明

#### ads 数据库（主库）
- `channel` - 渠道表，存储渠道配置信息（包含 json_data 字段用于存储回调模板配置）
- `company` - 广告主表
- `click_record_${date}` - 点击记录表（按日期分表）
- `convert_record` - 转化记录表

#### almonds 数据库（仅登录）
- `t_s_base_user` - 用户表
- 其他 JEECG 系统表

---

**最后更新**: 2024-10-27
**适用范围**: 仅限本项目
**负责人**: 开发团队

