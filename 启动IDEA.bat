@echo off
chcp 65001 >nul
title 启动 IntelliJ IDEA - 旅游攻略项目
set IDEA_PROPERTIES=D:\idea-home3\idea.properties

echo ============================================
echo   正在启动 IntelliJ IDEA
echo   项目：D:\travel-guide\backend
echo   JDK ：D:\devtools\jdk-17.0.21+9
echo ============================================
echo.

start "" "D:\devtools\idea\bin\idea64.exe" "D:\travel-guide\backend"

echo IDEA 已启动，本窗口可以关闭。
timeout /t 3 >nul
