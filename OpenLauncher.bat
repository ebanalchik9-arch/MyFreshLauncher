@echo off
cd /d "%~dp0"
if not exist "build\classes\java\main\ru\myclient\MyLauncher.class" (
    echo Pervyi zapusk: sborka MyFreshLauncher...
    call gradlew.bat compileJava --no-configuration-cache
    if errorlevel 1 (
        pause
        exit /b 1
    )
)
start "MyFreshLauncher" javaw -cp "%~dp0build\classes\java\main" ru.myclient.MyLauncher