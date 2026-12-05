@echo off
setlocal
cd /d "%~dp0"
rem Run from the PROJECT folder (the one with out\ and the junit jar).
set JAR=junit-platform-console-standalone.jar
if not exist out (echo ERROR: run run_tests.bat first so out\ exists & exit /b 1)
if not exist evidence\ai mkdir evidence\ai
if exist out-ai rmdir /s /q out-ai
mkdir out-ai
javac -cp "out;%JAR%" -d out-ai evidence\ai\MeetingTimeConflictTest.java > evidence\ai\ai_compile.txt 2>&1
if errorlevel 1 (echo Compile failed, see evidence\ai\ai_compile.txt & type evidence\ai\ai_compile.txt & exit /b 1)
java -Duser.language=en -Duser.country=US -jar "%JAR%" execute --disable-ansi-colors -cp "out;out-ai" -c MeetingTimeConflictTest > evidence\ai\ai_run.txt 2>&1
echo Done. Results saved in evidence\ai\ai_run.txt
exit /b 0