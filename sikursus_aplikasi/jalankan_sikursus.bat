@echo off
rem [BARU] Pintasan untuk menjalankan SIKURSUS Desktop tanpa NetBeans.
rem Letakkan file ini SATU FOLDER dengan file .jar, lalu klik dua kali.
title SIKURSUS Desktop
cd /d "%~dp0"

java -jar "sikursus-desktop-1.0-RC1-jar-with-dependencies.jar"

if errorlevel 1 (
    echo.
    echo ============================================================
    echo  Aplikasi gagal dijalankan. Periksa:
    echo   1. Java sudah terpasang  ^(ketik: java -version^)
    echo   2. MySQL XAMPP sudah aktif ^(Start di XAMPP Control Panel^)
    echo   3. Database db_sikursus sudah di-import di phpMyAdmin
    echo ============================================================
    pause
)
