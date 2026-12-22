@echo off
chcp 65001 >nul
setlocal

REM =====================================================================
REM  仁和医院信息管理系统 —— 一键启动脚本（Windows）
REM  前置条件：JDK 8、MySQL 8、Tomcat 9 已安装，数据库已导入
REM  可在系统环境变量中配置 JAVA_HOME / CATALINA_HOME，否则使用下方默认值
REM =====================================================================

if "%JAVA_HOME%"=="" set "JAVA_HOME=C:\Users\Administrator\.jdks\corretto-1.8.0_504"
if "%CATALINA_HOME%"=="" if exist "C:\Users\Administrator\dev\apache-tomcat-9.0.89\bin\catalina.bat" set "CATALINA_HOME=C:\Users\Administrator\dev\apache-tomcat-9.0.89"
if "%CATALINA_HOME%"=="" if exist "D:\soft\apache-tomcat-9.0.37\bin\catalina.bat" set "CATALINA_HOME=D:\soft\apache-tomcat-9.0.37"
if "%CATALINA_HOME%"=="" if exist "D:\apache-tomcat-9.0.121\bin\catalina.bat" set "CATALINA_HOME=D:\apache-tomcat-9.0.121"

if not exist "%JAVA_HOME%\bin\java.exe" (
    echo [错误] 未找到 JDK，请先设置 JAVA_HOME 环境变量
    pause
    exit /b 1
)
if not exist "%CATALINA_HOME%\bin\catalina.bat" (
    echo [错误] 未找到 Tomcat，请先设置 CATALINA_HOME 环境变量
    pause
    exit /b 1
)

echo [1/2] 部署 war 包到 Tomcat...
if not exist "%~dp0..\target\hospital.war" (
    echo [错误] 未找到 target\hospital.war，请先执行 mvn package
    pause
    exit /b 1
)
copy /Y "%~dp0..\target\hospital.war" "%CATALINA_HOME%\webapps\hospital.war" >nul
echo       已复制到 %CATALINA_HOME%\webapps\

echo [2/2] 启动 Tomcat（关闭本窗口将停止服务）...
echo.
echo   访问地址：http://localhost:端口/hospital/login（端口以 Tomcat conf\server.xml 为准，默认 8080）
echo   管理员 admin / 123456 ，医生 zhangwei / 123456
echo.
cd /d "%CATALINA_HOME%\bin"
call catalina.bat run

endlocal
