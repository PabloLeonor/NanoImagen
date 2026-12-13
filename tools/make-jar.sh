#!/bin/sh
# Genera dist/NanoImagen.jar (ejecutable: java -jar NanoImagen.jar; funciona con Java 11 o superior).
# Junto al .jar deja plugins/, LICENSE, NOTICE y avisos de terceros. Hace falta un JDK 11 o superior para compilar.
set -e
cd "$(dirname "$0")/.."
rm -rf dist build-jar
mkdir -p dist build-jar/META-INF
javac --release 11 -encoding UTF-8 -d build-jar $(find src -name '*.java')
# el lanzador se compila para Java 8: si el Java es viejo, avisa en vez de fallar con un error técnico
javac --release 8 -encoding UTF-8 -d build-jar src/nanoimagen/Launcher.java 2>&1 | grep -v "^warning\|^Note\|^1 warning\|bootstrap\|source value\|target value\|To suppress" || true
cp LICENSE NOTICE THIRD-PARTY-NOTICES.txt build-jar/META-INF/
jar --create --file dist/NanoImagen.jar --main-class nanoimagen.Launcher -C build-jar .
cp -r plugins dist/plugins
cp LICENSE NOTICE THIRD-PARTY-NOTICES.txt README.md README.en.md CHANGELOG.md dist/
cp -r docs dist/docs
rm -rf build-jar
echo "Listo: dist/NanoImagen.jar"
