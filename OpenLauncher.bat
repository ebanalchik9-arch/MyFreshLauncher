@echo off
cd /d "%~dp0"
if not exist "build\classes\java\main\ru\myclient\MyLauncher.class" (
    echo Pervyi zapusk: sborka MyFreshLauncher (zhdi 1-2 minuty)...
    call gradlew.bat compileJava --no-configuration-cache
    if errorlevel 1 (
        echo Oshibka sborki! Prover, ustanovlena li Java 21.
        pause
        exit /b 1
    )
)
start "" javaw -cp build\classes\java\main ru.myclient.MyLauncher