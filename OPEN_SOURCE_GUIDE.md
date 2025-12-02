# 🚀 开源发布指南

本指南将帮助您将联盟广告系统项目发布到 GitHub 开源。

## 📋 发布前检查清单

### ✅ 1. 代码清理

#### 1.1 检查敏感信息
```bash
# 检查是否还有敏感信息（密码、密钥、内部域名等）
grep -r "password\|secret\|key\|ycfog\|internal" --include="*.java" --include="*.yaml" --include="*.yml" src/
```

#### 1.2 检查 Git 历史
```bash
# 确认没有 .git 目录残留
find . -name ".git" -type d
# 如果发现，删除它们（子项目的 Git 历史）
```

#### 1.3 检查大文件
```bash
# 查找可能的大文件（>10MB）
find . -type f -size +10M -not -path "*/target/*" -not -path "*/node_modules/*"
```

### ✅ 2. 文档完善

- [x] README.md - 主文档
- [x] LICENSE - MIT 许可证
- [x] CONTRIBUTING.md - 贡献指南
- [ ] CHANGELOG.md - 更新日志（可选）
- [ ] CODE_OF_CONDUCT.md - 行为准则（可选）

### ✅ 3. 配置文件更新

需要更新以下文件中的占位符：

- `README.md` - 替换 `<repository-url>` 和 `your-org`
- `CONTRIBUTING.md` - 替换 GitHub 链接
- `pom.xml` - 检查 groupId 和 artifactId（可选）

---

## 🎯 发布步骤

### 步骤 1: 创建 GitHub 仓库

1. **登录 GitHub**
   - 访问 https://github.com
   - 登录您的账号

2. **创建新仓库**
   - 点击右上角 "+" → "New repository"
   - 填写仓库信息：
     - **Repository name**: `alliance-advertising-system`（或您喜欢的名字）
     - **Description**: `开箱即用的网盟广告管理系统 - Ready-to-use alliance advertising platform`
     - **Visibility**: Public（公开）
     - **不要**勾选 "Initialize this repository with a README"（我们已有 README）
     - **不要**添加 .gitignore 或 license（我们已有）

3. **记录仓库 URL**
   - 例如：`https://github.com/your-username/alliance-advertising-system.git`

### 步骤 2: 更新文档中的占位符

#### 2.1 更新 README.md

```bash
# 替换仓库 URL（假设您的 GitHub 用户名是 your-username）
sed -i '' 's|<repository-url>|https://github.com/your-username/alliance-advertising-system.git|g' README.md

# 替换组织名
sed -i '' 's|your-org|your-username|g' README.md
```

或者手动编辑 `README.md`，替换：
- `<repository-url>` → `https://github.com/your-username/alliance-advertising-system.git`
- `your-org` → `your-username`

#### 2.2 更新 CONTRIBUTING.md

同样替换 GitHub 链接中的 `your-org`。

### 步骤 3: 初始化 Git 仓库

```bash
cd /Users/jackson.zhou/work/ads

# 初始化 Git 仓库（如果还没有）
git init

# 检查当前状态
git status
```

### 步骤 4: 创建 .gitignore

确保有合适的 `.gitignore` 文件：

```bash
# 检查是否存在 .gitignore
cat .gitignore 2>/dev/null || echo "需要创建 .gitignore"
```

如果不存在，创建 `.gitignore`：

```bash
cat > .gitignore << 'EOF'
# Maven
target/
pom.xml.tag
pom.xml.releaseBackup
pom.xml.versionsBackup
pom.xml.next
release.properties
dependency-reduced-pom.xml
buildNumber.properties
.mvn/timing.properties
.mvn/wrapper/maven-wrapper.jar

# IDE
.idea/
*.iml
*.iws
*.ipr
.vscode/
.settings/
.classpath
.project
.factorypath

# Eclipse
bin/
tmp/
*.tmp
*.bak
*.swp
*~.nib
local.properties
.loadpath
.recommenders

# NetBeans
nbproject/private/
build/
nbbuild/
dist/
nbdist/
.nb-gradle/

# OS
.DS_Store
.DS_Store?
._*
.Spotlight-V100
.Trashes
ehthumbs.db
Thumbs.db

# Logs
*.log
logs/

# Node
node_modules/
npm-debug.log*
yarn-debug.log*
yarn-error.log*

# Build
*.class
*.jar
*.war
*.ear
*.zip
*.tar.gz
*.rar

# Application
application-local.yml
application-local.yaml
*.properties.local

# Database
*.db
*.sqlite

# Temporary files
*.bak
*.bak3
*.bak2
*.tmp
temp_backup/
EOF
```

### 步骤 5: 添加文件到 Git

```bash
# 添加所有文件
git add .

# 检查将要提交的文件
git status

# 如果看到不需要的文件，从暂存区移除
# git reset HEAD <file>
```

### 步骤 6: 创建初始提交

```bash
# 创建初始提交
git commit -m "feat: initial commit - 开箱即用的网盟广告管理系统

- 完整的联盟广告平台功能
- 点击追踪、转化回调、数据统计
- RTA 实时决策支持
- 管理后台和投放服务
- Java 21 + Spring Boot 3.5.0"
```

