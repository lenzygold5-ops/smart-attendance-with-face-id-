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

set "MVN=%CD%\tools\apache-maven-3.9.16\bin\mvn.cmd"
if not exist "%MVN%" set "MVN=mvn"

echo Starting the local MySQL server for the smoke test...
powershell -NoProfile -ExecutionPolicy Bypass -File "%CD%\tools\start-db.ps1"

call "%MVN%" test
if errorlevel 1 pause
endlocal
