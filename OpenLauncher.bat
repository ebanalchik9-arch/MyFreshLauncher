@echo off
cd /d "%~dp0"
title MyFreshLauncher - Bootstrapping

set "J21="
if exist "%~dp0game_data\java21\bin\java.exe" set "J21=%~dp0game_data\java21"

if "%J21%"=="" (
    for /d %%D in ("C:\Program Files\Eclipse Adoptium\jdk-21*" "C:\Program Files\Eclipse Adoptium\jdk-25*" "C:\Program Files\Java\jdk-21*" "C:\Program Files\Java\jdk-25*") do (
        if exist "%%~fD\bin\java.exe" set "J21=%%~fD"
    )
)

if "%J21%"=="" (
    echo [INFO] Java 21 not found. Downloading portable JDK 21 automatically...
    echo [INFO] Please wait 1-2 minutes, do not close this window.
    powershell -NoProfile -ExecutionPolicy Bypass -Command "New-Item -ItemType Directory -Force -Path 'game_data\java21' | Out-Null; Invoke-WebRequest -Uri 'https://api.adoptium.net/v3/binary/latest/21/ga/windows/x64/jdk/hotspot/normal/eclipse' -OutFile 'game_data\jdk21.zip'; Expand-Archive -Path 'game_data\jdk21.zip' -DestinationPath 'game_data\java21_tmp' -Force; $sub = Get-ChildItem 'game_data\java21_tmp' -Directory | Select-Object -First 1; Move-Item -Path "$($sub.FullName)\*" -Destination 'game_data\java21' -Force; Remove-Item -Recurse -Force 'game_data\java21_tmp','game_data\jdk21.zip'"
    if exist "%~dp0game_data\java21\bin\java.exe" (
        set "J21=%~dp0game_data\java21"
        echo [SUCCESS] Portable Java 21 installed successfully!
    )
)

if "%J21%"=="" (
    color 0C
    echo ========================================================
    echo [ERROR] FAILED TO DOWNLOAD OR INSTALL JAVA 21!
    echo Please check your internet connection and try again.
    echo ========================================================
    pause
    exit /b 1
)

set "JAVA_HOME=%J21%"
set "PATH=%JAVA_HOME%\bin;%PATH%"

if not exist "build\classes\java\main\ru\myclient\MyLauncher.class" (
    echo [INFO] First launch: compiling MyFreshLauncher...
    call gradlew.bat compileJava --no-configuration-cache
    if errorlevel 1 (
        color 0C
        echo ========================================================
        echo [ERROR] BUILD FAILED! Could not compile the launcher.
        echo ========================================================
        pause
        exit /b 1
    )
    echo [SUCCESS] Build completed! Launching GUI...
)

start "MyFreshLauncher" "%J21%\bin\javaw.exe" -cp "%~dp0build\classes\java\main" ru.myclient.MyLauncher