### 步骤 7: 添加远程仓库并推送

```bash
# 添加远程仓库（替换为您的实际仓库 URL）
git remote add origin https://github.com/your-username/alliance-advertising-system.git

# 验证远程仓库
git remote -v

# 推送到 GitHub（首次推送）
git branch -M main
git push -u origin main
```

如果遇到认证问题，可以使用：

```bash
# 使用 Personal Access Token（推荐）
# 1. GitHub → Settings → Developer settings → Personal access tokens → Tokens (classic)
# 2. 生成新 token，勾选 repo 权限
# 3. 使用 token 作为密码

# 或使用 SSH（如果已配置 SSH key）
git remote set-url origin git@github.com:your-username/alliance-advertising-system.git
git push -u origin main
```

### 步骤 8: 设置仓库信息

在 GitHub 网页上：

1. **添加仓库描述和标签**
   - 进入仓库 Settings → General
   - 添加 Topics: `advertising`, `alliance-advertising`, `java`, `spring-boot`, `rta`, `click-tracking`, `conversion-tracking`

2. **设置默认分支**
   - Settings → Branches
   - 确保 `main` 是默认分支

3. **启用 Issues 和 Discussions**
   - Settings → General
   - 启用 Features: Issues, Discussions

### 步骤 9: 创建第一个 Release

1. **创建标签**
   ```bash
   # 创建 v1.0.0 标签
   git tag -a v1.0.0 -m "Release v1.0.0 - 首个开源版本"
   git push origin v1.0.0
   ```

2. **在 GitHub 创建 Release**
   - 进入仓库 → Releases → "Create a new release"
   - Tag: `v1.0.0`
   - Release title: `v1.0.0 - 首个开源版本`
   - Description:
     ```markdown
     ## 🎉 首个开源版本
     
     ### ✨ 主要功能
     - ✅ 完整的网盟广告管理系统
     - ✅ 点击追踪、转化回调、曝光追踪
     - ✅ RTA 实时决策支持
     - ✅ 管理后台和投放服务
     - ✅ 数据统计和报表
     
     ### 🚀 快速开始
     查看 [README.md](README.md) 了解如何快速开始使用。
     
     ### 📚 文档
     - [README.md](README.md) - 项目说明和快速开始
     - [CONTRIBUTING.md](CONTRIBUTING.md) - 贡献指南
     ```

---

## 📢 发布后推广

### 1. 社交媒体分享

- **Twitter/X**: 
  ```
  🚀 开源了一个开箱即用的网盟广告管理系统！
  
  ✨ 功能完整：点击追踪、转化回调、数据统计
  🛠️ 技术栈：Java 21 + Spring Boot 3.5.0
  📦 开箱即用，可直接部署
  
  GitHub: https://github.com/your-username/alliance-advertising-system
  #Java #SpringBoot #OpenSource #Advertising
  ```

- **LinkedIn**: 类似内容，更专业一些

- **技术社区**:
  - V2EX
  - 掘金
  - 开源中国
  - Reddit (r/java, r/opensource)

### 2. 技术博客

写一篇博客介绍项目：
- 项目背景和解决的问题
- 核心功能演示
- 技术架构
- 使用案例

### 3. 提交到开源项目列表

- [Awesome Java](https://github.com/akullpp/awesome-java)
- [Awesome Advertising](https://github.com/topics/advertising)
- [开源中国](https://www.oschina.net/)

### 4. 参与技术会议

如果有机会，可以在技术会议上分享项目。

---

## 🔧 常见问题

### Q: 如何更新代码？

```bash
# 修改代码后
git add .
git commit -m "feat: 描述你的更改"
git push origin main
```

### Q: 如何创建新版本？

```bash
# 1. 更新版本号（如果需要）
# 2. 创建标签
git tag -a v1.1.0 -m "Release v1.1.0"
git push origin v1.1.0

# 3. 在 GitHub 创建 Release
```

### Q: 如何处理贡献者的 PR？

1. 审查代码
2. 运行测试
3. 合并 PR
4. 感谢贡献者

### Q: 如何保护敏感信息？

- 使用环境变量
- 使用配置文件模板（.example）
- 在 .gitignore 中排除敏感文件
- 定期检查代码中的敏感信息

---

## 📝 后续维护

### 定期任务

1. **响应 Issues**
   - 及时回复问题
   - 标记和分类 Issues
   - 关闭已解决的问题

2. **审查 PR**
   - 及时审查贡献者的代码
   - 提供建设性反馈
   - 合并有价值的贡献

3. **更新文档**
   - 保持 README 更新
   - 添加使用示例
   - 更新 CHANGELOG

4. **发布新版本**
   - 定期发布新版本
   - 记录更新内容
   - 感谢贡献者

---

## 🎯 成功指标

- ⭐ Stars 数量
- 🍴 Forks 数量
- 👥 Contributors 数量
- 📊 Issues 和 PR 活跃度
- 📈 下载/使用量

---

**祝您开源顺利！🎉**

如有问题，欢迎创建 Issue 讨论。

