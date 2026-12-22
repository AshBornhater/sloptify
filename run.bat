@echo off
setlocal
if not exist bin mkdir bin

echo Compiling Sloptify Music Player...
dir /s /b src\*.java > sources.txt
javac -encoding UTF-8 -cp "lib\*" -d bin @sources.txt
del sources.txt

if %errorlevel% neq 0 (
    echo Build failed!
    exit /b %errorlevel%
)

echo Launching Sloptify Music Player...
java -cp "bin;lib\*" sloptify.Main
