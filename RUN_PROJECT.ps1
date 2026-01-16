# Скрипт для запуска проекта с правильной версией Java

Write-Host "=== Запуск проекта Review Collector ===" -ForegroundColor Cyan
Write-Host ""

# Установка Java 17
$env:JAVA_HOME = "C:\Program Files\Microsoft\jdk-17.0.17.10-hotspot"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"

Write-Host "[INFO] JAVA_HOME = $env:JAVA_HOME" -ForegroundColor Yellow
Write-Host ""

# Проверка версии Java
$javaVersion = java -version 2>&1 | Select-Object -First 1
Write-Host "Java version: $javaVersion" -ForegroundColor Yellow
Write-Host ""

if ($javaVersion -match "17") {
    Write-Host "[OK] Java 17 активна!" -ForegroundColor Green
    Write-Host ""
    Write-Host "=== Запуск Spring Boot приложения ===" -ForegroundColor Cyan
    Write-Host ""
    .\mvnw.cmd spring-boot:run
} else {
    Write-Host "[ERROR] Неверная версия Java! Требуется Java 17" -ForegroundColor Red
    Write-Host "Установите Java 17 и настройте JAVA_HOME" -ForegroundColor Yellow
}
