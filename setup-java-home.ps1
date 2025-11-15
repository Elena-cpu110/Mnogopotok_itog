# Quick setup of JAVA_HOME for current session
# Run this script before starting the project

$jdkPath = "C:\Program Files\JetBrains\PyCharm Community Edition 2023.1\jbr"

if (Test-Path "$jdkPath\bin\javac.exe") {
    $env:JAVA_HOME = $jdkPath
    Write-Host "[OK] JAVA_HOME set for current session: $env:JAVA_HOME" -ForegroundColor Green
    Write-Host "`nVerification:" -ForegroundColor Cyan
    java -version
    javac -version
    Write-Host "`n[OK] Ready! Now you can run: .\mvnw.cmd spring-boot:run" -ForegroundColor Green
} else {
    Write-Host "[ERROR] JDK not found at: $jdkPath" -ForegroundColor Red
    Write-Host "Install JDK 17+ from https://adoptium.net/" -ForegroundColor Yellow
}
