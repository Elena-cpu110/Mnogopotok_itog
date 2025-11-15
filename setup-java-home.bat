@echo off
REM Quick setup of JAVA_HOME for current session
REM Run this script before starting the project

set "JAVA_HOME=C:\Program Files\JetBrains\PyCharm Community Edition 2023.1\jbr"

if exist "%JAVA_HOME%\bin\javac.exe" (
    echo [OK] JAVA_HOME set for current session: %JAVA_HOME%
    echo.
    echo Verification:
    java -version
    javac -version
    echo.
    echo [OK] Ready! Now you can run: mvnw.cmd spring-boot:run
) else (
    echo [ERROR] JDK not found at: %JAVA_HOME%
    echo Install JDK 17+ from https://adoptium.net/
)

