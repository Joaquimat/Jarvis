@echo off
chcp 65001 >nul
title Jarvis - Registrar na Inicializacao

:: Garante que o diretório de trabalho é a raiz do projeto
cd /d "%~dp0.."

echo.
echo  ======================================
echo       J A R V I S - Startup Setup
echo  ======================================
echo.

net session >nul 2>&1
if %errorlevel% == 0 (
    echo [AVISO] Voce esta executando como ADMINISTRADOR.
    echo         Isso pode causar problemas com o startup do usuario.
    echo         Feche esta janela e execute SEM clicar em "Executar como admin".
    echo.
    pause
    exit /b 1
)

set "JARVIS_DIR=%~dp0.."
set "REG_KEY=HKCU\Software\Microsoft\Windows\CurrentVersion\Run"
set "REG_NAME=Jarvis"
set "LAUNCHER=%JARVIS_DIR%\rodar.bat"

echo Registrando Jarvis para iniciar automaticamente...
echo Pasta: %JARVIS_DIR%
echo.

reg add "%REG_KEY%" /v "%REG_NAME%" /t REG_SZ /d "cmd /c start \"\" /min \"%LAUNCHER%\"" /f >nul 2>&1

if %errorlevel% == 0 (
    echo [OK] Jarvis sera iniciado automaticamente ao fazer login!
    echo [OK] Nao precisa de administrador.
    echo.
    echo Para remover, execute: scripts\remover-startup.bat
) else (
    echo [ERRO] Nao foi possivel registrar. Tente novamente SEM rodar como admin.
)

echo.
pause

