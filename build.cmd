@echo off
:: Factoriocraft Essentials — Build Script (Command Prompt)
:: Sets JAVA_HOME to JDK 25 and builds the mod jar

:: Detect script directory so it works from anywhere
set SCRIPT_DIR=%~dp0
cd /d "%SCRIPT_DIR%"

:: Set JAVA_HOME to JDK 25 (Gradle 9.8.1 needs JVM 17+; Java 8 may be first on PATH)
set JAVA_HOME=C:\Program Files\Java\jdk-25.0.2
set PATH=C:\Program Files\Java\jdk-25.0.2\bin;%PATH%

echo Building Factoriocraft Essentials...
echo JAVA_HOME: %JAVA_HOME%

:: Build the jar (disable configuration cache to pick up code changes)
call gradlew.bat jar --no-configuration-cache

if %ERRORLEVEL% equ 0 (
    echo.
    echo Build succeeded!
    for %%f in (build\libs\fce-*.jar) do echo Jar: %%f
) else (
    echo.
    echo Build failed!
    exit /b 1
)
