@echo off
cd /d "%~dp0"
title MyFreshLauncher - Bootstrapping

set "J21="
if exist "%~dp0game_data\java21\bin\java.exe" set "J21=%~dp0game_data\java21"

if "%J21%"=="" (
    for /f "delims=" %%I in ('powershell -NoProfile -Command "(Get-ChildItem 'C:\Program Files\Eclipse Adoptium','C:\Program Files\Java' -Directory -ErrorAction SilentlyContinue | Where-Object { $_.Name -match '2[1-9]' } | Select-Object -First 1).FullName"') do set "J21=%%I"
)

if "%J21%"=="" (
    echo [INFO] Java 21 not found. Downloading portable JDK 21 automatically...
    powershell -NoProfile -ExecutionPolicy Bypass -Command "New-Item -ItemType Directory -Force -Path 'game_data\java21' | Out-Null; Invoke-WebRequest -Uri 'https://api.adoptium.net/v3/binary/latest/21/ga/windows/x64/jdk/hotspot/normal/eclipse' -OutFile 'game_data\jdk21.zip'; Expand-Archive -Path 'game_data\jdk21.zip' -DestinationPath 'game_data\java21_tmp' -Force; Get-ChildItem 'game_data\java21_tmp' -Directory | Select-Object -First 1 | Get-ChildItem | Move-Item -Destination 'game_data\java21' -Force; Remove-Item -Recurse -Force 'game_data\java21_tmp','game_data\jdk21.zip'"
    if exist "%~dp0game_data\java21\bin\java.exe" set "J21=%~dp0game_data\java21"
)

if "%J21%"=="" (
    color 0C
    echo [ERROR] FAILED TO FIND OR DOWNLOAD JAVA 21!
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
        echo [ERROR] BUILD FAILED!
        pause
        exit /b 1
    )
)

start "MyFreshLauncher" "%J21%\bin\javaw.exe" -cp "%~dp0build\classes\java\main" ru.myclient.MyLauncher