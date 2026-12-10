@echo off
chcp 936 >nul
setlocal enabledelayedexpansion
title 旅游攻略平台 · 一键启动
cd /d "%~dp0"

rem ============================================================
rem  旅游攻略分享平台 · 一键启动
rem  启动顺序：MySQL 服务 -> Spring Boot 后端 -> Vue 前端
rem  幂等设计：已在运行的服务自动跳过，可反复双击运行
rem  可选参数：--rebuild  强制重新打包后端（默认只在 jar 缺失时打包）
rem            --no-browser  不自动打开浏览器
rem ============================================================

rem ---------- 0. 管理员权限（net start 需要） ----------
net session >nul 2>&1
if not "%errorLevel%"=="0" (
    echo.
    echo   启动 MySQL 服务需要管理员权限，正在申请...
    echo   请在系统弹窗中点击「是」。
    echo.
    if "%~1"=="" (
        powershell -NoProfile -Command "Start-Process -FilePath '%~f0' -Verb RunAs"
    ) else (
        powershell -NoProfile -Command "Start-Process -FilePath '%~f0' -ArgumentList '%~1' -Verb RunAs"
    )
    exit /b
)

rem ---------- 1. 环境路径 ----------
set "JAVA_HOME=D:\devtools\jdk-17.0.21+9"
set "NODE_DIR=D:\devtools\node-v20.19.0-win-x64"
set "MVN=D:\devtools\apache-maven-3.9.16\bin\mvn.cmd"
set "BACKEND=%~dp0backend"
set "FRONTEND=%~dp0frontend"
set "JAR=%~dp0backend\target\travel-guide-0.0.1-SNAPSHOT.jar"

if not exist "%MVN%" set "MVN=D:\devtools\idea\plugins\maven\lib\maven3\bin\mvn.cmd"

cls
echo.
echo  ============================================================
echo    旅游攻略分享平台  ·  一键启动
echo  ============================================================
echo    数据库 3306      后端 8080      前端 5173
echo  ============================================================
echo.

if not exist "%JAVA_HOME%\bin\java.exe" (
    echo   [错误] 找不到 JDK：%JAVA_HOME%
    echo          请确认安装路径，或修改本脚本「环境路径」一节。
    goto :fail
)
set "PATH=%JAVA_HOME%\bin;%PATH%"

if exist "%NODE_DIR%\npm.cmd" (
    set "PATH=%NODE_DIR%;%PATH%"
) else (
    set "NODE_DIR="
)

rem ---------- 2. MySQL ----------
echo   [1/3] MySQL 服务（MySQL2610）
call :port_up 3306
if not errorlevel 1 (
    echo         已在运行，跳过
) else (
    echo         未运行，正在启动...
    net start MySQL2610 >nul 2>&1
    if errorlevel 1 (
        echo         [失败] 无法启动服务 MySQL2610
        echo                排查：Win+R 输入 services.msc，确认服务存在且未被禁用；
        echo                      数据目录 D:\mysql 若损坏需查看其中的 .err 日志。
        goto :fail
    )
    call :wait_port 3306 40
    if errorlevel 1 (
        echo         [失败] 服务已启动，但 40 秒内 3306 未监听
        goto :fail
    )
    echo         已启动
)
echo.

rem ---------- 3. 后端 ----------
echo   [2/3] Spring Boot 后端（8080）
call :port_up 8080
if not errorlevel 1 (
    echo         已在运行，跳过
    goto :frontend_step
)

set "NEED_BUILD=0"
if not exist "%JAR%" set "NEED_BUILD=1"
if /i "%~1"=="--rebuild" set "NEED_BUILD=1"

if "%NEED_BUILD%"=="1" (
    if not exist "%MVN%" (
        echo         [错误] 找不到 jar，也找不到 Maven：%MVN%
        goto :fail
    )
    echo         正在编译打包，约需 40 秒（日志 backend\build.log）...
    call :build
    if errorlevel 1 (
        echo         [失败] 打包未通过，请查看 backend\build.log 的报错
        echo                若提示 Unable to rename，说明仍有 java 进程占用 jar，
        echo                请先运行「一键停止.bat」再试。
        goto :fail
    )
    echo         打包完成
)

echo         正在启动...
start "后端 Spring Boot :8080" cmd /k ""%JAVA_HOME%\bin\java.exe" -jar "%JAR%""
call :wait_port 8080 120
if errorlevel 1 (
    echo         [失败] 120 秒内 8080 未就绪
    echo                请查看「后端 Spring Boot :8080」窗口中的报错信息
    goto :fail
)
echo         已启动
echo.

:frontend_step
rem ---------- 4. 前端 ----------
echo   [3/3] Vue 前端（5173）
call :port_up 5173
if not errorlevel 1 (
    echo         已在运行，跳过
    goto :done
)

if not exist "%FRONTEND%\node_modules" (
    echo         首次运行，正在安装依赖，约需 1 分钟...
    pushd "%FRONTEND%"
    call npm install --no-audit --no-fund > "%~dp0frontend\install.log" 2>&1
    set "RC=!errorLevel!"
    popd
    if not "!RC!"=="0" (
        echo         [失败] 依赖安装失败，详见 frontend\install.log
        goto :fail
    )
    echo         依赖安装完成
)

echo         正在启动...
start "前端 Vite :5173" cmd /k "cd /d "%~dp0frontend" && npm run dev"
call :wait_port 5173 60
if errorlevel 1 (
    echo         [失败] 60 秒内 5173 未就绪，请查看「前端 Vite :5173」窗口
    goto :fail
)
echo         已启动
echo.

:done
echo  ============================================================
echo    全部就绪
echo  ============================================================
echo    网站首页    http://localhost:5173
echo    后台管理    http://localhost:5173/admin
echo    后端探活    http://localhost:8080/api/ping
echo  ------------------------------------------------------------
echo    演示账号    admin / 123456    管理员
echo                demo  / 123456    普通用户
echo  ------------------------------------------------------------
echo    停止服务    运行「一键停止.bat」
echo    改了后端代码 运行「重启后端.bat」重新打包
echo  ============================================================
echo.

if /i not "%~1"=="--no-browser" start "" explorer.exe "http://localhost:5173"

echo    本窗口 8 秒后自动关闭。
%SystemRoot%\System32\ping.exe -n 9 127.0.0.1 >nul
exit /b 0

rem ============================================================
rem  子过程
rem ============================================================

:build
rem 编译打包后端，返回 0 成功 / 1 失败
pushd "%BACKEND%"
call "%MVN%" -B clean package -DskipTests > "%BACKEND%\build.log" 2>&1
set "RC=!errorLevel!"
popd
exit /b %RC%

:port_up
rem 判断端口是否 LISTENING：%1=端口，返回 0 在监听 / 1 未监听
netstat -ano | findstr /C:":%1 " | findstr /C:"LISTENING" >nul 2>&1
exit /b %errorLevel%

:wait_port
rem 轮询等待端口就绪：%1=端口 %2=超时秒数，返回 0 就绪 / 1 超时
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
echo    启动中断，请按上面的提示排查后重新运行本脚本
echo  ============================================================
echo.
pause
exit /b 1
