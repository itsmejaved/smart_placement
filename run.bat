@echo off
setlocal
cd /d "%~dp0"

set "JAVA_CMD=java"
where java >nul 2>&1
if errorlevel 1 (
    if exist "C:\Program Files\Android\Android Studio\jbr\bin\java.exe" (
        set "JAVA_CMD=C:\Program Files\Android\Android Studio\jbr\bin\java.exe"
    ) else (
        echo Error: java not found in PATH or Android Studio JBR.
        exit /b 1
    )
)

"%JAVA_CMD%" -cp out com.placement.Main
