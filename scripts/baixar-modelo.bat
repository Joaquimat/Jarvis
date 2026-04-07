@echo off
chcp 65001 >nul
title JARVIS - Baixando modelo de voz...

:: Garante que o diretório de trabalho é a raiz do projeto
cd /d "%~dp0.."

echo.
echo  ╔═══════════════════════════════════════════╗
echo  ║   Baixando modelo de voz em Portugues   ║
echo  ║   Tamanho: ~50MB - Aguarde...           ║
echo  ╚═══════════════════════════════════════════╝
echo.

if exist "model-pt" (
    echo  [OK] Modelo ja existe! Nada a fazer.
    pause
    exit /b 0
)

echo  Baixando de alphacephei.com...
powershell -Command "Invoke-WebRequest -Uri 'https://alphacephei.com/vosk/models/vosk-model-small-pt-0.3.zip' -OutFile 'model-pt.zip' -UseBasicParsing"

if not exist "model-pt.zip" (
    echo  [ERRO] Falha no download! Verifique sua internet.
    pause
    exit /b 1
)

echo  Extraindo modelo...
powershell -Command "Expand-Archive -Path 'model-pt.zip' -DestinationPath '.' -Force"

if exist "vosk-model-small-pt-0.3" (
    rename "vosk-model-small-pt-0.3" "model-pt"
)

del "model-pt.zip" 2>nul

if exist "model-pt" (
    echo.
    echo  [OK] Modelo baixado com sucesso!
    echo  Agora execute: rodar.bat
) else (
    echo  [ERRO] Erro ao extrair o modelo!
)

echo.
pause

