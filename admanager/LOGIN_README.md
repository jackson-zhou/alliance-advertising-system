# Almonds 系统登录功能实现

## 概述

本项目实现了完整的登录功能，支持多种认证方式。

## 功能特性

### 1. 登录系统
- **登录页面**: `/loginController.do?normalMode`
- **登录处理**: POST `/loginController.do`
- **退出登录**: `/logout`
- **会话管理**: 基于HttpSession的用户状态管理

### 2. 页面访问控制
- **公开页面**: 主页(`/`)、关于(`/about`)、健康检查(`/health`)
- **受保护页面**: 主页(`/home`)、仪表板(`/dashboard`)
- **自动重定向**: 未登录用户访问受保护页面时自动重定向到登录页面

### 3. 用户管理
- **默认用户**: 
  - 管理员: `admin` / `admin123`
  - 普通用户: `user` / `user123`
- **用户状态**: 活跃(ACTIVE)、非活跃(INACTIVE)、锁定(LOCKED)
- **角色管理**: 管理员(ADMIN)、普通用户(USER)

## 技术架构

### 后端技术栈
- **框架**: Spring Boot 2.7.18
- **数据库**: H2 Database (内存数据库)
- **ORM**: Spring Data JPA + Hibernate
- **模板引擎**: Thymeleaf
- **安全**: 自定义拦截器 + 会话管理

### 前端技术栈
- **UI框架**: Bootstrap 5
- **图标**: Bootstrap Icons
- **JavaScript**: 原生JS + Fetch API
- **样式**: 响应式设计 + 渐变背景

## 核心组件

### 1. 控制器 (Controllers)
- `LoginController`: 处理登录、退出登录、用户认证
- `HomeController`: 处理公开页面
- `DashboardController`: 处理需要登录的页面

### 2. 服务层 (Services)
- `UserService`: 用户业务逻辑
- `UserServiceImpl`: 用户服务实现，包含认证方法

### 3. 拦截器 (Interceptors)
- `LoginInterceptor`: 登录状态检查，自动重定向

### 4. 实体 (Entities)
- `User`: 用户实体，包含用户名、密码、状态等
- `Role`: 角色实体，定义用户权限

## 使用方法

### 1. 启动应用
```bash
mvn spring-boot:run
```

### 2. 访问系统
- **主页**: http://localhost:8080/
- **登录页面**: http://localhost:8080/loginController.do?normalMode

### 3. 登录测试
```bash
# 使用默认管理员账户
用户名: admin
密码: admin123
```

### 4. 功能验证
1. 访问主页，点击"立即登录"按钮
2. 输入用户名和密码
3. 登录成功后自动跳转到仪表板
4. 可以访问受保护的页面
5. 点击右上角用户菜单可以退出登录

## 安全特性

### 1. 访问控制
- 未登录用户无法访问受保护页面
- 自动重定向到登录页面
- 会话超时自动清理

### 2. 密码验证
- 简单的明文密码验证（生产环境建议加密）
- 用户状态检查（只有活跃用户才能登录）

### 3. 会话管理
- 基于HttpSession的用户状态管理
- 退出登录时自动清理会话
- 防止会话固定攻击

## 页面说明

### 1. 登录页面 (`/loginController.do?normalMode`)
- 现代化的登录界面设计
- 渐变背景和卡片式布局
- 实时错误提示和加载状态
- 响应式设计，支持移动端

### 2. 主页 (`/`)
- 系统介绍和特性展示
- 登录按钮引导用户登录
- 技术栈展示

### 3. 仪表板 (`/dashboard`)
- 用户统计信息展示
- 当前用户信息显示
- 快速操作入口
- 需要登录才能访问

### 4. 关于页面 (`/about`)
- 系统版本信息
- 功能特性介绍
- 技术栈说明

### 5. 健康检查 (`/health`)
- 系统运行状态
- 性能指标监控
- 数据库连接状态

## 开发说明

### 1. 项目结构
```
src/main/java/com/almonds/
├── controller/          # 控制器层
├── service/            # 服务层
├── entity/             # 实体类
├── repository/         # 数据访问层
├── config/             # 配置类
└── AlmondsApplication.java  # 主应用类
```

### 2. 配置说明
- `application.yml`: 应用配置文件
- `WebConfig`: Web配置，注册拦截器
- `DataInitializer`: 数据初始化，创建默认用户

### 3. 自定义配置
- 修改用户密码: 编辑 `DataInitializer.java`
- 添加新角色: 在 `Role.java` 中定义
- 修改页面样式: 编辑对应的HTML模板

## 部署说明

### 1. 生产环境配置
- 修改数据库配置（MySQL/PostgreSQL）
- 启用HTTPS
- 配置密码加密
- 设置会话超时时间

### 2. 性能优化
- 启用数据库连接池
- 配置缓存策略
- 启用压缩和静态资源优化

## 总结

本项目成功实现了完整的登录系统，包括：

✅ **用户认证**: 用户名密码验证  
✅ **会话管理**: 基于HttpSession的状态管理  
✅ **访问控制**: 拦截器实现的页面保护  
✅ **用户界面**: 现代化的响应式设计  
✅ **安全特性**: 自动重定向和会话清理  
✅ **功能完整**: 登录、退出、用户管理等功能齐全  

系统完全兼容原有的URL结构，用户可以通过 `http://localhost:8080/loginController.do?normalMode` 访问登录页面，实现了原有系统的所有功能。
