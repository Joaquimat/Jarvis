@echo off
chcp 65001 > nul

:: Garante que o diretório de trabalho é a raiz do projeto
cd /d "%~dp0.."

echo ============================================
echo   Piper TTS - Escolha sua voz
echo ============================================
echo.
echo   Oua amostras ANTES de baixar:
echo   https://rhasspy.github.io/piper-samples/
echo.
echo   === JARVIS-like (recomendado) ===
echo.
echo   [1] en-GB - george  (MASCULINA BRITANICA - mais parecida com JARVIS)
echo   [2] en-US - ryan    (masculina americana, alta qualidade)
echo   [3] en-GB - alan    (masculina britanica, timbre diferente)
echo.
echo   === Portugues ===
echo.
echo   [4] pt-BR - faber      (masculina, media qualidade)
echo   [5] pt-BR - edresson   (masculina, diferente timbre)
echo   [6] pt-PT - tugao      (masculina, sotaque portugal)
echo.
echo   [7] Inserir URL direto do modelo .onnx (qualquer voz do Piper)
echo.
echo   Lista completa: https://huggingface.co/rhasspy/piper-voices
echo.
set /p CHOICE="Escolha [1-7]: "

if "%CHOICE%"=="1" goto GEORGE
if "%CHOICE%"=="2" goto RYAN
if "%CHOICE%"=="3" goto ALAN
if "%CHOICE%"=="4" goto FABER
if "%CHOICE%"=="5" goto EDRESSON
if "%CHOICE%"=="6" goto TUGAO
if "%CHOICE%"=="7" goto CUSTOM
echo Opcao invalida.
pause
exit /b 1

:GEORGE
set MODEL_NAME=en_GB-george-medium
set MODEL_URL=https://huggingface.co/rhasspy/piper-voices/resolve/v1.0.0/en/en_GB/george/medium/en_GB-george-medium.onnx
set MODEL_JSON_URL=https://huggingface.co/rhasspy/piper-voices/resolve/v1.0.0/en/en_GB/george/medium/en_GB-george-medium.onnx.json
goto DOWNLOAD

:RYAN
set MODEL_NAME=en_US-ryan-high
set MODEL_URL=https://huggingface.co/rhasspy/piper-voices/resolve/v1.0.0/en/en_US/ryan/high/en_US-ryan-high.onnx
set MODEL_JSON_URL=https://huggingface.co/rhasspy/piper-voices/resolve/v1.0.0/en/en_US/ryan/high/en_US-ryan-high.onnx.json
goto DOWNLOAD

:ALAN
set MODEL_NAME=en_GB-alan-medium
set MODEL_URL=https://huggingface.co/rhasspy/piper-voices/resolve/v1.0.0/en/en_GB/alan/medium/en_GB-alan-medium.onnx
set MODEL_JSON_URL=https://huggingface.co/rhasspy/piper-voices/resolve/v1.0.0/en/en_GB/alan/medium/en_GB-alan-medium.onnx.json
goto DOWNLOAD

:FABER
set MODEL_NAME=pt_BR-faber-medium
set MODEL_URL=https://huggingface.co/rhasspy/piper-voices/resolve/v1.0.0/pt/pt_BR/faber/medium/pt_BR-faber-medium.onnx
set MODEL_JSON_URL=https://huggingface.co/rhasspy/piper-voices/resolve/v1.0.0/pt/pt_BR/faber/medium/pt_BR-faber-medium.onnx.json
goto DOWNLOAD

:EDRESSON
set MODEL_NAME=pt_BR-edresson-low
set MODEL_URL=https://huggingface.co/rhasspy/piper-voices/resolve/v1.0.0/pt/pt_BR/edresson/low/pt_BR-edresson-low.onnx
set MODEL_JSON_URL=https://huggingface.co/rhasspy/piper-voices/resolve/v1.0.0/pt/pt_BR/edresson/low/pt_BR-edresson-low.onnx.json
goto DOWNLOAD

