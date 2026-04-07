@echo off
chcp 65001 >nul
title Jarvis - Remover da Inicializacao

set "REG_KEY=HKCU\Software\Microsoft\Windows\CurrentVersion\Run"
set "REG_NAME=Jarvis"

echo.
echo Removendo Jarvis da inicializacao do Windows...

reg delete "%REG_KEY%" /v "%REG_NAME%" /f >nul 2>&1

if %errorlevel% == 0 (
    echo [OK] Jarvis removido com sucesso!
) else (
    echo [AVISO] Entrada nao encontrada ou ja removida.
)

echo.
pause

