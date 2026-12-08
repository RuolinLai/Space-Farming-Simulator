#!/bin/bash
# Compile and run the simulation tests (no external libraries needed)
# Requirements: JDK 17 or higher

echo "=== Space Farm Simulator Tests ==="
rm -rf out-test
mkdir -p out-test
javac -encoding UTF-8 -d out-test $(find src test -name "*.java") || { echo "Build FAILED."; exit 1; }
java -Djava.awt.headless=true -cp out-test spacefarm.SimulationEngineTest
