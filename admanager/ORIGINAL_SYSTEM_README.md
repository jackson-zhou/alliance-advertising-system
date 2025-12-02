# 原系统复用指南

## 🎯 目标

将原来位于 `/Users/jackson.zhou/work/html` 的广告统计系统集成到新的Spring Boot项目中，实现：
1. 复用原来的HTML页面
2. 复用原来的数据库数据
3. 保持原有的功能和界面

## 📁 原系统结构

```
/Users/jackson.zhou/work/html/
├── index.html                    # 原系统首页
└── admin/                       # 管理后台
    ├── statMain.html            # 统计主页
    ├── weibo.html               # 微博页面
    ├── financeReport.html       # 财务报告
    ├── rtaStat.html             # RTA统计
    ├── clickRecord.html         # 点击记录
    ├── clickStat.html           # 点击统计
    ├── convertStat.html         # 转化统计
    ├── adReport.html            # 广告报告
    ├── adReportOpen.html        # 广告报告开放
    ├── adDeclineAnalysis.html   # 广告拒绝分析
    ├── chart/                   # 图表库
    ├── element/                 # Element UI
    └── vue/                     # Vue.js
```

## 🔧 配置说明

### 1. 静态资源配置

在 `StaticResourceConfig.java` 中配置了外部HTML文件路径：

```java
registry.addResourceHandler("/admin/**")
    .addResourceLocations("file:/Users/jackson.zhou/work/html/admin/");

registry.addResourceHandler("/original/**")
    .addResourceLocations("file:/Users/jackson.zhou/work/html/");
```

### 2. 页面路由

在 `OriginalController.java` 中提供了友好的路由：

- `/original/admin/statMain` → 统计主页
- `/original/admin/weibo` → 微博页面
- `/original/admin/financeReport` → 财务报告
- 等等...

### 3. API接口

在 `ApiController.java` 中实现了原系统需要的API接口：

- `/admin/api/report/adList` - 广告列表
- `/admin/api/report/channelList` - 渠道列表
- `/admin/api/report/companyList` - 公司列表
- `/admin/api/chart/convertChart` - 转化图表
- `/admin/api/chart/adChart` - 广告图表
- 等等...

## 🚀 使用方法

### 1. 直接访问原HTML文件

```
http://localhost:8080/admin/statMain.html
http://localhost:8080/admin/weibo.html
http://localhost:8080/admin/financeReport.html
```

### 2. 通过控制器路由访问

```
http://localhost:8080/original/admin/statMain
http://localhost:8080/original/admin/weibo
http://localhost:8080/original/admin/financeReport
```

### 3. 测试页面

```
http://localhost:8080/original-test
```

## 📊 数据库集成

### 1. 当前状态

目前API接口返回模拟数据，需要根据实际数据库结构进行集成。

### 2. 需要集成的数据表

根据原系统的API调用，需要以下数据表：

- **广告表** (ads)
- **渠道表** (channel) 
- **公司表** (companie)
- **点击记录表** (click_records)
- **转化记录表** (conversions)
- **财务数据表** (finance_data)
- **RTA数据表** (rta_data)

### 3. 集成步骤

1. **分析原数据库结构**
   ```sql
   -- 查看原数据库表结构
   SHOW TABLES;
   DESCRIBE table_name;
   ```

2. **创建对应的实体类**
   ```java
   @Entity
   @Table(name = "ads")
   public class Ad {
       // 广告实体
   }
   ```

3. **实现数据访问层**
   ```java
   @Repository
   public interface AdRepository extends JpaRepository<Ad, Long> {
       // 数据访问方法
   }
   ```

4. **更新API接口**
   ```java
   @GetMapping("/report/adList")
   public List<Ad> getAdList(@RequestParam String userCode) {
       return adRepository.findByUserCode(userCode);
   }
   ```

## 🔍 测试验证

### 1. 页面访问测试

```bash
# 测试原系统页面
curl http://localhost:8080/admin/statMain.html

# 测试控制器路由
curl http://localhost:8080/original/admin/statMain

# 测试API接口
curl http://localhost:8080/admin/api/report/adList?userCode=admin
```

### 2. 功能验证

- [ ] 原HTML页面可以正常访问
- [ ] 页面样式和布局正常
- [ ] JavaScript功能正常
- [ ] API接口返回数据
- [ ] 图表正常显示

## 🚧 注意事项

### 1. 文件路径

确保原HTML文件路径正确：
```
/Users/jackson.zhou/work/html/
```

### 2. 权限控制

原系统页面目前没有权限控制，生产环境需要添加：
- 登录验证
- 角色权限
- 访问日志

### 3. 跨域问题

原系统可能涉及跨域请求，已配置CORS支持：
```java
@CrossOrigin(origins = "*")
```

### 4. 静态资源缓存

配置了无缓存模式，便于开发调试：
```java
.setCachePeriod(0)
```

## 📈 下一步计划

1. **数据库集成**
   - 分析原数据库结构
   - 创建对应的实体类
   - 实现数据访问层

2. **功能完善**
   - 完善API接口实现
   - 添加数据验证
   - 实现错误处理

3. **性能优化**
   - 添加缓存机制
   - 优化数据库查询
   - 实现分页功能

4. **安全加固**
   - 添加权限控制
   - 实现数据加密
   - 添加访问日志

## 🎉 总结

通过以上配置，我们已经成功实现了：

✅ **原HTML页面复用** - 可以直接访问原来的页面  
✅ **友好路由支持** - 提供简洁的URL路径  
✅ **API接口框架** - 为数据集成做好准备  
✅ **跨域支持** - 解决前端请求问题  
✅ **测试页面** - 便于功能验证  

现在你可以通过 `http://localhost:8080/original-test` 来测试原系统的各个功能！
