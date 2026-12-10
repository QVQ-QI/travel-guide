@echo off
chcp 936 >nul
setlocal enabledelayedexpansion
title 旅游攻略平台 · 开发环境（免管理员）
cd /d "%~dp0"

rem ============================================================
rem  旅游攻略分享平台 · 开发环境启动
rem  MySQL 已在运行即可使用本脚本，无需管理员权限（不弹 UAC）
rem  幂等：已在运行的服务自动跳过，可反复双击
rem ============================================================

set "JAVA_HOME=D:\devtools\jdk-17.0.21+9"
set "NODE_DIR=D:\devtools\node-v20.19.0-win-x64"
set "BACKEND=%~dp0backend"
set "FRONTEND=%~dp0frontend"
set "JAR=%BACKEND%\target\travel-guide-0.0.1-SNAPSHOT.jar"
set "PATH=%JAVA_HOME%\bin;%NODE_DIR%;%PATH%"

cls
echo.
echo  ============================================================
echo    旅游攻略分享平台  ·  开发环境
echo  ============================================================
echo    数据库 3306      后端 8080      前端 5173
echo  ============================================================
echo.

rem ---------- 1. MySQL ----------
netstat -ano | findstr /C:":3306 " | findstr /C:"LISTENING" >nul 2>&1
if errorlevel 1 (
    echo   [1/3] MySQL 未运行，尝试启动服务...
    net start MySQL2610 >nul 2>&1
    netstat -ano | findstr /C:":3306 " | findstr /C:"LISTENING" >nul 2>&1
    if errorlevel 1 (
        echo         启动失败，请右键「以管理员身份运行」本脚本。
        goto :fail
    )
    echo         已启动。
) else (
    echo   [1/3] MySQL 已在运行。
)

rem ---------- 2. 后端 ----------
if not exist "%JAR%" (
    echo   [错误] 找不到后端 jar：%JAR%
    echo          请先执行 mvn clean package，或双击「一键启动.bat」。
    goto :fail
)
netstat -ano | findstr /C:":8080 " | findstr /C:"LISTENING" >nul 2>&1
if errorlevel 1 (
    echo   [2/3] 启动后端 8080 ...
    start "旅游攻略-后端(8080)" /D "%BACKEND%" cmd /k "%JAVA_HOME%\bin\java.exe -Dfile.encoding=UTF-8 -jar %JAR%"
) else (
    echo   [2/3] 后端已在运行。
)

rem ---------- 3. 前端 ----------
netstat -ano | findstr /C:":5173 " | findstr /C:"LISTENING" >nul 2>&1
if errorlevel 1 (
    echo   [3/3] 启动前端 5173 ...
    start "旅游攻略-前端(5173)" /D "%FRONTEND%" cmd /k "%NODE_DIR%\npm.cmd run dev"
) else (
    echo   [3/3] 前端已在运行。
)

rem ---------- 等待就绪 ----------
echo.
echo   等待服务就绪...
set /a WAIT=0
:wait
netstat -ano | findstr /C:":8080 " | findstr /C:"LISTENING" >nul 2>&1
if errorlevel 1 goto :waitmore
netstat -ano | findstr /C:":5173 " | findstr /C:"LISTENING" >nul 2>&1
if errorlevel 1 goto :waitmore
goto :ready
:waitmore
set /a WAIT+=2
if !WAIT! GEQ 120 (
    echo   等待超时，请查看弹出的后端 / 前端窗口报错信息。
    goto :fail
)
%SystemRoot%\System32\ping.exe -n 3 127.0.0.1 >nul
goto :wait

:ready
echo.
echo  ============================================================
echo    启动完成！
echo    前台地址：http://localhost:5173
echo    后台地址：http://localhost:5173/admin
echo    管理员：admin / 123456
echo    普通用户：demo / 123456
echo  ============================================================
echo.
start "" explorer.exe "http://localhost:5173"
%SystemRoot%\System32\ping.exe -n 3 127.0.0.1 >nul
echo.
echo   服务已在运行，浏览器已打开。
echo   本窗口可以最小化，关闭它不影响后端与前端；
echo   关闭「后端(8080)」「前端(5173)」两个窗口即停止对应服务。
echo.
echo   按任意键关闭本窗口...
pause >nul
exit /b 0

:fail
echo.
echo   按任意键关闭窗口...
pause >nul
exit /b 1
