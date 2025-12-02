# 贡献指南

感谢您对联盟广告系统 MVP 项目的关注！本文档将帮助您了解如何为项目做出贡献。

## 🤝 如何贡献

### 1. 报告问题

如果您发现了 Bug 或有功能建议，请创建 Issue：

- **Bug 报告**: 请详细描述问题、复现步骤、预期行为和实际行为
- **功能建议**: 请说明功能需求和使用场景
- **文档改进**: 请指出文档中需要改进的地方

### 2. 提交代码

#### 开发流程

1. **Fork 项目**
   ```bash
   git clone <your-fork-url>
   cd ads
   ```

2. **创建功能分支**
   ```bash
   git checkout -b feature/your-feature-name
   # 或
   git checkout -b fix/your-bug-fix
   ```

3. **编写代码**
   - 遵循项目代码规范
   - 添加必要的注释
   - 编写单元测试

4. **提交更改**
   ```bash
   git add .
   git commit -m "feat: add your feature"
   # 或
   git commit -m "fix: fix your bug"
   ```

5. **推送并创建 PR**
   ```bash
   git push origin feature/your-feature-name
   ```

#### Commit 消息规范

我们使用 [Conventional Commits](https://www.conventionalcommits.org/) 规范：

- `feat`: 新功能
- `fix`: Bug 修复
- `docs`: 文档更新
- `style`: 代码格式调整（不影响功能）
- `refactor`: 代码重构
- `test`: 测试相关
- `chore`: 构建/工具相关

示例：
```
feat: add OpenRTB bid request parser
fix: resolve click tracking duplicate issue
docs: update API documentation
```

### 3. 代码规范

#### Java 代码规范

- 使用 4 空格缩进（不使用 Tab）
- 类名使用 PascalCase
- 方法名和变量名使用 camelCase
- 常量使用 UPPER_SNAKE_CASE
- 每行代码不超过 120 字符
- 添加必要的 JavaDoc 注释

示例：
```java
/**
 * 处理广告点击追踪
 * 
 * @param adId 广告ID
 * @param channelId 渠道ID
 * @return 点击记录
 */
public ClickRecord trackClick(Long adId, Long channelId) {
    // 实现代码
}
```

#### 测试规范

- 每个新功能都应包含单元测试
- 测试覆盖率目标：核心功能 > 80%
- 测试类命名：`ClassNameTest`
- 测试方法命名：`testMethodName_Scenario_ExpectedResult`

示例：
```java
@Test
public void testTrackClick_ValidParams_ReturnsClickRecord() {
    // Given
    Long adId = 1L;
    Long channelId = 1L;
    
    // When
    ClickRecord result = service.trackClick(adId, channelId);
    
    // Then
    assertNotNull(result);
    assertEquals(adId, result.getAdId());
}
```

### 4. Pull Request 规范

#### PR 标题

使用 Conventional Commits 格式：
```
feat: add OpenRTB support
fix: resolve click tracking issue
```

#### PR 描述

请包含以下内容：

1. **变更说明**: 简要描述本次变更
2. **变更类型**: 新功能 / Bug 修复 / 文档更新 / 重构
3. **测试说明**: 如何测试本次变更
4. **相关 Issue**: 关联的 Issue 编号

示例：
```markdown
## 变更说明
添加 OpenRTB Bid Request 解析功能

## 变更类型
- [x] 新功能
- [ ] Bug 修复
- [ ] 文档更新

## 测试说明
1. 运行单元测试: `mvn test`
2. 使用 curl 测试: `curl -X POST http://localhost:9999/bid -d @bid_request.json`

## 相关 Issue
Closes #123
```

#### PR 检查清单

提交 PR 前，请确认：

- [ ] 代码遵循项目规范
- [ ] 添加了必要的测试
- [ ] 更新了相关文档
- [ ] 所有测试通过
- [ ] 没有引入新的警告
- [ ] Commit 消息符合规范

## 🎯 优先贡献方向

### 高优先级

1. **测试用例**
   - 单元测试补充
   - 集成测试
   - 性能测试

2. **OpenRTB 协议支持**
   - Bid Request 解析
   - Bid Response 生成
   - 基础竞价逻辑

3. **性能优化**
   - 数据库查询优化
   - 缓存策略优化
   - 异步处理优化

### 中优先级

1. **文档完善**
   - API 文档（Swagger）
   - 使用示例
   - 最佳实践

2. **监控和告警**
   - Prometheus 指标
   - Grafana 仪表板

3. **协议扩展**
   - 更多 RTA 平台支持

## 📝 代码审查流程

1. **提交 PR** → 自动触发 CI 检查
2. **代码审查** → 维护者审查代码
3. **修改反馈** → 根据反馈修改代码
4. **合并** → 审查通过后合并

## 🐛 Bug 报告模板

```markdown
**Bug 描述**
简要描述 Bug

**复现步骤**
1. 执行操作 A
2. 执行操作 B
3. 看到错误 C

**预期行为**
应该发生什么

**实际行为**
实际发生了什么

**环境信息**
- Java 版本: 21
- Spring Boot 版本: 3.5.0
- 操作系统: macOS 14.0

**日志/截图**
（如果有）
```

## 💡 功能建议模板

```markdown
**功能描述**
简要描述功能需求

**使用场景**
在什么场景下需要这个功能

**解决方案**
建议的实现方案（可选）

**相关 Issue**
（如果有）
```

## 📚 相关资源

- [项目 README](README.md)
- [代码规范](PROJECT_RULES.md)
- [API 文档](docs/API.md)（待完善）

## ❓ 问题咨询

如有疑问，可以通过以下方式联系：

- 创建 [GitHub Issue](https://github.com/your-org/ads/issues)
- 参与 [GitHub Discussions](https://github.com/your-org/ads/discussions)

感谢您的贡献！🎉