:TUGAO
set MODEL_NAME=pt_PT-tugao-medium
set MODEL_URL=https://huggingface.co/rhasspy/piper-voices/resolve/v1.0.0/pt/pt_PT/tugao/medium/pt_PT-tugao-medium.onnx
set MODEL_JSON_URL=https://huggingface.co/rhasspy/piper-voices/resolve/v1.0.0/pt/pt_PT/tugao/medium/pt_PT-tugao-medium.onnx.json
goto DOWNLOAD

:CUSTOM
echo.
echo Cole a URL direta do arquivo .onnx
echo Exemplo: https://huggingface.co/rhasspy/piper-voices/resolve/.../nome.onnx
echo.
set /p MODEL_URL="URL do .onnx: "
if "%MODEL_URL%"=="" ( echo URL vazia. & pause & exit /b 1 )
for %%F in ("%MODEL_URL%") do set MODEL_NAME=%%~nF
set MODEL_JSON_URL=%MODEL_URL%.json
echo.
echo Modelo detectado: %MODEL_NAME%
echo.
goto DOWNLOAD

:DOWNLOAD
echo.
echo ============================================
echo  Baixando: %MODEL_NAME%
echo ============================================
echo.

if not exist piper mkdir piper

if exist "piper\piper.exe" (
    echo [OK] piper.exe ja instalado, pulando...
) else (
    echo [1/3] Baixando Piper para Windows...
    powershell -NoProfile -Command "Invoke-WebRequest -Uri 'https://github.com/rhasspy/piper/releases/download/2023.11.14-2/piper_windows_amd64.zip' -OutFile 'piper\piper_windows_amd64.zip' -UseBasicParsing"
    if not exist "piper\piper_windows_amd64.zip" ( echo [ERRO] Falha ao baixar piper. & pause & exit /b 1 )

    echo Extraindo piper.exe...
    powershell -NoProfile -Command "Expand-Archive -Path 'piper\piper_windows_amd64.zip' -DestinationPath 'piper\tmp' -Force"
    xcopy "piper\tmp\piper\*" "piper\" /E /I /Y > nul 2>&1
    xcopy "piper\tmp\*"       "piper\" /E /I /Y > nul 2>&1
    rmdir /S /Q "piper\tmp"                > nul 2>&1
    del /Q "piper\piper_windows_amd64.zip" > nul 2>&1

    if not exist "piper\piper.exe" ( echo [ERRO] piper.exe nao encontrado. & pause & exit /b 1 )
    echo [OK] piper.exe instalado.
)

echo [2/3] Baixando modelo %MODEL_NAME%...
powershell -NoProfile -Command "Invoke-WebRequest -Uri '%MODEL_URL%' -OutFile 'piper\%MODEL_NAME%.onnx' -UseBasicParsing"
if not exist "piper\%MODEL_NAME%.onnx" ( echo [ERRO] Falha ao baixar o modelo. & pause & exit /b 1 )

echo [3/3] Baixando configuracao do modelo...
powershell -NoProfile -Command "Invoke-WebRequest -Uri '%MODEL_JSON_URL%' -OutFile 'piper\%MODEL_NAME%.onnx.json' -UseBasicParsing"

echo.
echo ============================================
echo   Voz pronta: %MODEL_NAME%
echo ============================================
echo.
echo Para usar manualmente, edite o config.json:
echo   "ttsEngine": "piper"
echo   "piperModel": "piper\%MODEL_NAME%.onnx"
echo.
set /p APPLY="Ativar esta voz no config.json agora? (S/N): "
if /i "%APPLY%"=="S" (
    powershell -NoProfile -Command "(Get-Content 'config.json') -replace '\"piperModel\":\s*\"[^\"]*\"', '\"piperModel\": \"piper\\%MODEL_NAME%.onnx\"' | Set-Content 'config.json'"
    powershell -NoProfile -Command "(Get-Content 'config.json') -replace '\"ttsEngine\":\s*\"[^\"]*\"', '\"ttsEngine\": \"piper\"' | Set-Content 'config.json'"
    echo [OK] config.json atualizado! Reinicie o Jarvis para aplicar.
)
echo.
pause

