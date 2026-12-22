@echo off
chcp 65001 >nul
setlocal

REM =====================================================================
REM  数据库一键初始化：删除并重建 hospital_db，导入建表语句与演示数据
REM  默认连接 root/123456，可在运行时传入自定义用户名密码：
REM      init-db.bat root 你的密码
REM =====================================================================

set DB_USER=%1
set DB_PASS=%2
if "%DB_USER%"=="" set DB_USER=root
if "%DB_PASS%"=="" set DB_PASS=123456

set MYSQL_BIN=mysql
where mysql >nul 2>nul
if errorlevel 1 set "MYSQL_BIN=C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe"

echo 正在导入 %~dp0..\sql\hospital_db.sql ...
"%MYSQL_BIN%" -u%DB_USER% -p%DB_PASS% --default-character-set=utf8mb4 < "%~dp0..\sql\hospital_db.sql"
if errorlevel 1 (
    echo [错误] 导入失败，请检查 MySQL 是否启动、账号密码是否正确
    pause
    exit /b 1
)
echo.
echo 导入完成。演示账号密码均为 123456：
echo   admin（管理员） zhangwei、lina（医生） wangfang（护士） patient01（患者）

endlocal
