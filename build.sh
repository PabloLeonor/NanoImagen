#!/bin/sh
# Compila y ejecuta Nano imagen (Java 11 o superior).
set -e
cd "$(dirname "$0")"
mkdir -p out
javac -encoding UTF-8 -d out $(find src -name '*.java')
java -cp out nanoimagen.App
