#!/bin/bash

echo "🚀 Almonds 现代化管理后台启动脚本"
echo "=================================="

# 检查应用是否正在运行
if curl -s http://localhost:8081/actuator/health > /dev/null 2>&1; then
    echo "✅ 应用正在运行在端口 8081"
else
    echo "❌ 应用未运行，正在启动..."
    echo "请运行: mvn spring-boot:run"
    echo "然后在另一个终端运行此脚本"
    exit 1
fi

echo ""
echo "📱 访问链接："
echo "=================================="
echo "🏠 现代化主页: http://localhost:8081/"
echo "🎛️  管理后台: http://localhost:8081/admin-dashboard.html"
echo "💚 系统健康检查: http://localhost:8081/actuator/health"
echo "🗄️  H2数据库控制台: http://localhost:8081/h2-console"
echo ""

# 自动打开浏览器
echo "🌐 正在打开现代化主页..."
if command -v open > /dev/null 2>&1; then
    open http://localhost:8081/
elif command -v xdg-open > /dev/null 2>&1; then
    xdg-open http://localhost:8081/
else
    echo "请手动在浏览器中打开: http://localhost:8081/"
fi

echo ""
echo "✨ 现代化管理后台特性："
echo "=================================="
echo "• 🎨 现代化UI设计，渐变色彩和圆角设计"
echo "• 📊 实时数据统计卡片"
echo "• ⏰ 实时时间显示"
echo "• 📈 数据趋势分析图表区域"
echo "• ⚡ 快速操作按钮"
echo "• 📋 最近活动时间轴"
echo "• 💻 系统状态监控"
echo "• 🎭 悬停动画效果"
echo "• 📱 响应式布局设计"
echo ""
echo "🎉 享受您的现代化管理后台体验！"
