@echo off
REM Build and run Space Farm Simulator
REM Requirements: JDK 17 or higher (javac must be in PATH)

echo === Space Farm Simulator Build ===
if not exist out mkdir out

echo Compiling...
dir /s /b src\*.java > sources.txt
javac -d out -sourcepath src @sources.txt
del sources.txt

if %errorlevel% neq 0 (
    echo Build FAILED.
    pause
    exit /b 1
)

echo Build successful!
echo Launching Space Farm Simulator...
java -cp out spacefarm.SpaceFarmSimulator
pause
