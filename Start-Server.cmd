@echo off
setlocal
cd /d "%~dp0"
rem Prefer an existing JDK, then the Android Studio JDK downloaded for this project.
if not defined JAVA_HOME (
    for /d %%J in ("%USERPROFILE%\.jdks\jbr-21*" "%USERPROFILE%\.jdks\temurin-21*") do (
        if not defined JAVA_HOME if exist "%%~fJ\bin\java.exe" set "JAVA_HOME=%%~fJ"
    )
)
if not defined JAVA_HOME if exist "%ProgramFiles%\Android\Android Studio\jbr\bin\java.exe" set "JAVA_HOME=%ProgramFiles%\Android\Android Studio\jbr"
echo MelodyNest - local music server
echo Keep this window open while using the Android emulator.
call "%~dp0gradlew.bat" :server:run --console=plain
if errorlevel 1 (
    echo Server stopped. Check the Java installation, SDK path and port in gradle.properties.
    pause
    exit /b 1
)
endlocal
