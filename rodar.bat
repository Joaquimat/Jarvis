@echo off
cd /d "%~dp0"
title JARVIS
echo.
echo  JARVIS - Assistente de Voz
echo.
call java -version >nul 2>&1
if %errorlevel% neq 0 (
    echo [ERRO] Java nao encontrado. Instale em: https://adoptium.net
    pause
    exit /b 1
)
echo [OK] Java detectado.
call mvn --version >nul 2>&1
if %errorlevel% neq 0 (
    echo [ERRO] Maven nao encontrado. Instale: winget install Apache.Maven
    pause
    exit /b 1
)
echo [OK] Maven encontrado.
if not exist "model-pt" (
    echo [ERRO] Modelo de voz nao encontrado.
    echo        Execute: scripts\baixar-modelo.bat
    pause
    exit /b 1
)
echo [OK] Modelo encontrado.
echo.
echo Compilando...
call mvn compile -q
if %errorlevel% neq 0 (
    echo [ERRO] Falha na compilacao!
    pause
    exit /b 1
)
echo [OK] Compilado.
echo.
echo Iniciando Jarvis...
echo Para configurar aplicativos, use configurar.bat
echo.
set "VOSK=%~dp0libs\vosk-win64-0.3.32"
set "M2=%USERPROFILE%\.m2\repository"
set "CP=target\classes;%M2%\net\java\dev\jna\jna\5.13.0\jna-5.13.0.jar;%M2%\com\google\code\gson\gson\2.10.1\gson-2.10.1.jar;%M2%\javazoom\jlayer\1.0.1\jlayer-1.0.1.jar"
java -Djna.encoding=UTF-8 -Dfile.encoding=UTF-8 -Djna.library.path="%VOSK%" --enable-native-access=ALL-UNNAMED -cp "%CP%" jarvis.Jarvis
echo.
echo Jarvis encerrou.
pause