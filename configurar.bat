@echo off
chcp 65001 > nul
cd /d "%~dp0"
set "CFG=%~dp0config.json"
title Jarvis - Configurar

:MENU
cls
echo.
echo  ╔══════════════════════════════════════════════╗
echo  ║        JARVIS - Central de Configuração      ║
echo  ╠══════════════════════════════════════════════╣
echo  ║  Aplicativos que abrem ao dizer a frase:     ║
echo  ║  "Acorda criança, papai chegou"              ║
echo  ╚══════════════════════════════════════════════╝
echo.

powershell -NoProfile -Command ^
    "$c = Get-Content '%CFG%' -Raw | ConvertFrom-Json;" ^
    "$apps = @($c.apps);" ^
    "$urls = @($c.urls);" ^
    "if ($apps.Count -eq 0 -and $urls.Count -eq 0) {" ^
    "    Write-Host '  (nenhum app ou URL configurado ainda)' -ForegroundColor Yellow" ^
    "} else {" ^
    "    if ($apps.Count -gt 0) {" ^
    "        Write-Host '  APPS:' -ForegroundColor Cyan;" ^
    "        for ($i=0;$i -lt $apps.Count;$i++) { Write-Host ('    [' + ($i+1) + '] ' + $apps[$i]) }" ^
    "    }" ^
    "    if ($urls.Count -gt 0) {" ^
    "        Write-Host '  URLS:' -ForegroundColor Cyan;" ^
    "        for ($i=0;$i -lt $urls.Count;$i++) { Write-Host ('    [' + ($i+1) + '] ' + $urls[$i]) }" ^
    "    }" ^
    "}"

echo.
echo  ─────────────────────────────────────────────
echo   [1] Adicionar aplicativo
echo   [2] Remover aplicativo
echo   [3] Adicionar URL (abre no navegador)
echo   [4] Remover URL
echo   [5] Alterar frase de ativacao
echo   [6] Alterar motor de voz
echo   [7] Abrir config.json no Notepad (avancado)
echo   [0] Sair
echo  ─────────────────────────────────────────────
echo.
set /p CHOICE="  Escolha uma opcao: "

if "%CHOICE%"=="1" goto ADD_APP
if "%CHOICE%"=="2" goto REMOVE_APP
if "%CHOICE%"=="3" goto ADD_URL
if "%CHOICE%"=="4" goto REMOVE_URL
if "%CHOICE%"=="5" goto CHANGE_PHRASE
if "%CHOICE%"=="6" goto CHANGE_ENGINE
if "%CHOICE%"=="7" goto EDIT_MANUAL
if "%CHOICE%"=="0" exit /b 0
goto MENU

:: ─────────────────────────────────────────────────────────
:ADD_APP
cls
echo.
echo  Adicionar Aplicativo
echo  ─────────────────────────────────────────────
echo.
echo  Cole o caminho completo do executavel (.exe):
echo.
echo  Exemplos:
echo    C:\Program Files\Google\Chrome\Application\chrome.exe
echo    C:\Program Files\Spotify\Spotify.exe
echo    C:\Windows\System32\calc.exe
echo.
set /p APP_PATH="  Caminho: "
if "%APP_PATH%"=="" (
    echo  [!] Operacao cancelada.
    timeout /t 2 >nul
    goto MENU
)

powershell -NoProfile -Command ^
    "$c = Get-Content '%CFG%' -Raw | ConvertFrom-Json;" ^
    "$apps = [System.Collections.Generic.List[string]]::new();" ^
    "if ($c.apps) { $apps.AddRange([string[]]$c.apps) };" ^
    "$path = '%APP_PATH%'.Trim();" ^
    "if ($apps.Contains($path)) {" ^
    "    Write-Host '[!] Este app ja esta na lista.' -ForegroundColor Yellow" ^
    "} elseif (-not (Test-Path $path)) {" ^
    "    Write-Host '[AVISO] Arquivo nao encontrado, mas foi adicionado assim mesmo.' -ForegroundColor Yellow;" ^
    "    $apps.Add($path);" ^
    "    $c.apps = $apps.ToArray();" ^
    "    $c | ConvertTo-Json -Depth 10 | Set-Content '%CFG%' -Encoding UTF8" ^
    "} else {" ^
    "    $apps.Add($path);" ^
    "    $c.apps = $apps.ToArray();" ^
    "    $c | ConvertTo-Json -Depth 10 | Set-Content '%CFG%' -Encoding UTF8;" ^
    "    Write-Host '[OK] Aplicativo adicionado com sucesso!' -ForegroundColor Green" ^
    "}"

