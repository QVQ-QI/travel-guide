@echo off
chcp 936 >nul
setlocal enabledelayedexpansion
title 旅游攻略平台 · 一键停止
cd /d "%~dp0"

rem ============================================================
rem  旅游攻略分享平台 · 一键停止
rem  按端口精确结束前端(5173)与后端(8080)，不影响其他 node/java 程序
rem  MySQL 服务默认保留，避免影响其他使用数据库的程序
rem ============================================================

net session >nul 2>&1
if not "%errorLevel%"=="0" (
    echo.
    echo   停止服务需要管理员权限，正在申请...
    echo.
    powershell -NoProfile -Command "Start-Process -FilePath '%~f0' -Verb RunAs"
    exit /b
)

echo.
echo  ============================================================
echo    旅游攻略分享平台  ·  一键停止
echo  ============================================================
echo.

call :kill_port 5173 前端 Vite
call :kill_port 8080 后端 Spring Boot

echo.
echo  ------------------------------------------------------------
echo    MySQL 服务保持运行；如需停止，执行：net stop MySQL2610
echo    若还有空白黑窗口残留，直接点右上角关闭即可
echo  ------------------------------------------------------------
echo.
%SystemRoot%\System32\ping.exe -n 9 127.0.0.1 >nul
exit /b 0

:kill_port
rem 结束占用指定端口的进程：%1=端口 %2=名称
set "P=%~1"
set "N=%~2"
set "HIT="
for /f "tokens=5" %%a in ('netstat -ano ^| findstr /C:":%P% " ^| findstr /C:"LISTENING"') do (
    if not "%%a"=="0" (
        taskkill /F /T /PID %%a >nul 2>&1
        set "HIT=1"
    )
)
if defined HIT (
    echo    [已停止] %N%  ·  端口 %P%
) else (
    echo    [未运行] %N%  ·  端口 %P%
)
exit /b 0
