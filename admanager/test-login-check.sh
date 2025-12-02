#!/bin/bash

# 测试登录检查功能
echo "测试登录检查功能..."

# 启动应用程序
echo "启动应用程序..."
cd /Users/jackson.zhou/work/admanager
mvn spring-boot:run &
APP_PID=$!

# 等待应用程序启动
echo "等待应用程序启动..."
sleep 30

# 测试API端点
echo "测试 /api/user/checkLogin API端点..."
curl -s "http://localhost:8080/api/user/checkLogin" | jq .

# 测试登录页面
echo "测试登录页面..."
curl -s "http://localhost:8080/loginController.do?normalMode" | head -20

# 停止应用程序
echo "停止应用程序..."
kill $APP_PID

echo "测试完成！"
