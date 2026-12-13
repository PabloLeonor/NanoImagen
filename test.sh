#!/bin/sh
# Compila el programa y las pruebas y las ejecuta. La prueba E2E necesita pantalla (en Linux sin escritorio: xvfb-run).
set -e
cd "$(dirname "$0")"
mkdir -p out-test /tmp/nano-test
javac -encoding UTF-8 -d out-test $(find src test -name '*.java' ! -name 'SuiteTest.java')   # SuiteTest es solo para Maven (necesita JUnit)
for t in Feat Feat2 Feat3 Feat4 TriTest PluginTest IndexTest FrameTest RotTest LauncherTest ResizeTest; do java -cp out-test nanoimagen.$t; done
java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -cp out-test nanoimagen.I18nTest
java -cp out-test nanoimagen.IoTest /tmp/nano-test
if [ -n "$DISPLAY" ]; then java -cp out-test nanoimagen.E2E /tmp/nano-test; else echo "(sin pantalla: se salta la prueba E2E)"; fi
