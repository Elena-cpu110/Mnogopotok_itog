# Простой скрипт для установки JAVA_HOME
# Запустите от имени администратора для постоянной установки

$jdkPath = "C:\Program Files\JetBrains\PyCharm Community Edition 2023.1\jbr"

if (Test-Path "$jdkPath\bin\javac.exe") {
    # Временная установка для текущей сессии
    $env:JAVA_HOME = $jdkPath
    Write-Host "[OK] JAVA_HOME установлен для текущей сессии: $env:JAVA_HOME" -ForegroundColor Green
    
    # Постоянная установка (требуются права администратора)
    Write-Host "`nУстановить JAVA_HOME постоянно? (требуются права администратора)" -ForegroundColor Yellow
    $setPermanent = Read-Host "Введите Y для постоянной установки"
    
    if ($setPermanent -eq "Y" -or $setPermanent -eq "y") {
        try {
            [System.Environment]::SetEnvironmentVariable("JAVA_HOME", $jdkPath, "Machine")
            Write-Host "[OK] JAVA_HOME установлен постоянно" -ForegroundColor Green
            Write-Host "[INFO] Перезапустите терминал для применения изменений" -ForegroundColor Yellow
        } catch {
            Write-Host "[ERROR] Не удалось установить. Запустите скрипт от имени администратора." -ForegroundColor Red
        }
    }
    
    Write-Host "`nПроверка:" -ForegroundColor Cyan
    java -version
    javac -version
    
    Write-Host "`n[OK] Готово! Теперь можно запускать: .\mvnw.cmd spring-boot:run" -ForegroundColor Green
} else {
    Write-Host "[ERROR] JDK не найден по пути: $jdkPath" -ForegroundColor Red
    Write-Host "Установите JDK 17+ с https://adoptium.net/" -ForegroundColor Yellow
}

