@echo off
setlocal
cd /d "%~dp0"

rem ============================================================
rem  IS 1476 - D4 automated test suite - one command: run_tests.bat
rem  Needs a JDK 17+ (javac). Downloads the JUnit jar once if missing.
rem ============================================================

set JAR=junit-platform-console-standalone.jar
set JUNIT_URL=https://repo1.maven.org/maven2/org/junit/platform/junit-platform-console-standalone/1.10.2/junit-platform-console-standalone-1.10.2.jar

echo === IS 1476 automated test suite ===

where javac >nul 2>nul
if errorlevel 1 (
    echo ERROR: javac was not found. Install a JDK 17 or later and try again.
    exit /b 1
)

if not exist "%JAR%" (
    echo Downloading JUnit console launcher, needs internet once...
    powershell -NoProfile -Command "Invoke-WebRequest -Uri '%JUNIT_URL%' -OutFile '%JAR%'"
    if not exist "%JAR%" (
        echo ERROR: could not download the JUnit jar. Put %JAR% in this folder and run again.
        exit /b 1
    )
)

rem Clean build so the results are repeatable
if exist out rmdir /s /q out
if exist out-tests rmdir /s /q out-tests
if exist reports rmdir /s /q reports
mkdir out
mkdir out-tests

echo.
echo [1/3] Compiling the application...
javac -d out src\registration\*.java
if errorlevel 1 (
    echo ERROR: the application did not compile.
    exit /b 1
)

echo [2/3] Compiling the tests...
javac -cp "out;%JAR%" -d out-tests tests\R1_R6_Tests.java tests\R2_Tests.java tests\R4_Tests.java tests\E2E_Tests.java tests\RegistrationRulesTest.java
if errorlevel 1 (
    echo ERROR: the tests did not compile.
    exit /b 1
)

echo [3/3] Running the tests...
echo.
java -jar "%JAR%" execute -cp "out;out-tests" --scan-class-path out-tests --reports-dir=reports
set RESULT=%errorlevel%

echo.
if "%RESULT%"=="0" (
    echo All tests passed.
) else (
    echo Some tests failed. This is expected: the application contains defects, see the defect log D5.
)
echo XML reports saved in the reports folder.
exit /b 0