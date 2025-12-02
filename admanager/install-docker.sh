#!/bin/bash
# Docker 安装脚本 - TencentOS Server 3.1 (CentOS 8 based)

set -e

echo "=================================="
echo "开始安装 Docker..."
echo "=================================="

# 卸载旧版本（如果存在）
echo "1. 卸载旧版本Docker（如果存在）..."
yum remove -y docker \
    docker-client \
    docker-client-latest \
    docker-common \
    docker-latest \
    docker-latest-logrotate \
    docker-logrotate \
    docker-engine \
    podman \
    runc 2>/dev/null || true

# 安装必要的依赖
echo "2. 安装依赖包..."
yum install -y yum-utils device-mapper-persistent-data lvm2

# 添加Docker仓库
echo "3. 添加Docker官方仓库..."
yum-config-manager --add-repo https://download.docker.com/linux/centos/docker-ce.repo || \
yum-config-manager --add-repo http://mirrors.aliyun.com/docker-ce/linux/centos/docker-ce.repo

# 安装Docker
echo "4. 安装Docker CE..."
yum install -y docker-ce docker-ce-cli containerd.io docker-compose-plugin

# 启动Docker服务
echo "5. 启动Docker服务..."
systemctl start docker
systemctl enable docker

# 验证安装
echo "6. 验证Docker安装..."
docker --version
docker info

echo ""
echo "=================================="
echo "Docker 安装完成！"
echo "=================================="
echo ""
echo "Docker版本信息："
docker --version
echo ""
echo "Docker服务状态："
systemctl status docker --no-pager | head -10

echo ""
echo "测试Docker..."
docker run --rm hello-world

echo ""
echo "✅ Docker安装并配置成功！"

