#!/bin/bash

# MVP 快速测试脚本
# 用于验证联盟广告系统 MVP 的核心功能

set -e

# 颜色定义
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
RED='\033[0;31m'
NC='\033[0m' # No Color

# 服务地址配置
AD_DELIVERY_URL="${AD_DELIVERY_URL:-http://localhost:9999}"
ADMANAGER_URL="${ADMANAGER_URL:-http://localhost:8080}"

echo -e "${GREEN}========================================${NC}"
echo -e "${GREEN}  联盟广告系统 MVP 测试脚本${NC}"
echo -e "${GREEN}========================================${NC}"
echo ""

# 检查服务是否运行
check_service() {
    local url=$1
    local name=$2
    
    echo -e "${YELLOW}检查 $name 服务...${NC}"
    if curl -s -f "$url/actuator/health" > /dev/null 2>&1; then
        echo -e "${GREEN}✓ $name 服务运行正常${NC}"
        return 0
    else
        echo -e "${RED}✗ $name 服务未运行或无法访问${NC}"
        echo "  请确保服务已启动: $url"
        return 1
    fi
}

# 测试点击追踪
test_click_tracking() {
    echo ""
    echo -e "${YELLOW}测试 1: 广告点击追踪${NC}"
    echo "----------------------------------------"
    
    local response=$(curl -s -w "\n%{http_code}" "$AD_DELIVERY_URL/click?adId=1&channelId=1&ip=192.168.1.100&mac=test123&ua=Mozilla/5.0")
    local body=$(echo "$response" | head -n -1)
    local status=$(echo "$response" | tail -n 1)
    
    if [ "$status" = "200" ] || [ "$status" = "302" ]; then
        echo -e "${GREEN}✓ 点击追踪测试成功 (HTTP $status)${NC}"
        echo "响应: $body" | head -c 200
        echo ""
    else
        echo -e "${RED}✗ 点击追踪测试失败 (HTTP $status)${NC}"
        echo "响应: $body"
    fi
}

# 测试转化回调
test_convert_callback() {
    echo ""
    echo -e "${YELLOW}测试 2: 转化回调${NC}"
    echo "----------------------------------------"
    
    local clickId="test-click-$(date +%s)"
    local response=$(curl -s -w "\n%{http_code}" "$AD_DELIVERY_URL/convert?clickId=$clickId&convertType=1")
    local body=$(echo "$response" | head -n -1)
    local status=$(echo "$response" | tail -n 1)
    
    if [ "$status" = "200" ]; then
        echo -e "${GREEN}✓ 转化回调测试成功 (HTTP $status)${NC}"
        echo "响应: $body"
    else
        echo -e "${YELLOW}⚠ 转化回调测试 (HTTP $status) - 可能需要有效的 clickId${NC}"
        echo "响应: $body"
    fi
}

# 测试曝光追踪
test_expose_tracking() {
    echo ""
    echo -e "${YELLOW}测试 3: 广告曝光追踪${NC}"
    echo "----------------------------------------"
    
    local response=$(curl -s -w "\n%{http_code}" "$AD_DELIVERY_URL/expose?adId=1&channelId=1&ip=192.168.1.100")
    local body=$(echo "$response" | head -n -1)
    local status=$(echo "$response" | tail -n 1)
    
    if [ "$status" = "200" ]; then
        echo -e "${GREEN}✓ 曝光追踪测试成功 (HTTP $status)${NC}"
        echo "响应: $body"
    else
        echo -e "${RED}✗ 曝光追踪测试失败 (HTTP $status)${NC}"
        echo "响应: $body"
    fi
}

# 测试健康检查
test_health_check() {
    echo ""
    echo -e "${YELLOW}测试 4: 健康检查${NC}"
    echo "----------------------------------------"
    
    local response=$(curl -s "$AD_DELIVERY_URL/actuator/health")
    echo "健康状态: $response"
    
    if echo "$response" | grep -q "UP"; then
        echo -e "${GREEN}✓ 服务健康${NC}"
    else
        echo -e "${YELLOW}⚠ 服务状态未知${NC}"
    fi
}

# 测试管理 API
test_admin_api() {
    echo ""
    echo -e "${YELLOW}测试 5: 管理 API${NC}"
    echo "----------------------------------------"
    
    # 测试广告主列表
    local response=$(curl -s -w "\n%{http_code}" "$ADMANAGER_URL/company/api/list?page=1&rows=10")
    local status=$(echo "$response" | tail -n 1)
    
    if [ "$status" = "200" ]; then
        echo -e "${GREEN}✓ 管理 API 可访问 (HTTP $status)${NC}"
    else
        echo -e "${YELLOW}⚠ 管理 API 测试 (HTTP $status) - 可能需要认证${NC}"
    fi
}

# 主测试流程
main() {
    # 检查服务
    check_service "$AD_DELIVERY_URL" "ad-delivery" || {
        echo ""
        echo -e "${RED}请先启动 ad-delivery 服务:${NC}"
        echo "  cd ad-delivery && mvn spring-boot:run"
        exit 1
    }
    
    # 运行测试
    test_health_check
    test_click_tracking
    test_expose_tracking
    test_convert_callback
    
    # 可选：测试管理 API
    if check_service "$ADMANAGER_URL" "admanager" 2>/dev/null; then
        test_admin_api
    else
        echo ""
        echo -e "${YELLOW}跳过管理 API 测试（服务未运行）${NC}"
    fi
    
    echo ""
    echo -e "${GREEN}========================================${NC}"
    echo -e "${GREEN}  测试完成！${NC}"
    echo -e "${GREEN}========================================${NC}"
    echo ""
    echo "更多测试示例请查看 README.md"
}

# 运行主函数
main

