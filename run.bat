@echo off
setlocal EnableExtensions
cd /d "%~dp0"

if not defined JAVA_HOME (
    if exist "C:\Program Files\JetBrains\IntelliJ IDEA Community Edition 2025.1.3\jbr\bin\java.exe" (
        set "JAVA_HOME=C:\Program Files\JetBrains\IntelliJ IDEA Community Edition 2025.1.3\jbr"
    )
)
if not defined JAVA_HOME (
    for /d %%D in ("C:\Program Files\JetBrains\IntelliJ IDEA Community Edition*") do (
        if exist "%%~fD\jbr\bin\java.exe" set "JAVA_HOME=%%~fD\jbr"
    )
)
if not defined JAVA_HOME (
    echo [ERROR] Java 21 was not found.
    echo Set JAVA_HOME to a JDK 21+ installation and run this file again.
    pause
    exit /b 1
)

set "MVN=%CD%\tools\apache-maven-3.9.16\bin\mvn.cmd"
if not exist "%MVN%" (
    set "MVN=mvn"
    where mvn >nul 2>nul
    if errorlevel 1 (
        echo [ERROR] Maven was not found.
        echo Install Maven or restore tools\apache-maven-3.9.16.
        pause
        exit /b 1
    )
)

echo Starting the local MySQL server...
powershell -NoProfile -ExecutionPolicy Bypass -File "%CD%\tools\start-db.ps1"
if errorlevel 1 (
    echo [ERROR] MySQL could not be started. Check tools\mysql-console.log.
    pause
    exit /b 1
)

echo Launching Smart Campus Assistant...
call "%MVN%" javafx:run
if errorlevel 1 pause
endlocal
