@echo off
chcp 936 >nul
setlocal enabledelayedexpansion
title 旅游攻略平台 · 重启后端
cd /d "%~dp0"

rem ============================================================
rem  旅游攻略分享平台 · 重启后端
rem  适用场景：改完 Java 代码后重新编译打包并启动（前端无需重启，会自动热更新）
rem  流程：停后端 -> Maven 打包 -> 启动 jar -> 等待 8080 就绪
rem ============================================================

net session >nul 2>&1
if not "%errorLevel%"=="0" (
    echo.
    echo   启动服务需要管理员权限，正在申请...
    echo.
    powershell -NoProfile -Command "Start-Process -FilePath '%~f0' -Verb RunAs"
    exit /b
)

set "JAVA_HOME=D:\devtools\jdk-17.0.21+9"
set "MVN=D:\devtools\apache-maven-3.9.16\bin\mvn.cmd"
set "BACKEND=%~dp0backend"
set "JAR=%~dp0backend\target\travel-guide-0.0.1-SNAPSHOT.jar"

if not exist "%MVN%" set "MVN=D:\devtools\idea\plugins\maven\lib\maven3\bin\mvn.cmd"
if exist "%JAVA_HOME%\bin\java.exe" set "PATH=%JAVA_HOME%\bin;%PATH%"

cls
echo.
echo  ============================================================
echo    旅游攻略分享平台  ·  重启后端
echo  ============================================================
echo.

echo   [1/4] 停止正在运行的后端
call :kill_port 8080
%SystemRoot%\System32\ping.exe -n 3 127.0.0.1 >nul
echo.

echo   [2/4] 编译打包（日志 backend\build.log）
if not exist "%MVN%" (
    echo         [错误] 找不到 Maven：%MVN%
    goto :fail
)
pushd "%BACKEND%"
call "%MVN%" -B clean package -DskipTests > "%BACKEND%\build.log" 2>&1
set "RC=!errorLevel!"
popd
if not "%RC%"=="0" (
    echo         [失败] 打包未通过，详见 backend\build.log
    goto :fail
)
if not exist "%JAR%" (
    echo         [失败] 打包完成但未生成 jar，详见 backend\build.log
    goto :fail
)
echo         打包完成
echo.

echo   [3/4] 启动后端
start "后端 Spring Boot :8080" cmd /k ""%JAVA_HOME%\bin\java.exe" -jar "%JAR%""
echo.

echo   [4/4] 等待服务就绪
call :wait_port 8080 120
if errorlevel 1 (
    echo         [失败] 120 秒内 8080 未就绪，请查看「后端 Spring Boot :8080」窗口
    goto :fail
)
echo         已就绪
echo.

echo  ============================================================
echo    后端重启完成    http://localhost:8080/api/ping
echo  ============================================================
echo.
%SystemRoot%\System32\ping.exe -n 7 127.0.0.1 >nul
exit /b 0

:kill_port
set "HIT="
for /f "tokens=5" %%a in ('netstat -ano ^| findstr /C:":8080 " ^| findstr /C:"LISTENING"') do (
    if not "%%a"=="0" (
        taskkill /F /T /PID %%a >nul 2>&1
        set "HIT=1"
    )
)
if defined HIT (
    echo         已停止旧进程
) else (
    echo         后端未在运行
)
exit /b 0

:port_up
netstat -ano | findstr /C:":%1 " | findstr /C:"LISTENING" >nul 2>&1
exit /b %errorLevel%

:wait_port
set /a _w=0
:wait_loop
call :port_up %1
if not errorlevel 1 exit /b 0
set /a _w+=1
if !_w! geq %2 exit /b 1
%SystemRoot%\System32\ping.exe -n 2 127.0.0.1 >nul
goto :wait_loop

:fail
echo.
echo  ============================================================
echo    重启中断，请按上面的提示排查后重新运行本脚本
echo  ============================================================
echo.
pause
exit /b 1
