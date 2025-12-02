# 🎯 AdManager

一个功能强大的广告投放管理平台。

## ✨ 项目特点

- **广告主管理**: 完整的广告主信息管理和权限控制
- **媒体渠道管理**: 多渠道投放管理和数据统计
- **广告投放管理**: 广告活动创建、监控和优化
- **数据分析**: 实时数据报表和转化率分析
- **财务报告**: 成本、收入、ROI等财务指标
- **用户权限**: 完整的用户认证和权限管理系统

## 🚀 快速开始

### 环境要求

- Java 8 或更高版本
- Maven 3.6+

### 运行方式

#### 方式 1: 使用 Maven 运行
```bash
mvn exec:java -Dexec.mainClass="com.admanager.AdManagerApplication"
```

#### 方式 2: 编译后运行
```bash
# 编译项目
mvn clean compile

# 运行主类
mvn exec:java -Dexec.mainClass="com.admanager.AdManagerApplication"
```

#### 方式 3: 打包后运行
```bash
# 打包项目
mvn clean package

# 运行 JAR 文件
java -jar target/admanager-2.0.0.jar
```

## 🏗️ 项目结构

```
admanager/
├── src/
│   ├── main/
│   │   ├── java/com/admanager/
│   │   │   ├── AdManagerApplication.java   # 主应用类
│   │   │   ├── controller/                 # 控制器层
│   │   │   ├── service/                    # 服务层
│   │   │   ├── entity/                     # 实体类
│   │   │   ├── repository/                 # 数据访问层
│   │   │   ├── config/                     # 配置类
│   │   │   └── util/                       # 工具类
│   │   └── resources/
│   │       ├── application.yml             # 配置文件
│   │       ├── static/                     # 静态资源
│   │       └── templates/                  # 模板文件
│   └── test/
│       └── java/com/admanager/             # 测试代码目录
├── pom.xml                                 # Maven 配置
└── README.md                               # 项目说明
```

## 🔧 技术栈

- **Java**: 8+
- **Spring Boot**: 2.7.18
- **Spring Data JPA**: 数据持久化
- **MySQL**: 数据库
- **Thymeleaf**: 模板引擎
- **Bootstrap**: 前端UI框架
- **Chart.js**: 数据可视化
- **Maven**: 构建工具

## 📊 功能特性

### 核心功能
1. **广告主管理**: 广告主信息管理、权限控制
2. **媒体渠道管理**: 多渠道投放管理、数据统计
3. **广告投放管理**: 广告活动创建、监控、优化
4. **数据分析**: 实时报表、转化率分析
5. **财务报告**: 成本收入分析、ROI计算
6. **用户管理**: 登录认证、权限控制

### 输出示例
```
🚀 AdManager started successfully!
📱 Welcome to AdManager - Advertising Management Platform
🔍 Version: 2.0.0
⏰ Started at: 2025-01-15 21:14:00
✅ Application is running successfully!

📊 Platform Features:
- Advertiser Management: ✅
- Media Channel Management: ✅
- Campaign Management: ✅
- Data Analytics: ✅
- Financial Reports: ✅
- User Authentication: ✅

🎯 Key Capabilities:
1. Multi-channel ad campaign management
2. Real-time data analytics and reporting
3. Comprehensive financial tracking
4. User role-based access control
5. Mobile-responsive web interface

🏗️ Technology Stack:
- Spring Boot 2.7.18
- MySQL Database
- Thymeleaf Templates
- Bootstrap UI
- Chart.js Visualization

✨ AdManager is ready for advertising management!
```

## 🚀 部署

### 开发环境
```bash
# 克隆项目
git clone <repository-url>
cd admanager

# 运行应用
mvn exec:java -Dexec.mainClass="com.admanager.AdManagerApplication"
```

### 生产环境
```bash
# 打包
mvn clean package

# 部署 JAR 文件
java -jar admanager-2.0.0.jar
```

## 🔍 故障排除

### 常见问题

1. **Java 版本问题**
   - 确保使用 Java 8 或更高版本
   - 检查 `java -version` 命令输出

2. **Maven 问题**
   - 确保 Maven 已正确安装
   - 检查 `mvn -version` 命令输出

3. **编译错误**
   - 运行 `mvn clean compile` 清理并重新编译
   - 检查 Java 源代码语法

## 📈 扩展计划

### 短期目标
- [ ] 添加更多数据可视化图表
- [ ] 实现实时数据推送
- [ ] 添加移动端适配
- [ ] 完善权限管理

### 长期目标
- [ ] 支持更多广告平台集成
- [ ] 添加AI智能优化建议
- [ ] 实现自动化投放
- [ ] 支持多租户架构

## 🤝 贡献指南

1. Fork 项目
2. 创建功能分支
3. 提交更改
4. 推送到分支
5. 创建 Pull Request

## 📋 项目规范

本项目遵循严格的开发规范，详情请查看 [PROJECT_RULES.md](PROJECT_RULES.md)。

### 重要规范摘要

- **禁止使用外部CDN链接**: 所有外部资源必须下载到本地使用
- **本地资源存放**: `/src/main/resources/static/libs/` 目录
- **检查外链**: 运行 `./check-external-links.sh` 检查是否存在外链

### 快速检查

```bash
# 检查项目中是否存在外链
./check-external-links.sh
```

## 📄 许可证

本项目采用 MIT 许可证 - 查看 [LICENSE](LICENSE) 文件了解详情。

## 🙏 致谢

感谢所有为这个项目做出贡献的开发者和用户。

---

**使用 ❤️ 构建的专业广告管理平台**
# Build trigger Tue Sep 16 00:58:09 CST 2025
