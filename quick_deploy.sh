#!/bin/bash
# 快速部署脚本

set -e

echo "===== 开始部署 ====="

# 打包前端项目
echo "打包前端..."
cd front
pnpm i
pnpm run build:prod

# 复制前端静态文件到后端
echo "复制前端静态文件..."
mkdir -p ../src/main/resources/static && \
find ../src/main/resources/static -mindepth 1 -delete && \
cp -r dist/. ../src/main/resources/static/

# 打包后端项目
echo "打包后端..."
cd ..
mvn clean package -DskipTests

echo "===== 部署完成 ====="
echo "运行命令: java -jar target/poker-1.0.0.jar"