echo.
pause
goto MENU

:: ─────────────────────────────────────────────────────────
:REMOVE_APP
cls
echo.
echo  Remover Aplicativo
echo  ─────────────────────────────────────────────
echo.

powershell -NoProfile -Command ^
    "$c = Get-Content '%CFG%' -Raw | ConvertFrom-Json;" ^
    "$apps = @($c.apps);" ^
    "if ($apps.Count -eq 0) { Write-Host '  Nenhum app configurado.' -ForegroundColor Yellow; exit };" ^
    "for ($i=0; $i -lt $apps.Count; $i++) { Write-Host ('  [' + ($i+1) + '] ' + $apps[$i]) }"

echo.
set /p NUM="  Numero do app para remover (0 para cancelar): "
if "%NUM%"=="0" goto MENU
if "%NUM%"=="" goto MENU

powershell -NoProfile -Command ^
    "$n = [int]'%NUM%' - 1;" ^
    "$c = Get-Content '%CFG%' -Raw | ConvertFrom-Json;" ^
    "$apps = [System.Collections.Generic.List[string]]::new();" ^
    "if ($c.apps) { $apps.AddRange([string[]]$c.apps) };" ^
    "if ($n -ge 0 -and $n -lt $apps.Count) {" ^
    "    $removed = $apps[$n];" ^
    "    $apps.RemoveAt($n);" ^
    "    $c.apps = $apps.ToArray();" ^
    "    $c | ConvertTo-Json -Depth 10 | Set-Content '%CFG%' -Encoding UTF8;" ^
    "    Write-Host ('[OK] Removido: ' + $removed) -ForegroundColor Green" ^
    "} else {" ^
    "    Write-Host '[!] Numero invalido.' -ForegroundColor Red" ^
    "}"

echo.
pause
goto MENU

:: ─────────────────────────────────────────────────────────
:ADD_URL
cls
echo.
echo  Adicionar URL
echo  ─────────────────────────────────────────────
echo.
echo  A URL sera aberta no seu navegador padrao.
echo.
echo  Exemplos:
echo    https://www.youtube.com
echo    https://web.whatsapp.com
echo.
set /p URL_VAL="  URL: "
if "%URL_VAL%"=="" (
    echo  [!] Operacao cancelada.
    timeout /t 2 >nul
    goto MENU
)

powershell -NoProfile -Command ^
    "$c = Get-Content '%CFG%' -Raw | ConvertFrom-Json;" ^
    "$urls = [System.Collections.Generic.List[string]]::new();" ^
    "if ($c.urls) { $urls.AddRange([string[]]$c.urls) };" ^
    "$url = '%URL_VAL%'.Trim();" ^
    "if ($urls.Contains($url)) {" ^
    "    Write-Host '[!] Esta URL ja esta na lista.' -ForegroundColor Yellow" ^
    "} else {" ^
    "    $urls.Add($url);" ^
    "    $c.urls = $urls.ToArray();" ^
    "    $c | ConvertTo-Json -Depth 10 | Set-Content '%CFG%' -Encoding UTF8;" ^
    "    Write-Host '[OK] URL adicionada com sucesso!' -ForegroundColor Green" ^
    "}"

echo.
pause
goto MENU

:: ─────────────────────────────────────────────────────────
:REMOVE_URL
cls
echo.
echo  Remover URL
echo  ─────────────────────────────────────────────
echo.

powershell -NoProfile -Command ^
    "$c = Get-Content '%CFG%' -Raw | ConvertFrom-Json;" ^
    "$urls = @($c.urls);" ^
    "if ($urls.Count -eq 0) { Write-Host '  Nenhuma URL configurada.' -ForegroundColor Yellow; exit };" ^
    "for ($i=0; $i -lt $urls.Count; $i++) { Write-Host ('  [' + ($i+1) + '] ' + $urls[$i]) }"

echo.
set /p NUM="  Numero da URL para remover (0 para cancelar): "
if "%NUM%"=="0" goto MENU
if "%NUM%"=="" goto MENU

