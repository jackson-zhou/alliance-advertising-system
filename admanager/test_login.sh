#!/bin/bash

echo "=== 测试 Almonds 系统登录功能 ==="
echo

# 测试主页
echo "1. 测试主页访问..."
curl -s "http://localhost:8080/" | grep -q "立即登录"
if [ $? -eq 0 ]; then
    echo "   ✅ 主页正常显示，包含登录按钮"
else
    echo "   ❌ 主页访问失败"
fi
echo

# 测试登录页面
echo "2. 测试登录页面访问..."
curl -s "http://localhost:8080/loginController.do?normalMode" | grep -q "登录"
if [ $? -eq 0 ]; then
    echo "   ✅ 登录页面正常显示"
else
    echo "   ❌ 登录页面访问失败"
fi
echo

# 测试登录功能
echo "3. 测试登录功能..."
LOGIN_RESPONSE=$(curl -s -X POST "http://localhost:8080/loginController.do" \
    -d "username=admin&password=admin123" \
    -H "Content-Type: application/x-www-form-urlencoded")

echo "$LOGIN_RESPONSE" | grep -q '"success":true'
if [ $? -eq 0 ]; then
    echo "   ✅ 登录成功"
    echo "   响应: $LOGIN_RESPONSE"
else
    echo "   ❌ 登录失败"
    echo "   响应: $LOGIN_RESPONSE"
fi
echo

# 测试受保护的页面（需要登录）
echo "4. 测试受保护页面访问..."
echo "   尝试访问 /home 页面..."
curl -s "http://localhost:8080/home" | grep -q "redirect"
if [ $? -eq 0 ]; then
    echo "   ✅ 受保护页面正确重定向到登录页面"
else
    echo "   ❌ 受保护页面访问异常"
fi
echo

echo "=== 测试完成 ==="
