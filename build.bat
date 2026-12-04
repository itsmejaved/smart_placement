@echo off
setlocal
cd /d "%~dp0"

set "JAVAC_CMD=javac"
where javac >nul 2>&1
if errorlevel 1 (
    if exist "C:\Program Files\Android\Android Studio\jbr\bin\javac.exe" (
        set "JAVAC_CMD=C:\Program Files\Android\Android Studio\jbr\bin\javac.exe"
    ) else (
        echo Error: javac not found in PATH or Android Studio JBR.
        exit /b 1
    )
)

if not exist "out" mkdir "out"
dir /s /b src\*.java > sources.txt
"%JAVAC_CMD%" -d out @sources.txt
set "ERR=%errorlevel%"
del sources.txt
if %ERR% neq 0 (
    echo Build failed!
    exit /b %ERR%
)
echo Build succeeded! Compiled classes are in "%~dp0out".
