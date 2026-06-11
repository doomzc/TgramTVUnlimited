#!/bin/bash
# 自动编译脚本
# 此脚本用于本地或 CI/CD 环境中编译 APK

set -e

echo "================================"
echo "TgramTVUnlimited APK 编译脚本"
echo "================================"

# 检查 gradlew 存在
if [ ! -f "gradlew" ]; then
    echo "❌ 错误: 找不到 gradlew"
    exit 1
fi

# 赋予执行权限
chmod +x gradlew

echo "📦 清理旧构建..."
./gradlew clean

echo "🔨 开始编译..."
./gradlew assembleDebug

if [ -f "app/build/outputs/apk/debug/app-debug.apk" ]; then
    echo "✅ APK 编译成功！"
    echo "📍 文件位置: app/build/outputs/apk/debug/app-debug.apk"
    ls -lh app/build/outputs/apk/debug/app-debug.apk
else
    echo "❌ 编译失败: 找不到 APK 文件"
    exit 1
fi
