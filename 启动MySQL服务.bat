@echo off
chcp 65001 >nul
title 启动 MySQL 服务 (MySQL2610)
color 0A

net session >nul 2>&1
if %errorLevel% neq 0 (
    echo ============================================================
    echo   需要管理员权限
    echo   请关闭本窗口，右键点击本文件，选择"以管理员身份运行"
    echo ============================================================
    echo.
    pause
    exit /b 1
)

echo ============================================================
echo   正在启动 MySQL 服务：MySQL2610
echo ============================================================
echo.

net start MySQL2610

if %errorLevel% equ 0 (
    echo.
    echo [成功] MySQL 已启动，端口 3306 应该已经就绪
    echo        现在可以回到网站测试：http://localhost:5173
) else (
    echo.
    echo [失败] 启动未成功，可能原因：
    echo        1. 服务名不对，请在 services.msc 中确认
    echo        2. 数据目录 D:\mysql 有损坏，需要查看错误日志
)

echo.
pause
