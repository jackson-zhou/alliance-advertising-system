# 安全审计报告 - 密码和敏感信息检查

## 发现的安全问题

### 🔴 严重：配置文件中的硬编码密码

#### 1. admanager 模块
- **文件**: `admanager/src/main/resources/application-dev.yml`
  - 数据库密码: `MyS3cure#Pass2025!` (第8行和第14行)
  
- **文件**: `admanager/src/main/resources/application-prod.yml`
  - 生产数据库密码: `7gVA9663lPwdSWStrmxH` (第8行和第14行) ⚠️ **生产环境密码泄露**

#### 2. ad-delivery 模块
- **文件**: `ad-delivery/src/main/resources/application-dev.yaml`
  - 数据库密码: `MyS3cure#Pass2025!` (第9行)
  - Redis密码: `Redis#Secure2025!` (第27行)
  - Druid监控密码: `cAe3d8dF13` (第22行)

#### 3. rta 模块
- **文件**: `rta/src/main/resources/application-dev.yaml`
  - 数据库密码: `MyS3cure#Pass2025!` (第9行)
  - Redis密码: `Redis#Secure2025!` (第26行)
  - Druid监控密码: `cAe3d8dF13` (第22行)

### 🟡 中等：测试文件中的密钥

#### 1. 微博API密钥
- **文件**: `rta/target/test-classes/weibo.http`
  - Secret: `c4f5fd1cbfdaee5eb6f7aeab5aa0320f` (多处出现)

#### 2. 高途API密钥
- **文件**: `rta/target/test-classes/gaotu/gaotu.json`
  - SecretKey: `HMeD6b6d1F0b74d89FDf0bE431247e015`

#### 3. 其他测试文件
- `rta/target/test-classes/test.http` - 包含多个token示例
- `rta/target/test-classes/baidu_channel/example.txt` - 包含token示例

### 🟢 良好实践
- `ad-delivery/src/main/resources/application-prod.yaml` 和 `rta/src/main/resources/application-prod.yaml` 使用了环境变量 `${DB_PASSWORD}` 和 `${DRUID_PASSWORD}`

## 修复状态

### ✅ 已完成
- [x] 将所有硬编码密码替换为环境变量
- [x] 清理测试文件中的真实密钥

### ⚠️ 待处理
- [ ] 修改生产环境密码（因为已泄露）- **需要运维团队配合**
- [ ] 将敏感配置文件添加到 `.gitignore`（如果尚未添加）

### 2. 已完成的代码修改
所有配置文件中的密码已改为环境变量形式：
```yaml
password: ${DB_PASSWORD}
redis:
  password: ${REDIS_PASSWORD}
druid:
  stat-view-servlet:
    login-password: ${DRUID_PASSWORD}
```

**修改的文件：**
- `admanager/src/main/resources/application-dev.yml` - 使用 `${DB_PASSWORD:changeme}`
- `admanager/src/main/resources/application-prod.yml` - 使用 `${DB_PASSWORD}`（无默认值，必须设置）
- `ad-delivery/src/main/resources/application-dev.yaml` - 使用 `${DB_PASSWORD:changeme}`, `${REDIS_PASSWORD:}`, `${DRUID_PASSWORD:changeme}`
- `rta/src/main/resources/application-dev.yaml` - 使用 `${DB_PASSWORD:changeme}`, `${REDIS_PASSWORD:}`, `${DRUID_PASSWORD:changeme}`

**清理的测试文件：**
- `rta/src/test/resources/weibo.http` - secret 替换为 `YOUR_WEIBO_SECRET_KEY`
- `rta/src/test/resources/gaotu/gaotu.json` - secretKey 替换为 `YOUR_GAOTU_SECRET_KEY`
- `rta/src/test/resources/test.http` - 所有 token 和 access_token 替换为占位符
- `ad-delivery/src/test/resources/weibo.http` - secret 替换为 `YOUR_WEIBO_SECRET_KEY`
- `ad-delivery/src/test/resources/test.http` - 所有 token 和 access_token 替换为占位符

**数据库连接地址改为环境变量：**
- `admanager/src/main/resources/application-dev.yml` - 数据库地址改为 `${DB_HOST:localhost}:${DB_PORT:3306}`
- `admanager/src/main/resources/application-prod.yml` - 数据库地址改为 `${DB_HOST}:${DB_PORT:3306}`（生产环境必须设置）
- `ad-delivery/src/main/resources/application-dev.yaml` - 数据库和Redis地址改为环境变量
- `rta/src/main/resources/application-dev.yaml` - 数据库和Redis地址改为环境变量
- Druid监控IP地址改为 `${DRUID_ALLOW_IP:127.0.0.1}`

**清理的文档文件：**
- `admanager/PROJECT_RULES.md` - 数据库连接信息改为环境变量说明
- `admanager/DOCKER_DEPLOY.md` - 服务器IP地址改为占位符 `YOUR_SERVER_IP`

**环境变量清单：**

开发环境需要设置的环境变量：
- `DB_HOST` - 数据库主机地址（默认: localhost）
- `DB_PORT` - 数据库端口（默认: 3306）
- `DB_NAME` / `DB_NAME_ADS` / `DB_NAME_ALMONDS` - 数据库名称
- `DB_USERNAME` - 数据库用户名（默认: root）
- `DB_PASSWORD` - 数据库密码（必须设置）
- `REDIS_HOST` - Redis主机地址（默认: localhost）
- `REDIS_PORT` - Redis端口（默认: 6379）
- `REDIS_PASSWORD` - Redis密码
- `DRUID_PASSWORD` - Druid监控密码（默认: changeme）
- `DRUID_ALLOW_IP` - Druid监控允许访问的IP（默认: 127.0.0.1）

生产环境必须设置的环境变量（无默认值）：
- `DB_HOST` - 数据库主机地址（必须设置）
- `DB_PASSWORD` - 数据库密码（必须设置）

### 3. 测试文件处理
- [ ] 删除或移动包含真实密钥的测试文件
- [ ] 使用占位符或示例值替代真实密钥
- [ ] 确保测试文件不会被提交到版本控制

### 4. 安全最佳实践
- [ ] 使用密钥管理服务（如 AWS Secrets Manager、HashiCorp Vault）
- [ ] 实施密钥轮换策略
- [ ] 添加 `.gitignore` 规则排除敏感配置文件
- [ ] 使用 pre-commit hooks 防止提交敏感信息

## 受影响文件清单

### 配置文件（需要立即修复）
1. `admanager/src/main/resources/application-dev.yml`
2. `admanager/src/main/resources/application-prod.yml`
3. `ad-delivery/src/main/resources/application-dev.yaml`
4. `rta/src/main/resources/application-dev.yaml`

### 测试文件（建议清理）
1. `rta/target/test-classes/weibo.http`
2. `rta/target/test-classes/gaotu/gaotu.json`
3. `rta/target/test-classes/test.http`
4. `rta/target/test-classes/baidu_channel/example.txt`

## 风险评估

- **生产环境密码泄露**: 🔴 高风险
- **开发环境密码泄露**: 🟡 中风险
- **API密钥泄露**: 🟡 中风险（测试环境）
- **Druid监控密码泄露**: 🟡 中风险

---

**生成时间**: $(date)
**建议**: 立即修复生产环境密码泄露问题，并实施密钥管理最佳实践

