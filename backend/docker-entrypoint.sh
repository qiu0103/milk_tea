#!/bin/sh
set -eu

UPLOAD_DIR="${MILKTEA_UPLOAD_DIR:-/data/uploads}"
SEED_DIR="/opt/milktea/seed-uploads"

mkdir -p "$UPLOAD_DIR"

# 首次启动把仓库自带的演示商品图灌入持久化卷（已有文件不覆盖）
if [ -d "$SEED_DIR" ]; then
  copied=0
  for f in "$SEED_DIR"/*; do
    [ -f "$f" ] || continue
    name=$(basename "$f")
    if [ ! -e "$UPLOAD_DIR/$name" ]; then
      cp "$f" "$UPLOAD_DIR/$name"
      copied=$((copied + 1))
    fi
  done
  if [ "$copied" -gt 0 ]; then
    echo "Seeded $copied upload file(s) into $UPLOAD_DIR"
  fi
fi

exec java ${JAVA_OPTS:--XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0} -jar /app/app.jar