powershell -NoProfile -Command ^
    "$n = [int]'%NUM%' - 1;" ^
    "$c = Get-Content '%CFG%' -Raw | ConvertFrom-Json;" ^
    "$urls = [System.Collections.Generic.List[string]]::new();" ^
    "if ($c.urls) { $urls.AddRange([string[]]$c.urls) };" ^
    "if ($n -ge 0 -and $n -lt $urls.Count) {" ^
    "    $removed = $urls[$n];" ^
    "    $urls.RemoveAt($n);" ^
    "    $c.urls = $urls.ToArray();" ^
    "    $c | ConvertTo-Json -Depth 10 | Set-Content '%CFG%' -Encoding UTF8;" ^
    "    Write-Host ('[OK] Removida: ' + $removed) -ForegroundColor Green" ^
    "} else {" ^
    "    Write-Host '[!] Numero invalido.' -ForegroundColor Red" ^
    "}"

echo.
pause
goto MENU

:: ─────────────────────────────────────────────────────────
:CHANGE_PHRASE
cls
echo.
echo  Alterar Frase de Ativacao
echo  ─────────────────────────────────────────────
echo.

powershell -NoProfile -Command ^
    "$c = Get-Content '%CFG%' -Raw | ConvertFrom-Json;" ^
    "Write-Host ('  Frase atual: ' + $c.activationPhrase) -ForegroundColor Cyan"

echo.
echo  Digite a nova frase de ativacao:
echo  (use palavras simples, sem acentos para maior precisao)
echo.
set /p NEW_PHRASE="  Nova frase: "
if "%NEW_PHRASE%"=="" (
    echo  [!] Operacao cancelada.
    timeout /t 2 >nul
    goto MENU
)

powershell -NoProfile -Command ^
    "$c = Get-Content '%CFG%' -Raw | ConvertFrom-Json;" ^
    "$c.activationPhrase = '%NEW_PHRASE%';" ^
    "$c | ConvertTo-Json -Depth 10 | Set-Content '%CFG%' -Encoding UTF8;" ^
    "Write-Host '[OK] Frase de ativacao atualizada!' -ForegroundColor Green"

echo.
pause
goto MENU

:: ─────────────────────────────────────────────────────────
:CHANGE_ENGINE
cls
echo.
echo  Alterar Motor de Voz (TTS)
echo  ─────────────────────────────────────────────
echo.

powershell -NoProfile -Command ^
    "$c = Get-Content '%CFG%' -Raw | ConvertFrom-Json;" ^
    "Write-Host ('  Motor atual: ' + $c.ttsEngine) -ForegroundColor Cyan"

echo.
echo   [1] piper    - Voz neural offline (recomendado, mais natural)
echo   [2] edgetts  - Microsoft Edge TTS online (otimo, sem conta)
echo   [3] sapi5    - Voz do Windows (funciona sempre, qualidade menor)
echo   [4] google   - Google TTS online (sem conta)
echo   [5] azure    - Microsoft Azure TTS (requer chave paga)
echo   [0] Cancelar
echo.
set /p ENG="  Escolha: "

if "%ENG%"=="1" set ENGINE_VAL=piper
if "%ENG%"=="2" set ENGINE_VAL=edgetts
if "%ENG%"=="3" set ENGINE_VAL=sapi5
if "%ENG%"=="4" set ENGINE_VAL=google
if "%ENG%"=="5" set ENGINE_VAL=azure
if "%ENG%"=="0" goto MENU
if not defined ENGINE_VAL goto MENU

powershell -NoProfile -Command ^
    "$c = Get-Content '%CFG%' -Raw | ConvertFrom-Json;" ^
    "$c.ttsEngine = '%ENGINE_VAL%';" ^
    "$c | ConvertTo-Json -Depth 10 | Set-Content '%CFG%' -Encoding UTF8;" ^
    "Write-Host ('[OK] Motor de voz alterado para: %ENGINE_VAL%') -ForegroundColor Green"

if "%ENG%"=="1" (
    echo.
    echo  [!] Se o Piper ainda nao estiver instalado, execute:
    echo      scripts\baixar-piper.bat
)

set ENGINE_VAL=
echo.
pause
goto MENU

:: ─────────────────────────────────────────────────────────
:EDIT_MANUAL
echo.
echo  Abrindo config.json no Notepad...
start "" notepad "%CFG%"
goto MENU

