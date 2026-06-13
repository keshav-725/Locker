#!/usr/bin/env bash
# Compile and run without Maven (plain JDK).
set -e
SRC=$(find src -name "*.java")
mkdir -p out
javac -d out $SRC
echo "=== Compiled. Running ==="
java -cp out com.amazon.locker.Application
