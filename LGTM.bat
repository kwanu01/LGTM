@echo off
rem LGTM 실행. 두 번 누르면 Ollama를 켜고(설치되어 있고 꺼져 있을 때), LGTM.jar가 없으면 빌드한 뒤 게임 창을 연다.
rem 로컬 LLM이 없어도 게임은 미리 써 둔 지원자로 돈다.
setlocal
chcp 65001 >nul
cd /d "%~dp0"
title LGTM

rem Java를 함께 담은 Windows 배포본이면 옆의 LGTM.exe로 연다.
if exist "%~dp0LGTM.exe" (
    call :ollama %*
    start "LGTM" "%~dp0LGTM.exe" %*
    exit /b 0
)

where java >nul 2>nul
if errorlevel 1 (
    call :say "Java를 찾지 못했습니다. JDK 22 이상을 설치한 뒤 다시 실행해 주세요." "Java was not found. Install JDK 22 or later and run this again."
    pause
    exit /b 1
)

if not exist "LGTM.jar" (
    call :build
    if errorlevel 1 (
        call :say "빌드하지 못했습니다. 위의 메시지를 확인해 주세요." "The build failed. See the messages above."
        pause
        exit /b 1
    )
)

call :ollama %*

rem 게임은 새 창에서 java로 바로 연다. 배치 창에서 돌리면 Ctrl+C로 끝낼 때 "일괄 작업을 끝내시겠습니까"를 묻는다.
start "LGTM" java -jar "%~dp0LGTM.jar" %*
exit /b 0


:build
call :say "LGTM.jar가 없어 먼저 빌드합니다..." "LGTM.jar is missing, so it is being built first..."
where javac >nul 2>nul
if errorlevel 1 (
    call :say "javac를 찾지 못했습니다. JRE가 아니라 JDK를 설치해 주세요." "javac was not found. Install a JDK, not just a JRE."
    exit /b 1
)
set "BUILD=%TEMP%\lgtm-build-%RANDOM%%RANDOM%"
mkdir "%BUILD%\classes"
javac --release 21 -encoding UTF-8 -sourcepath src -d "%BUILD%\classes" src\Main.java
if errorlevel 1 goto :build_fail
rem 미리 써 둔 지원자 묶음(로컬 LLM이 없을 때 쓴다).
if exist "src\pack" xcopy /e /i /q /y "src\pack" "%BUILD%\classes\pack" >nul
rem Windows 콘솔 모듈은 JDK 22 이상에서만 컴파일된다. 없으면 Windows Terminal에서만 전체 화면이 된다.
javac --release 22 -encoding UTF-8 -cp "%BUILD%\classes" -d "%BUILD%\classes" src\io\WinConsole.java 2>nul
if errorlevel 1 call :say "알림: JDK 22 이상이 아니어서 Windows 콘솔 모듈을 넣지 않았습니다." "Note: this is not JDK 22 or later, so the Windows console module was left out."
> "%BUILD%\manifest.txt" echo Main-Class: Main
>> "%BUILD%\manifest.txt" echo Enable-Native-Access: ALL-UNNAMED
jar --create --file LGTM.jar --manifest "%BUILD%\manifest.txt" -C "%BUILD%\classes" .
if errorlevel 1 goto :build_fail
rmdir /s /q "%BUILD%"
exit /b 0

:build_fail
rmdir /s /q "%BUILD%" 2>nul
exit /b 1


:ollama
rem --offline이나 llm.api=openai·offline이면 Ollama를 켜지 않는다.
echo %* | find /i "--offline" >nul
if not errorlevel 1 exit /b 0
if /i "%LGTM_LLM_API%"=="offline" exit /b 0
if /i "%LGTM_LLM_API%"=="openai" exit /b 0
findstr /r /i /c:"^llm\.api *= *offline" /c:"^llm\.api *= *openai" lgtm.properties >nul 2>nul
if not errorlevel 1 exit /b 0
set "URL=%LGTM_OLLAMA_URL%"
if not defined URL set "URL=http://localhost:11434"
curl -s -m 2 -o nul "%URL%/api/version" >nul 2>nul
if not errorlevel 1 exit /b 0

rem Ollama 앱(ollama app.exe)을 다시 실행하면 앱 창이 뜬다. 창 없이 서버(ollama serve)만 켠다.
set "OLLAMA=%LOCALAPPDATA%\Programs\Ollama\ollama.exe"
if not exist "%OLLAMA%" (
    set "OLLAMA="
    for /f "delims=" %%p in ('where ollama 2^>nul') do if not defined OLLAMA set "OLLAMA=%%p"
)
if not defined OLLAMA exit /b 0
call :say "Ollama를 켜는 중입니다..." "Starting Ollama..."
powershell -NoProfile -Command "Start-Process -FilePath '%OLLAMA%' -ArgumentList serve -WindowStyle Hidden" >nul 2>nul
for /l %%i in (1,1,20) do (
    curl -s -m 1 -o nul "%URL%/api/version" >nul 2>nul
    if not errorlevel 1 exit /b 0
    timeout /t 1 /nobreak >nul
)
call :say "Ollama가 아직 준비되지 않았습니다. 다른 로컬 LLM이 없으면 미리 써 둔 지원자로 진행합니다." "Ollama isn't ready yet. Without another local LLM, the pre-written applicants take over."
timeout /t 2 /nobreak >nul
exit /b 0


:say
rem 안내 문구를 게임 언어로 쓴다. 첫째 인자는 한국어, 둘째는 영어.
if not defined LGTM_SAY_LANG call :lang
if /i "%LGTM_SAY_LANG%"=="en" echo %~2
if /i not "%LGTM_SAY_LANG%"=="en" echo %~1
exit /b 0

:lang
rem 게임과 같이 고른 언어(lgtm.lang)를 따르고, 없으면 Windows 표시 언어를 따른다. 한국어가 아니면 영어.
if exist "%~dp0lgtm.lang" set /p LGTM_SAY_LANG=<"%~dp0lgtm.lang"
if defined LGTM_SAY_LANG exit /b 0
for /f "delims=" %%l in ('powershell -NoProfile -Command "[Globalization.CultureInfo]::CurrentUICulture.TwoLetterISOLanguageName" 2^>nul') do set "LGTM_SAY_LANG=%%l"
if /i not "%LGTM_SAY_LANG%"=="ko" set "LGTM_SAY_LANG=en"
exit /b 0
