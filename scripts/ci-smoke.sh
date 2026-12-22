#!/usr/bin/env bash
# CI 冒烟脚本：初始化 MySQL 演示库 -> 部署 war 到 Tomcat 9 -> 验证登录页与登录拦截
set -euo pipefail

TOMCAT_VERSION="${TOMCAT_VERSION:-9.0.89}"
WORK_DIR="${RUNNER_TEMP:-/tmp}"
TOMCAT_DIR="$WORK_DIR/apache-tomcat-$TOMCAT_VERSION"
PORT="${SMOKE_PORT:-8080}"
SHUTDOWN_PORT="${SMOKE_SHUTDOWN_PORT:-18005}"
ARCHIVE="$WORK_DIR/apache-tomcat-$TOMCAT_VERSION.tar.gz"
BASE_URL="http://127.0.0.1:$PORT/hospital"
SMOKE_BASE="$WORK_DIR/tomcat-smoke-base-$PORT"

if [ ! -x "$TOMCAT_DIR/bin/catalina.sh" ]; then
  echo "Downloading Apache Tomcat $TOMCAT_VERSION ..."
  curl -fsSL -o "$ARCHIVE" \
    "https://archive.apache.org/dist/tomcat/tomcat-9/v$TOMCAT_VERSION/bin/apache-tomcat-$TOMCAT_VERSION.tar.gz"
  tar -xzf "$ARCHIVE" -C "$WORK_DIR"
fi

MYSQL_HOST="${HOSPITAL_TEST_DB_HOST:-127.0.0.1}"
MYSQL_PORT="${HOSPITAL_TEST_DB_PORT:-3306}"
MYSQL_USER="${HOSPITAL_DB_USERNAME:-root}"
MYSQL_PASS="${HOSPITAL_DB_PASSWORD:-123456}"

echo "Initializing hospital_db ..."
mysql -h"$MYSQL_HOST" -P"$MYSQL_PORT" -u"$MYSQL_USER" -p"$MYSQL_PASS" \
  --default-character-set=utf8mb4 < sql/hospital_db.sql

# 使用独立的 CATALINA_BASE 和自定义端口，避免与本机已有 Tomcat 冲突
rm -rf "$SMOKE_BASE"
mkdir -p "$SMOKE_BASE/logs" "$SMOKE_BASE/temp" "$SMOKE_BASE/webapps" "$SMOKE_BASE/work"
cp -R "$TOMCAT_DIR/conf" "$SMOKE_BASE/conf"
sed -e "s/port=\"8080\"/port=\"$PORT\"/" -e "s/port=\"8005\"/port=\"$SHUTDOWN_PORT\"/" \
  "$TOMCAT_DIR/conf/server.xml" > "$SMOKE_BASE/conf/server.xml"
cp target/hospital.war "$SMOKE_BASE/webapps/hospital.war"

export CATALINA_HOME="$TOMCAT_DIR"
export CATALINA_BASE="$SMOKE_BASE"

# 通过环境变量注入数据库配置，避免 JDBC URL 里的 & 在 catalina.sh 的 eval 中被当作 shell 控制符
export HOSPITAL_DB_URL="jdbc:mysql://$MYSQL_HOST:$MYSQL_PORT/hospital_db?useUnicode=true&characterEncoding=utf8&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai"
export HOSPITAL_DB_USERNAME="$MYSQL_USER"
export HOSPITAL_DB_PASSWORD="$MYSQL_PASS"

cleanup() {
  "$CATALINA_HOME/bin/catalina.sh" stop 5 -force >/dev/null 2>&1 || true
}
trap cleanup EXIT

"$CATALINA_HOME/bin/catalina.sh" start

ok=0
for _ in $(seq 1 30); do
  code=$(curl -s -o "$WORK_DIR/login.html" -w "%{http_code}" "$BASE_URL/login" || true)
  if [ "$code" = "200" ] && grep -q "仁和医院信息管理系统" "$WORK_DIR/login.html"; then
    ok=1
    break
  fi
  sleep 2
done

if [ "$ok" != "1" ]; then
  echo "Smoke test failed: /hospital/login did not return expected page"
  tail -80 "$SMOKE_BASE/logs/catalina.out" || true
  exit 1
fi

redirect=$(curl -s -o /dev/null -w "%{http_code}" "$BASE_URL/patients")
if [ "$redirect" != "302" ]; then
  echo "Smoke test failed: /hospital/patients expected 302 but got $redirect"
  exit 1
fi

echo "Smoke test passed: $BASE_URL/login -> 200, /hospital/patients -> 302 (redirect to login)"
