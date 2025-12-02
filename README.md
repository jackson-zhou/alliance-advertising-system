# 🎯 Alliance Advertising System

> **🚀 开箱即用的网盟广告管理系统** - 一个功能完整的联盟广告平台，包含点击追踪、转化回调、数据统计等核心功能，可直接部署使用。  
> **Ready-to-Use Alliance Advertising Platform** - A complete alliance advertising system with click tracking, conversion callbacks, data analytics, and more. Ready to deploy.

[![Java](https://img.shields.io/badge/Java-21-orange.svg)](https://www.oracle.com/java/)  
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.0-brightgreen.svg)](https://spring.io/projects/spring-boot)  
[![License](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)  
[![Status](https://img.shields.io/badge/Status-Production%20Ready-green.svg)](README.md)

> **💡 为什么选择这个项目？**
> 
> *   ✅ **开箱即用** - 完整的网盟广告管理系统，无需从零开发
> *   ✅ **功能完整** - 点击追踪、转化回调、数据统计、RTA 决策一应俱全
> *   ✅ **生产可用** - 已在生产环境验证，稳定可靠
> *   ✅ **易于扩展** - 清晰的代码结构，方便二次开发
> *   ✅ **技术先进** - Java 21 + Spring Boot 3.5.0，采用现代技术栈

## 📋 目录

*   [项目概述](#%E9%A1%B9%E7%9B%AE%E6%A6%82%E8%BF%B0)
*   [✅ 已实现功能](#-%E5%B7%B2%E5%AE%9E%E7%8E%B0%E5%8A%9F%E8%83%BD)
*   [🚧 计划实现功能](#-%E8%AE%A1%E5%88%92%E5%AE%9E%E7%8E%B0%E5%8A%9F%E8%83%BD)
*   [❌ 不支持功能](#-%E4%B8%8D%E6%94%AF%E6%8C%81%E5%8A%9F%E8%83%BD)
*   [🚀 快速开始](#-%E5%BF%AB%E9%80%9F%E5%BC%80%E5%A7%8B)
*   [🧪 测试示例](#-%E6%B5%8B%E8%AF%95%E7%A4%BA%E4%BE%8B)
*   [💡 贡献指南](#-%E6%AC%A2%E8%BF%8E%E8%B4%A1%E7%8C%AE)
*   [📚 项目结构](#-%E9%A1%B9%E7%9B%AE%E7%BB%93%E6%9E%84)

## 项目概述

这是一个**开箱即用的网盟广告管理系统**，提供完整的联盟广告平台功能。系统包含广告主管理、媒体渠道管理、广告投放、点击追踪、转化回调、数据统计等核心模块，可直接部署使用，也支持根据业务需求进行二次开发。

### ✨ 核心价值

*   **节省开发时间** - 无需从零开发，直接使用或基于此系统扩展
*   **功能完整** - 覆盖网盟广告业务全流程，减少集成成本
*   **生产验证** - 已在生产环境稳定运行，可直接用于业务
*   **技术先进** - 采用 Java 21 和 Spring Boot 3.5.0，代码质量高
*   **易于维护** - 清晰的架构设计，便于团队协作和长期维护

### 🌟 项目亮点

*   **智能投放提示** - 广告投放页面可实时提示"广告主"与"媒体"的注意事项，为投放人员提供参考，降低投放错误率
*   **自动参数校验与修复** - 针对特定广告主（如淘宝闪购、优酷、百度等），系统会自动校验点击/RTA/DP 参数的宏设置是否正确，并自动修复 DP 参数链接，确保投放成功率

> **⚠️ 重要说明**:
> 
> *   本项目是**联盟广告系统**，**不涉及 RTB（实时竞价）**
> *   RTA（Real-Time API）用于与媒体平台实时交互，进行广告决策和用户定向
> *   联盟广告模式：广告主通过联盟平台投放广告，按效果（CPA/CPC）结算
> *   RTB 模式：程序化广告竞价，需要 DSP/SSP 平台，本项目**不支持**

### 联盟广告 vs RTB

| 特性 | 联盟广告（本项目） | RTB（不支持） |
| --- | --- | --- |
| 模式 | 联盟平台对接媒体 | 程序化竞价 |
| 协议 | RTA（Real-Time API） | OpenRTB |
| 结算 | CPA/CPC 按效果结算 | CPM/CPC 竞价结算 |
| 决策 | 实时用户定向决策 | 实时竞价出价 |
| 平台 | 联盟平台 + 媒体平台 | DSP + SSP + ADX |

包含三个主要模块：

*   **admanager** - 广告管理后台（广告主、媒体、投放管理）
*   **ad-delivery** - 广告投放服务（点击追踪、转化回调、曝光追踪）
*   **rta** - RTA 实时决策服务（与媒体平台实时交互，进行广告决策）

### 技术栈

*   **Java 21** - 现代 Java 特性支持
*   **Spring Boot 3.5.0** - 统一框架版本
*   **MySQL** - 数据持久化
*   **Redis** - 缓存和限流
*   **MyBatis Plus** - ORM 框架
*   **Maven** - 构建工具

---

## ✅ 已实现功能

> **💼 生产级功能** - 以下功能已在生产环境验证，可直接使用

### 核心功能

#### 1\. 广告点击追踪 ✅

*   **端点**: `GET /click`
*   **功能**: 接收广告点击请求，记录点击数据
*   **支持**:
    *   异步追踪（ASYNC）
    *   302 重定向追踪（REDIRECT）
    *   点击去重（基于 MAC/IP）
    *   点击限流（分钟/小时/日）

**示例请求**:

```
curl "http://localhost:9999/click?adId=1&channelId=1&ip=192.168.1.1&mac=abc123"
```

#### 2\. 转化回调处理 ✅

*   **端点**: `GET /convert`
*   **功能**: 接收转化回调，更新转化状态
*   **支持**:
    *   转化状态管理（收到/已转化/已通知/已核减）
    *   回调重试机制
    *   转化数据统计

**示例请求**:

```
curl "http://localhost:9999/convert?clickId=xxx&convertType=1"
```

#### 3\. 广告曝光追踪 ✅

*   **端点**: `GET /expose`
*   **功能**: 记录广告曝光事件
*   **支持**: 随机曝光、曝光统计

**示例请求**:

```
curl "http://localhost:9999/expose?adId=1&channelId=1"
```

#### 4\. 管理后台 API ✅

*   **广告主管理**: CRUD 操作
*   **媒体渠道管理**: CRUD 操作
*   **广告投放管理**: 创建、编辑、监控
*   **数据报表**: 广告报表、媒体报表、转化统计

#### 5\. 数据统计 ✅

*   点击统计（分钟级）
*   转化统计
*   广告报表
*   媒体报表
*   财务报告

### 技术特性

*   ✅ **Java 21** - 现代 Java 特性，性能优异
*   ✅ **Spring Boot 3.5.0** - 统一框架版本，易于维护
*   ✅ **MySQL** - 成熟稳定的数据持久化方案
*   ✅ **Redis** - 高性能缓存和限流支持
*   ✅ **RESTful API** - 标准化的 API 设计，易于集成
*   ✅ **日志和监控** - 完善的日志记录和健康检查
*   ✅ **MyBatis Plus** - 高效的 ORM 框架，开发效率高

### 🎯 适用场景

*   **网盟广告平台** - 搭建自己的联盟广告平台
*   **广告代理公司** - 管理多个广告主和媒体渠道
*   **广告主自建系统** - 广告主自建投放管理系统
*   **二次开发基础** - 作为基础框架进行定制开发
*   **学习参考** - 学习网盟广告系统架构和实现

---

## 🚧 计划实现功能

> **持续改进** - 虽然系统已可用于生产，但我们仍在持续优化和扩展功能

### 短期计划（1-3 个月）

**完善广告主与媒体校验机制**

*   完善广告主 + 媒体的参数校验规则
*   提高广告投放成功率
*   扩展更多广告主的自动校验和修复规则
*   优化投放提示的准确性和及时性

### 更多功能

 **RTA 协议扩展**

*   更多媒体平台 RTA 适配
*   统一 RTA 接口抽象
*   RTA 决策算法优化

 **性能优化**

*   异步处理优化
*   数据库连接池调优
*   Redis 缓存策略优化

 **测试覆盖**

*   单元测试补充
*   集成测试
*   性能测试

 **文档完善**

*   API 文档（Swagger/OpenAPI）
*   部署文档
*   开发指南

### 中期计划（3-6 个月）

 **RTA 决策算法优化**

*   基于历史数据的转化率预测
*   智能用户定向策略
*   A/B 测试框架

 **多租户支持**

*   数据隔离
*   权限管理增强

 **监控和告警**

*   Prometheus 指标
*   Grafana 仪表板
*   告警规则

 **RTA 协议扩展**

*   更多媒体平台 RTA 适配器
*   统一 RTA 接口规范
*   协议版本兼容处理

### 长期计划（6+ 个月）

 **机器学习集成**

*   转化率预测模型
*   用户画像分析
*   智能定向决策

 **高可用架构**

*   分布式部署
*   负载均衡
*   故障恢复

 **国际化**

*   多语言支持
*   时区处理

---

## ❌ 不支持功能

> **明确边界** - 以下功能不在当前版本范围内，帮助您了解系统定位

### 当前限制

*   ❌ **实时竞价（RTB）** - 本项目是联盟广告系统，**不涉及 RTB 实时竞价**。RTB 是程序化广告的另一种模式，需要 DSP/SSP 平台支持
*   ❌ **OpenRTB 协议** - OpenRTB 主要用于 RTB 场景，本项目专注于联盟广告的 RTA 模式
*   ❌ **DSP/SSP 平台** - 不包含需求方平台（DSP）和供应方平台（SSP）功能
*   ❌ **广告创意管理** - 不包含广告素材上传和管理
*   ❌ **支付结算** - 不包含财务结算和支付功能
*   ❌ **移动端 SDK** - 不包含 iOS/Android SDK
*   ❌ **视频广告** - 当前仅支持展示和点击广告
*   ❌ **多语言界面** - 当前仅支持中文

### 已知问题

*   ⚠️ 部分 API 缺少完整的错误处理
*   ⚠️ 测试覆盖率较低
*   ⚠️ 文档需要进一步完善
*   ⚠️ 性能优化空间较大

---

## 🚀 快速开始

### 环境要求

*   **Java**: 21+
*   **Maven**: 3.6+
*   **MySQL**: 8.0+
*   **Redis**: 6.0+（可选，用于缓存和限流）

### 1\. 克隆项目

```
git clone <repository-url>
cd ads
```

### 2\. 配置数据库

项目使用两个数据库：

*   **ads**: 主数据库，存储广告、渠道、点击记录等业务数据
*   **almonds**: 认证数据库，存储用户信息和文档管理数据

#### 方式一：使用初始化脚本（推荐）

```
# 执行完整初始化脚本（初始化两个数据库）
mysql -u root -p < database_init_all.sql

# 或者分别初始化
mysql -u root -p < database_init_ads.sql      # 初始化 ads 数据库
mysql -u root -p < database_init_almonds.sql  # 初始化 almonds 数据库
```

#### 方式二：手动创建

```
# 创建数据库
mysql -u root -p -e "CREATE DATABASE ads CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
mysql -u root -p -e "CREATE DATABASE almonds CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"

# 执行初始化脚本
mysql -u root -p ads < database_init_ads.sql
mysql -u root -p almonds < database_init_almonds.sql
```

#### 配置数据库连接

编辑各模块的 `application.yaml` 配置文件：

```
# ads 数据库连接
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/ads?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai
    username: your_username
    password: your_password

# almonds 数据库连接（用于认证）
# 配置在 DataSourceConfig 中，支持环境变量
# DB_HOST, DB_PORT, DB_NAME_ALMONDS, DB_USERNAME, DB_PASSWORD
```

**数据库初始化脚本说明：**

*   `database_init_ads.sql` - ads 数据库初始化脚本（包含所有业务表）
*   `database_init_almonds.sql` - almonds 数据库初始化脚本（用户和文档表）
*   `database_init_all.sql` - 一键初始化所有数据库（需要先执行前两个脚本）

### 3\. 编译项目

```
# 编译所有模块
cd admanager && mvn clean compile && cd ..
cd rta && mvn clean compile && cd ..
cd ad-delivery && mvn clean compile && cd ..
```

### 4\. 运行服务

#### 启动 ad-delivery（投放服务）

```
cd ad-delivery
mvn spring-boot:run
# 或
java -jar target/ads-1.0-SNAPSHOT.jar
```

服务默认运行在 `http://localhost:9999`

#### 启动 admanager（管理后台）

```
cd admanager
mvn spring-boot:run
# 或
java -jar target/admanager-2.0.0.jar
```

服务默认运行在 `http://localhost:8080`

#### 启动 rta（RTA 服务）

```
cd rta
mvn spring-boot:run
# 或
java -jar target/ads-1.0-SNAPSHOT.jar
```

### 5\. 验证服务

```
# 健康检查
curl http://localhost:9999/actuator/health
curl http://localhost:8080/actuator/health

# 测试点击追踪
curl "http://localhost:9999/click?adId=1&channelId=1&ip=192.168.1.1"
```

---

## 🧪 测试示例

### 1\. 点击追踪测试

```
# 基本点击请求
curl -X GET "http://localhost:9999/click?adId=1&channelId=1&ip=192.168.1.1&mac=test123&ua=Mozilla/5.0"

# 带完整参数的点击请求
curl -X GET "http://localhost:9999/click?adId=1&channelId=1&ip=192.168.1.1&mac=test123&ua=Mozilla/5.0&idfa=xxx&imei=yyy&oaid=zzz"
```

**预期响应**:

*   **ASYNC 模式**: JSON 响应 `{"code":200,"data":{...}}`
*   **REDIRECT 模式**: 302 重定向到追踪 URL

### 2\. 转化回调测试

```
# 转化回调
curl -X GET "http://localhost:9999/convert?clickId=test-click-id-123&convertType=1"
```

**预期响应**:

```
{
  "code": 200,
  "message": "success",
  "data": null
}
```

### 3\. 曝光追踪测试

```
curl -X GET "http://localhost:9999/expose?adId=1&channelId=1&ip=192.168.1.1"
```

### 4\. 管理 API 测试

```
# 获取广告主列表
curl -X GET "http://localhost:8080/company/api/list?page=1&rows=10"

# 获取媒体列表
curl -X GET "http://localhost:8080/channel/api/list?page=1&rows=10"
```

### 5\. 完整流程测试

```
# 1. 创建广告主
curl -X POST "http://localhost:8080/company/api/add" \
  -H "Content-Type: application/json" \
  -d '{"name":"测试广告主","status":true}'

# 2. 创建媒体
curl -X POST "http://localhost:8080/channel/api/add" \
  -H "Content-Type: application/json" \
  -d '{"name":"测试媒体","status":true}'

# 3. 创建广告投放
curl -X POST "http://localhost:8080/api/promotion/add" \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "companyId=1&adName=测试广告&channelId=1&traceUrl=https://example.com/track"

# 4. 模拟点击
curl "http://localhost:9999/click?adId=1&channelId=1&ip=192.168.1.1"

# 5. 模拟转化
curl "http://localhost:9999/convert?clickId=<click-id>&convertType=1"
```

---

## 💡 欢迎贡献

我们欢迎社区贡献！特别是以下方面：

### 🎯 优先贡献方向

#### 1\. **测试用例** 🧪

*   单元测试补充
*   集成测试
*   性能测试
*   端到端测试

**示例**:

```java
@Test
public void testClickTracking() {
    // 测试点击追踪逻辑
}
```

#### 2\. **RTA 协议扩展** 📡

*   更多媒体平台 RTA 适配器
*   统一 RTA 接口抽象
*   自定义协议支持

**示例**:

```java
public class RtaAdapter {
    public RtaResponse process(RtaRequest request) {
        // 处理 RTA 请求
    }
}
```

#### 3\. **性能优化** ⚡

*   数据库查询优化
*   缓存策略优化
*   异步处理优化
*   连接池调优

**示例**:

```java
// 优化建议：使用批量插入
@Async
public void batchInsertClicks(List<ClickRecord> clicks) {
    // 批量插入优化
}
```

#### 4\. **文档完善** 📚

*   API 文档补充
*   代码注释完善
*   使用示例
*   最佳实践指南

#### 5\. **功能增强** 🚀

*   竞价算法实现
*   监控告警
*   数据分析功能
*   UI 改进

### 贡献流程

**Fork 项目**

**创建功能分支**

**提交更改**

**创建 Pull Request**

*   在 GitHub 上创建 PR
*   描述你的更改和原因
*   关联相关 Issue（如果有）

### 代码规范

*   遵循 Java 编码规范
*   使用 4 空格缩进
*   添加必要的注释
*   编写单元测试
*   更新相关文档

### 报告问题

如发现问题，请创建 Issue：

*   🐛 Bug 报告
*   💡 功能建议
*   📖 文档改进
*   ❓ 问题咨询

---

## 📚 项目结构

```
ads/
├── admanager/              # 广告管理后台
│   ├── src/main/java/     # Java 源代码
│   ├── src/main/resources/# 配置文件
│   ├── frontend/          # React 前端
│   └── pom.xml            # Maven 配置
│
├── ad-delivery/           # 广告投放服务
│   ├── src/main/java/    # Java 源代码
│   ├── src/main/resources/# 配置文件
│   └── pom.xml           # Maven 配置
│
├── rta/                   # RTA 实时决策服务
│   ├── src/main/java/    # Java 源代码
│   ├── src/main/resources/# 配置文件
│   └── pom.xml           # Maven 配置
│
└── README.md             # 项目说明（本文件）
```

### 模块说明

#### admanager（管理后台）

*   **端口**: 8080
*   **功能**:
    *   广告主管理
    *   媒体渠道管理
    *   广告投放管理
    *   数据报表
    *   用户权限管理

#### ad-delivery（投放服务）

*   **端口**: 9999（可配置）
*   **功能**:
    *   点击追踪 (`/click`)
    *   转化回调 (`/convert`)
    *   曝光追踪 (`/expose`)
    *   数据统计

#### rta（RTA 服务）

*   **端口**: 可配置
*   **功能**:
    *   RTA 实时决策（与媒体平台实时交互）
    *   多平台 RTA 适配（百度、快手、微博等）
    *   用户定向和广告决策

---

## 📊 API 端点速查

### ad-delivery 服务

| 端点 | 方法 | 说明 |
| --- | --- | --- |
| `/click` | GET | 广告点击追踪 |
| `/convert` | GET | 转化回调 |
| `/expose` | GET | 广告曝光追踪 |
| `/actuator/health` | GET | 健康检查 |

### admanager 服务

| 端点 | 方法 | 说明 |
| --- | --- | --- |
| `/company/api/list` | GET | 获取广告主列表 |
| `/channel/api/list` | GET | 获取媒体列表 |
| `/api/promotion/add` | POST | 创建广告投放 |
| `/convert-record/api/list` | GET | 获取转化记录 |

---

## 🔧 配置说明

### 数据库配置

编辑 `src/main/resources/application.yaml`:

```
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/ads?useUnicode=true&characterEncoding=utf8
    username: ${DB_USERNAME:root}
    password: ${DB_PASSWORD:password}
```

### Redis 配置（可选）

```
spring:
  redis:
    host: ${REDIS_HOST:localhost}
    port: ${REDIS_PORT:6379}
    password: ${REDIS_PASSWORD:}
```

### 环境变量

支持通过环境变量配置：

*   `DB_USERNAME` - 数据库用户名
*   `DB_PASSWORD` - 数据库密码
*   `REDIS_HOST` - Redis 主机
*   `REDIS_PORT` - Redis 端口
*   `SERVER_PORT` - 服务端口

---

## 📝 许可证

本项目采用 [MIT License](LICENSE) 许可证。

---

## 🙏 致谢

感谢所有为这个项目做出贡献的开发者和用户！

---

## 📞 联系方式

*   **Issues**: [GitHub Issues](https://github.com/your-org/ads/issues)
*   **Discussions**: [GitHub Discussions](https://github.com/your-org/ads/discussions)

---

## 🎉 开始使用

```
# 1. 克隆项目
git clone <repository-url>
cd ads

# 2. 配置数据库（编辑 application.yaml）
# 3. 启动服务
cd ad-delivery && mvn spring-boot:run

# 4. 测试功能
curl "http://localhost:9999/click?adId=1&channelId=1&ip=192.168.1.1"
```

**🎯 立即开始** - 系统已可用于生产环境，欢迎使用和反馈！

**Made with ❤️ by the community**