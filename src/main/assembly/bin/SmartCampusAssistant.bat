@echo off
setlocal EnableExtensions
cd /d "%~dp0"

if not defined JAVA_HOME (
    if exist "C:\Program Files\JetBrains\IntelliJ IDEA Community Edition 2025.1.3\jbr\bin\java.exe" (
        set "JAVA_HOME=C:\Program Files\JetBrains\IntelliJ IDEA Community Edition 2025.1.3\jbr"
    )
)
if not defined JAVA_HOME (
    for /d %%D in ("C:\Program Files\JetBrains\IntelliJ IDEA Community Edition*\jbr") do (
        if exist "%%~fD\bin\java.exe" set "JAVA_HOME=%%~fD"
    )
)
if not defined JAVA_HOME (
    echo [ERROR] Java 21 was not found.
    echo Install JDK 21 or JBR 21 and set JAVA_HOME, then run SmartCampusAssistant.bat again.
    pause
    exit /b 1
)

if exist "%~dp0tools\start-db.ps1" (
    powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0tools\start-db.ps1"
)

echo Launching Smart Campus Assistant...
java -cp "lib/*" com.smartcampus.Launcher
