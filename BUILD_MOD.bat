@echo off
cd /d "%~dp0"
echo Building Medieval Zombies. The first run downloads Minecraft files and can take 5-20 minutes.
echo.
call gradlew.bat build
if errorlevel 1 (
    echo.
    echo BUILD FAILED. Copy the red error text above and send it to Claude.
) else (
    echo.
    echo DONE. Your mod is in the build\libs folder:
    dir /b build\libs\*.jar
    explorer build\libs
)
pause
