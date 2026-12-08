#!/bin/bash
# Build and run Space Farm Simulator
# Requirements: JDK 17 or higher

echo "=== Space Farm Simulator Build ==="
mkdir -p out

echo "Compiling..."
javac -encoding UTF-8 -d out -sourcepath src $(find src -name "*.java")

if [ $? -ne 0 ]; then
    echo "Build FAILED."
    exit 1
fi

echo "Build successful!"
echo "Launching Space Farm Simulator..."
java -cp out spacefarm.SpaceFarmSimulator
