@echo off
chcp 65001 >nul
setlocal

REM 停止 Tomcat（如以 catalina.bat run 前台运行，直接关闭那个窗口即可）
if "%CATALINA_HOME%"=="" if exist "C:\Users\Administrator\dev\apache-tomcat-9.0.89\bin\shutdown.bat" set "CATALINA_HOME=C:\Users\Administrator\dev\apache-tomcat-9.0.89"
if "%CATALINA_HOME%"=="" if exist "D:\soft\apache-tomcat-9.0.37\bin\shutdown.bat" set "CATALINA_HOME=D:\soft\apache-tomcat-9.0.37"
if "%CATALINA_HOME%"=="" if exist "D:\apache-tomcat-9.0.121\bin\shutdown.bat" set "CATALINA_HOME=D:\apache-tomcat-9.0.121"

if not exist "%CATALINA_HOME%\bin\shutdown.bat" (
    echo [错误] 未找到 Tomcat，请先设置 CATALINA_HOME 环境变量
    pause
    exit /b 1
)

echo 正在停止 Tomcat...
cd /d "%CATALINA_HOME%\bin"
call shutdown.bat
echo 已发送停止指令，可通过 http://localhost:端口 确认是否已关闭（端口见 conf\server.xml）。

endlocal
