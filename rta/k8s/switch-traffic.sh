#!/bin/bash
# 蓝绿部署脚本 - 流量切换工具
# 使用方法: ./k8s/switch-traffic.sh [v1|v2] [percentage]

set -e

NAMESPACE="default"
SERVICE_NAME="ads-rta-interface"
DEPLOYMENT_V1="ads-rta"
DEPLOYMENT_V2="ads-rta-v2"
TARGET_VERSION=${1:-v1}
PERCENTAGE=${2:-100}

echo "🚀 开始流量切换..."
echo "目标版本: $TARGET_VERSION"
echo "流量比例: ${PERCENTAGE}%"

# 检查kubectl是否可用
if ! command -v kubectl &> /dev/null; then
    echo "❌ kubectl 未安装或不在PATH中"
    exit 1
fi

# 检查Service是否存在
if ! kubectl get svc $SERVICE_NAME -n $NAMESPACE &> /dev/null; then
    echo "❌ Service $SERVICE_NAME 不存在"
    exit 1
fi

# 检查Deployment是否存在
if [ "$TARGET_VERSION" = "v2" ]; then
    if ! kubectl get deployment $DEPLOYMENT_V2 -n $NAMESPACE &> /dev/null; then
        echo "❌ Deployment $DEPLOYMENT_V2 不存在"
        exit 1
    fi
else
    if ! kubectl get deployment $DEPLOYMENT_V1 -n $NAMESPACE &> /dev/null; then
        echo "❌ Deployment $DEPLOYMENT_V1 不存在"
        exit 1
    fi
fi

# 获取当前副本数
V1_REPLICAS=$(kubectl get deployment $DEPLOYMENT_V1 -n $NAMESPACE -o jsonpath='{.spec.replicas}' 2>/dev/null || echo "0")
V2_REPLICAS=$(kubectl get deployment $DEPLOYMENT_V2 -n $NAMESPACE -o jsonpath='{.spec.replicas}' 2>/dev/null || echo "0")
TOTAL_REPLICAS=$((V1_REPLICAS + V2_REPLICAS))

echo "当前状态:"
echo "  v1 副本数: $V1_REPLICAS"
echo "  v2 副本数: $V2_REPLICAS"
echo "  总副本数: $TOTAL_REPLICAS"

# 计算目标副本数
if [ "$TARGET_VERSION" = "v2" ]; then
    # 切换到v2
    TARGET_V2=$((TOTAL_REPLICAS * PERCENTAGE / 100))
    TARGET_V1=$((TOTAL_REPLICAS - TARGET_V2))
    
    echo ""
    echo "📊 切换计划:"
    echo "  v1 目标副本数: $TARGET_V1"
    echo "  v2 目标副本数: $TARGET_V2"
    
    # 先扩展v2
    if [ $TARGET_V2 -gt 0 ]; then
        echo ""
        echo "1️⃣ 扩展 v2 到 $TARGET_V2 个副本..."
        kubectl scale deployment $DEPLOYMENT_V2 -n $NAMESPACE --replicas=$TARGET_V2
        
        echo "   等待Pod就绪..."
        kubectl wait --for=condition=ready pod -l app=ads-rta-v2 -n $NAMESPACE --timeout=300s || true
    fi
    
    # 然后切换Service
    if [ $PERCENTAGE -eq 100 ]; then
        echo ""
        echo "2️⃣ 切换Service到v2..."
        kubectl patch svc $SERVICE_NAME -n $NAMESPACE -p "{\"spec\":{\"selector\":{\"app\":\"ads-rta-v2\"}}}"
    else
        echo ""
        echo "⚠️  部分流量切换需要手动操作Service selector"
        echo "   当前v1和v2副本数比例: $TARGET_V1:$TARGET_V2"
        echo "   流量会按Pod数量自动分配"
    fi
    
    # 最后缩减v1
    if [ $TARGET_V1 -lt $V1_REPLICAS ]; then
        echo ""
        echo "3️⃣ 缩减 v1 到 $TARGET_V1 个副本..."
        kubectl scale deployment $DEPLOYMENT_V1 -n $NAMESPACE --replicas=$TARGET_V1
    fi
    
else
    # 切换回v1
    echo ""
    echo "🔄 切换回 v1..."
    
    # 切换Service
    kubectl patch svc $SERVICE_NAME -n $NAMESPACE -p "{\"spec\":{\"selector\":{\"app\":\"ads-rta\"}}}"
    
    # 扩展v1
    TARGET_V1=$((TOTAL_REPLICAS * PERCENTAGE / 100))
    TARGET_V2=$((TOTAL_REPLICAS - TARGET_V1))
    
    echo ""
    echo "📊 切换计划:"
    echo "  v1 目标副本数: $TARGET_V1"
    echo "  v2 目标副本数: $TARGET_V2"
    
    if [ $TARGET_V1 -gt 0 ]; then
        echo ""
        echo "1️⃣ 扩展 v1 到 $TARGET_V1 个副本..."
        kubectl scale deployment $DEPLOYMENT_V1 -n $NAMESPACE --replicas=$TARGET_V1
        
        echo "   等待Pod就绪..."
        kubectl wait --for=condition=ready pod -l app=ads-rta -n $NAMESPACE --timeout=300s || true
    fi
    
    # 缩减v2
    if [ $TARGET_V2 -lt $V2_REPLICAS ]; then
        echo ""
        echo "2️⃣ 缩减 v2 到 $TARGET_V2 个副本..."
        kubectl scale deployment $DEPLOYMENT_V2 -n $NAMESPACE --replicas=$TARGET_V2
    fi
fi

echo ""
echo "✅ 流量切换完成！"
echo ""
echo "📊 当前状态:"
kubectl get deployment -n $NAMESPACE -l 'app in (ads-rta,ads-rta-v2)' -o wide
echo ""
kubectl get svc $SERVICE_NAME -n $NAMESPACE -o yaml | grep -A 2 selector


