@echo off
chcp 936 >nul
setlocal
cd /d "%~dp0"

rem ============================================================
rem  旅游攻略平台 - 桌面快捷方式入口
rem  服务已在运行：静默打开浏览器（不弹 UAC、不弹黑窗口）
rem  服务未运行：转交「一键启动.bat」完成启动
rem ============================================================

netstat -ano | findstr /C:":8080 " | findstr /C:"LISTENING" >nul 2>&1
if errorlevel 1 goto :needstart

netstat -ano | findstr /C:":5173 " | findstr /C:"LISTENING" >nul 2>&1
if errorlevel 1 goto :needstart

start "" explorer.exe "http://localhost:5173"
exit /b 0

:needstart
rem MySQL 已在运行时不弹 UAC；若 MySQL 未启动会提示右键以管理员身份运行
call "%~dp0启动开发环境.bat" %*
