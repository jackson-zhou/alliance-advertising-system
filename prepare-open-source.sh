#!/bin/bash

# 开源发布准备脚本
# 用于检查和准备项目以进行开源发布

set -e

GREEN='\033[0;32m'
YELLOW='\033[1;33m'
RED='\033[0;31m'
NC='\033[0m' # No Color

echo -e "${GREEN}========================================${NC}"
echo -e "${GREEN}  开源发布准备检查${NC}"
echo -e "${GREEN}========================================${NC}"
echo ""

# 1. 检查敏感信息
echo -e "${YELLOW}[1/6] 检查敏感信息...${NC}"
SENSITIVE_PATTERNS=("password" "secret" "ycfog.com" "internal" "192.168" "10.0" "172.16")
FOUND_SENSITIVE=false

for pattern in "${SENSITIVE_PATTERNS[@]}"; do
    if grep -r -i "$pattern" --include="*.java" --include="*.yaml" --include="*.yml" --include="*.properties" src/ 2>/dev/null | grep -v "application-prod" | grep -v "test" | head -5; then
        echo -e "${RED}⚠️  发现可能的敏感信息: $pattern${NC}"
        FOUND_SENSITIVE=true
    fi
done

if [ "$FOUND_SENSITIVE" = false ]; then
    echo -e "${GREEN}✓ 未发现明显的敏感信息${NC}"
fi
echo ""

# 2. 检查 Git 历史残留
echo -e "${YELLOW}[2/6] 检查 Git 历史残留...${NC}"
GIT_DIRS=$(find . -name ".git" -type d 2>/dev/null | grep -v ".git/")
if [ -z "$GIT_DIRS" ]; then
    echo -e "${GREEN}✓ 未发现 Git 历史残留${NC}"
else
    echo -e "${YELLOW}⚠️  发现 Git 目录:${NC}"
    echo "$GIT_DIRS"
fi
echo ""

# 3. 检查大文件
echo -e "${YELLOW}[3/6] 检查大文件 (>10MB)...${NC}"
LARGE_FILES=$(find . -type f -size +10M -not -path "*/target/*" -not -path "*/node_modules/*" -not -path "*/.git/*" 2>/dev/null)
if [ -z "$LARGE_FILES" ]; then
    echo -e "${GREEN}✓ 未发现大文件${NC}"
else
    echo -e "${YELLOW}⚠️  发现大文件:${NC}"
    echo "$LARGE_FILES"
fi
echo ""

# 4. 检查必要文件
echo -e "${YELLOW}[4/6] 检查必要文件...${NC}"
REQUIRED_FILES=("README.md" "LICENSE" "CONTRIBUTING.md" ".gitignore")
for file in "${REQUIRED_FILES[@]}"; do
    if [ -f "$file" ]; then
        echo -e "${GREEN}✓ $file${NC}"
    else
        echo -e "${RED}✗ 缺少 $file${NC}"
    fi
done
echo ""

# 5. 检查占位符
echo -e "${YELLOW}[5/6] 检查文档占位符...${NC}"
PLACEHOLDERS=("your-org" "repository-url" "your-username")
FOUND_PLACEHOLDER=false
for placeholder in "${PLACEHOLDERS[@]}"; do
    if grep -r "$placeholder" README.md CONTRIBUTING.md 2>/dev/null | head -3; then
        echo -e "${YELLOW}⚠️  发现占位符: $placeholder${NC}"
        FOUND_PLACEHOLDER=true
    fi
done
if [ "$FOUND_PLACEHOLDER" = false ]; then
    echo -e "${GREEN}✓ 未发现占位符（或已全部替换）${NC}"
fi
echo ""

# 6. 检查编译状态
echo -e "${YELLOW}[6/6] 检查项目编译状态...${NC}"
if command -v mvn &> /dev/null; then
    echo "检查 Maven 项目..."
    for dir in admanager rta ad-delivery; do
        if [ -d "$dir" ] && [ -f "$dir/pom.xml" ]; then
            echo -e "${GREEN}✓ $dir/pom.xml 存在${NC}"
        fi
    done
else
    echo -e "${YELLOW}⚠️  Maven 未安装，跳过编译检查${NC}"
fi
echo ""

# 总结
echo -e "${GREEN}========================================${NC}"
echo -e "${GREEN}  检查完成！${NC}"
echo -e "${GREEN}========================================${NC}"
echo ""
echo "下一步："
echo "1. 如果发现敏感信息，请先清理"
echo "2. 替换文档中的占位符（your-org, repository-url）"
echo "3. 查看 OPEN_SOURCE_GUIDE.md 了解详细发布步骤"
echo "4. 创建 GitHub 仓库并推送代码"
echo ""

