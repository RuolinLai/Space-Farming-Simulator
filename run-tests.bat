@echo off
REM Compile and run the simulation tests (no external libraries needed)
REM Requirements: JDK 17 or higher

echo === Space Farm Simulator Tests ===
if exist out-test rmdir /s /q out-test
mkdir out-test
dir /s /b src\*.java test\*.java > test-sources.txt
javac -encoding UTF-8 -d out-test @test-sources.txt
set BUILD=%errorlevel%
del test-sources.txt
if %BUILD% neq 0 (
    echo Build FAILED.
    exit /b 1
)
java -Djava.awt.headless=true -cp out-test spacefarm.SimulationEngineTest
