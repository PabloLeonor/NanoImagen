@echo off
rem Genera dist\NanoImagen.jar (ejecutable: java -jar NanoImagen.jar; Java 11 o superior). Junto al .jar deja plugins, LICENSE, NOTICE y avisos de terceros.
cd /d "%~dp0\.."
if exist dist rmdir /s /q dist
if exist build-jar rmdir /s /q build-jar
mkdir dist
mkdir build-jar\META-INF
dir /s /b src\*.java > build-jar\sources.txt
javac --release 11 -encoding UTF-8 -d build-jar @build-jar\sources.txt || exit /b 1
rem el lanzador se compila para Java 8: si el Java es viejo, avisa en vez de fallar con un error tecnico
javac --release 8 -encoding UTF-8 -d build-jar src\nanoimagen\Launcher.java 2>nul
del build-jar\sources.txt
copy LICENSE build-jar\META-INF\ >nul
copy NOTICE build-jar\META-INF\ >nul
copy THIRD-PARTY-NOTICES.txt build-jar\META-INF\ >nul
jar --create --file dist\NanoImagen.jar --main-class nanoimagen.Launcher -C build-jar . || exit /b 1
xcopy /e /i /q plugins dist\plugins >nul
copy LICENSE dist\ >nul
copy NOTICE dist\ >nul
copy THIRD-PARTY-NOTICES.txt dist\ >nul
copy README.md dist\ >nul
copy README.en.md dist\ >nul
copy CHANGELOG.md dist\ >nul
xcopy /e /i /q docs dist\docs >nul
rmdir /s /q build-jar
echo Listo: dist\NanoImagen.jar
