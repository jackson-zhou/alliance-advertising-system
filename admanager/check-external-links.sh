#!/bin/bash

# 检查项目中是否存在外链
# 使用方式: ./check-external-links.sh

echo "🔍 检查项目中的外链..."
echo ""

# 要检查的CDN域名
CDN_DOMAINS=(
    "cdn.jsdelivr.net"
    "cdnjs.cloudflare.com"
    "code.jquery.com"
    "cdnjs.com"
    "unpkg.com"
    "jsdelivr.com"
)

FOUND_EXTERNAL=false

# 检查每个CDN域名
for domain in "${CDN_DOMAINS[@]}"; do
    echo "📋 检查 $domain ..."
    
    matches=$(grep -r "$domain" src/main/resources/templates/ src/main/resources/static/ 2>/dev/null || true)
    
    if [ -n "$matches" ]; then
        echo "❌ 发现外链: $domain"
        echo "$matches" | while read -r line; do
            if [ -n "$line" ]; then
                echo "   $line"
            fi
        done
        FOUND_EXTERNAL=true
        echo ""
    else
        echo "✅ 未发现 $domain 的外链"
        echo ""
    fi
done

# 总结
echo "=========================================="
if [ "$FOUND_EXTERNAL" = true ]; then
    echo "⚠️  发现外链！请参考 PROJECT_RULES.md 中的指导进行修复。"
    exit 1
else
    echo "✅ 未发现外链。项目符合规范！"
    exit 0
fi

