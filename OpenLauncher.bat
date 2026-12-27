@echo off
cd /d "%~dp0"

set "J21="
if exist "%~dp0game_data\java21\bin\java.exe" set "J21=%~dp0game_data\java21"

if "%J21%"=="" (
    for /d %%D in ("C:\Program Files\Eclipse Adoptium\jdk-21*" "C:\Program Files\Eclipse Adoptium\jdk-25*" "C:\Program Files\Java\jdk-21*" "C:\Program Files\Java\jdk-25*") do (
        if exist "%%~fD\bin\java.exe" set "J21=%%~fD"
    )
)

if "%J21%"=="" (
    echo Java 21 ne naydena! Avtomaticheskaya zagruzka portativnoy Java 21...
    powershell -NoProfile -ExecutionPolicy Bypass -Command "New-Item -ItemType Directory -Force -Path 'game_data\java21' | Out-Null; Invoke-WebRequest -Uri 'https://api.adoptium.net/v3/binary/latest/21/ga/windows/x64/jdk/hotspot/normal/eclipse' -OutFile 'game_data\jdk21.zip'; Expand-Archive -Path 'game_data\jdk21.zip' -DestinationPath 'game_data\java21_tmp' -Force; $sub = Get-ChildItem 'game_data\java21_tmp' -Directory | Select-Object -First 1; Move-Item -Path "$($sub.FullName)\*" -Destination 'game_data\java21' -Force; Remove-Item -Recurse -Force 'game_data\java21_tmp','game_data\jdk21.zip'"
    if exist "%~dp0game_data\java21\bin\java.exe" set "J21=%~dp0game_data\java21"
)

if "%J21%"=="" (
    echo Oshibka zagruzki Java 21! Prover internet-soedinenie.
    pause
    exit /b 1
)

set "JAVA_HOME=%J21%"
set "PATH=%JAVA_HOME%\bin;%PATH%"

if not exist "build\classes\java\main\ru\myclient\MyLauncher.class" (
    echo Pervyi zapusk: sborka MyFreshLauncher...
    call gradlew.bat compileJava --no-configuration-cache
    if errorlevel 1 (
        pause
        exit /b 1
    )
)

start "MyFreshLauncher" "%J21%\bin\javaw.exe" -cp "%~dp0build\classes\java\main" ru.myclient.MyLauncher