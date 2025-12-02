# Docker 部署说明

## 概述

本项目已改为使用 Docker 容器部署，具有以下优势：
- ✅ **自动重启**：机器重启后容器自动启动（使用 `--restart unless-stopped` 策略）
- ✅ **环境隔离**：应用运行在独立容器中，避免环境冲突
- ✅ **一致性**：开发、测试、生产环境完全一致
- ✅ **易于管理**：使用 Docker 命令统一管理

## 文件说明

### 1. Dockerfile
多阶段构建的 Docker 镜像定义：
- **构建阶段**：使用 Maven 构建 JAR 包
- **运行阶段**：使用精简的 JRE 镜像运行应用
- 内置健康检查
- 优化的 JVM 参数

### 2. docker-compose.yml
本地开发和简单部署使用：
```bash
# 启动服务
docker-compose up -d

# 查看日志
docker-compose logs -f

# 停止服务
docker-compose down
```

### 3. .dockerignore
排除不必要的文件，加速镜像构建

## CI/CD 自动部署

CI/CD 配置文件已移除，可根据实际需求配置 GitHub Actions 或其他 CI/CD 工具：

1. **构建镜像**：在 CI 环境中构建 Docker 镜像
2. **保存镜像**：将镜像保存为 tar 文件
3. **上传到服务器**：通过 SSH 上传镜像
4. **部署容器**：
   - 加载镜像
   - 停止旧容器
   - 启动新容器（带自动重启策略）
   - 清理旧镜像
5. **健康检查**：验证应用是否正常运行

## 手动部署到服务器

### 方式一：使用构建好的镜像

```bash
# 1. 构建镜像
docker build -t admanager:latest .

# 2. 保存镜像
docker save admanager:latest -o admanager-image.tar

# 3. 上传到服务器
scp admanager-image.tar root@YOUR_SERVER_IP:/opt/admanager/

# 4. 在服务器上加载并运行
ssh root@YOUR_SERVER_IP
cd /opt/admanager
docker load -i admanager-image.tar
docker stop admanager 2>/dev/null || true
docker rm admanager 2>/dev/null || true
docker run -d \
  --name admanager \
  --restart unless-stopped \
  -p 8080:8080 \
  -e SPRING_PROFILE=prod \
  -e JAVA_OPTS="-Xms512m -Xmx1024m" \
  -v /opt/admanager/logs:/app/logs \
  -v /etc/localtime:/etc/localtime:ro \
  admanager:latest
```

### 方式二：使用 docker-compose（推荐）

```bash
# 1. 上传文件到服务器
scp docker-compose.yml Dockerfile root@YOUR_SERVER_IP:/opt/admanager/
scp -r src root@YOUR_SERVER_IP:/opt/admanager/
scp pom.xml root@YOUR_SERVER_IP:/opt/admanager/

# 2. 在服务器上部署
ssh root@101.42.30.51
cd /opt/admanager
docker-compose up -d --build
```

## Docker 常用命令

### 容器管理
```bash
# 查看运行中的容器
docker ps

# 查看所有容器（包括停止的）
docker ps -a

# 停止容器
docker stop admanager

# 启动容器
docker start admanager

# 重启容器
docker restart admanager

# 删除容器
docker rm admanager
```

### 日志查看
```bash
# 查看实时日志
docker logs -f admanager

# 查看最近100行日志
docker logs --tail 100 admanager

# 查看带时间戳的日志
docker logs -t admanager
```

### 进入容器
```bash
# 进入容器 Shell
docker exec -it admanager sh

# 在容器中执行命令
docker exec admanager wget -O- http://localhost:8080/actuator/health
```

### 镜像管理
```bash
# 查看镜像
docker images

# 删除镜像
docker rmi admanager:latest

# 清理未使用的镜像
docker image prune -f

# 清理所有未使用的资源
docker system prune -a
```

## 重启策略说明

容器使用 `--restart unless-stopped` 策略：
- ✅ Docker 服务重启时，容器自动启动
- ✅ 机器重启时，容器自动启动
- ✅ 容器异常退出时，自动重启
- ❌ 手动停止的容器不会自动启动

其他重启策略：
- `no`：不自动重启（默认）
- `always`：总是重启
- `on-failure`：仅在失败时重启
- `unless-stopped`：除非手动停止，否则总是重启（推荐）

## 验证自动重启

```bash
# 1. 启动容器
docker start admanager

# 2. 重启 Docker 服务
systemctl restart docker

# 3. 检查容器是否自动启动
docker ps | grep admanager

# 4. 模拟机器重启
reboot

# 5. 机器启动后检查
docker ps | grep admanager
```

## 监控和维护

### 健康检查
```bash
# 查看容器健康状态
docker inspect --format='{{.State.Health.Status}}' admanager

# 查看健康检查日志
docker inspect --format='{{json .State.Health}}' admanager | jq
```

### 资源使用
```bash
# 查看容器资源使用情况
docker stats admanager

# 一次性查看
docker stats --no-stream admanager
```

### 日志管理
容器日志配置了轮转：
- 单个日志文件最大 100MB
- 保留最近 10 个日志文件
- 自动清理旧日志

## 故障排查

### 容器无法启动
```bash
# 查看容器状态
docker ps -a | grep admanager

# 查看启动失败原因
docker logs admanager

# 查看详细信息
docker inspect admanager
```

### 端口冲突
```bash
# 查看端口占用
netstat -tlnp | grep 8080
lsof -i :8080

# 停止占用端口的进程或更改容器端口映射
docker run -d --name admanager -p 8088:8080 ...
```

### 应用无响应
```bash
# 检查健康状态
docker exec admanager wget -O- http://localhost:8080/actuator/health

# 查看 JVM 进程
docker exec admanager ps aux | grep java

# 重启容器
docker restart admanager
```

## 从旧部署迁移

如果之前使用 nohup 方式部署，需要先停止旧进程：

```bash
# 1. 停止旧的 Java 进程
pkill -f admanager.jar
# 或
kill $(cat /opt/admanager/admanager.pid)

# 2. 确认端口已释放
lsof -i :8080

# 3. 启动 Docker 容器
docker-compose up -d
```

## 环境变量配置

可以通过环境变量自定义配置：

```bash
docker run -d \
  --name admanager \
  --restart unless-stopped \
  -p 8080:8080 \
  -e SPRING_PROFILE=prod \
  -e JAVA_OPTS="-Xms512m -Xmx1024m" \
  -e SERVER_PORT=8080 \
  admanager:latest
```

## 性能优化建议

1. **JVM 参数调整**：根据服务器内存调整 `-Xms` 和 `-Xmx`
2. **容器资源限制**：使用 `--memory` 和 `--cpus` 限制资源
3. **日志卷挂载**：持久化日志到宿主机
4. **时区同步**：挂载 `/etc/localtime`

## 安全建议

1. ✅ 使用非 root 用户运行应用（Dockerfile 已配置）
2. ✅ 定期更新基础镜像
3. ✅ 使用最小化的 JRE 镜像
4. ✅ 不在镜像中包含敏感信息
5. ✅ 限制容器资源使用

## 总结

使用 Docker 部署后的优势：
- **自动重启**：无需担心机器重启后服务不可用
- **统一管理**：使用标准的 Docker 命令
- **易于回滚**：保留旧镜像，随时回滚
- **资源隔离**：每个应用独立运行
- **便于扩展**：未来可轻松迁移到容器编排平台（K8s）

