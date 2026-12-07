@echo off
rem ===========================================================================
rem  Smart Campus Assistant - portable launcher
rem
rem  JavaFX is not supported on the plain classpath, so this script puts the
rem  JavaFX jars on the module path and adds the required modules. Everything
rem  else (OpenCV, MySQL, OpenPDF, ...) stays on the classpath.
rem ===========================================================================
setlocal EnableExtensions EnableDelayedExpansion
cd /d "%~dp0"
set "HIDDEN=%~1"

rem --- 1. Locate a Java 21+ runtime -----------------------------------------
set "JAVA_EXE="
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" set "JAVA_EXE=%JAVA_HOME%\bin\java.exe"

rem Fall back to a JDK 21 installed in a standard location.
if not defined JAVA_EXE (
    for /d %%D in (
        "%ProgramFiles%\Java\jdk-21*"
        "%ProgramFiles%\Eclipse Adoptium\jdk-21*"
        "%ProgramFiles%\Microsoft\jdk-21*"
        "%LOCALAPPDATA%\Programs\Eclipse Adoptium\jdk-21*"
    ) do (
        if exist "%%~fD\bin\java.exe" (
            set "JAVA_HOME=%%~fD"
            set "JAVA_EXE=%%~fD\bin\java.exe"
        )
    )
)

rem Fall back to the JetBrains Runtime bundled with IntelliJ IDEA.
if not defined JAVA_EXE (
    for /d %%D in ("C:\Program Files\JetBrains\IntelliJ IDEA Community Edition*") do (
        if exist "%%~fD\jbr\bin\java.exe" (
            set "JAVA_HOME=%%~fD\jbr"
            set "JAVA_EXE=%%~fD\jbr\bin\java.exe"
        )
    )
)

rem Last resort: a java.exe that is already on PATH.
if not defined JAVA_EXE (
    for %%J in (java.exe) do set "JAVA_EXE=%%~$PATH:J"
)

if not defined JAVA_EXE (
    echo [ERROR] Java 21 was not found.
    echo Install JDK 21 or the JetBrains Runtime, set JAVA_HOME, then try again.
    if /i not "%HIDDEN%"=="--hidden" pause
    exit /b 1
)

rem --- 2. Start the portable MySQL when it is shipped next to the app ------
if exist "%~dp0tools\start-db.ps1" (
    powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0tools\start-db.ps1"
)

rem --- 3. Build the JavaFX module path (only the platform-specific jars) ---
set "JFX_PATH="
for %%J in ("%~dp0lib\javafx-*-win.jar") do (
    if exist "%%~fJ" (
        if defined JFX_PATH (
            set "JFX_PATH=!JFX_PATH!;%%~fJ"
        ) else (
            set "JFX_PATH=%%~fJ"
        )
    )
)

echo Launching Smart Campus Assistant...
if defined JFX_PATH (
    "%JAVA_EXE%" --module-path "!JFX_PATH!" --add-modules javafx.controls,javafx.swing -cp "%~dp0lib\*" com.smartcampus.Launcher
) else (
    "%JAVA_EXE%" -cp "%~dp0lib\*" com.smartcampus.Launcher
)
if errorlevel 1 if /i not "%HIDDEN%"=="--hidden" pause
endlocal
