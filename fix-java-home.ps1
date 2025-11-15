# Скрипт для исправления JAVA_HOME
Write-Host "=== Исправление JAVA_HOME ===" -ForegroundColor Cyan

# Поиск всех возможных JDK
$jdkPaths = @()

# Метод 1: Через javac
try {
    $javacPath = (Get-Command javac -ErrorAction Stop).Source
    Write-Host "[INFO] javac найден: $javacPath" -ForegroundColor Yellow
    
    # Пробуем найти реальный путь
    $realPath = $javacPath
    $maxDepth = 10
    $depth = 0
    
    while ($depth -lt $maxDepth) {
        $parent = Split-Path $realPath
        if ($parent -eq $realPath -or [string]::IsNullOrEmpty($parent)) {
            break
        }
        
        # Проверяем, является ли это JDK (есть bin и lib)
        if ((Test-Path "$parent\bin\javac.exe") -and (Test-Path "$parent\lib")) {
            $jdkPaths += $parent
            Write-Host "[OK] Найден JDK через javac: $parent" -ForegroundColor Green
            break
        }
        
        $realPath = $parent
        $depth++
    }
} catch {
    Write-Host "[WARN] javac не найден в PATH" -ForegroundColor Yellow
}

# Метод 2: Поиск в стандартных местах
$searchPaths = @(
    "C:\Program Files\Java",
    "C:\Program Files\Eclipse Adoptium",
    "C:\Program Files\Microsoft",
    "C:\Program Files\JetBrains",
    "C:\Program Files (x86)\Java",
    "$env:LOCALAPPDATA\Programs\Eclipse Adoptium"
)

foreach ($basePath in $searchPaths) {
    if (Test-Path $basePath) {
        $jdkDirs = Get-ChildItem -Path $basePath -Directory -ErrorAction SilentlyContinue | 
                   Where-Object { 
                       (Test-Path "$($_.FullName)\bin\javac.exe") -and 
                       (Test-Path "$($_.FullName)\lib")
                   }
        foreach ($jdk in $jdkDirs) {
            if ($jdkPaths -notcontains $jdk.FullName) {
                $jdkPaths += $jdk.FullName
                Write-Host "[OK] Найден JDK: $($jdk.FullName)" -ForegroundColor Green
            }
        }
    }
}

# Выбор лучшего JDK (предпочтение версии 17+)
$selectedJDK = $null
$bestVersion = 0

foreach ($jdkPath in $jdkPaths) {
    try {
        $javaExe = Join-Path $jdkPath "bin\java.exe"
        if (Test-Path $javaExe) {
            $versionOutput = & $javaExe -version 2>&1 | Out-String
            if ($versionOutput -match '"(\d+)\.') {
                $version = [int]$matches[1]
                if ($version -ge 17 -and $version -gt $bestVersion) {
                    $bestVersion = $version
                    $selectedJDK = $jdkPath
                } elseif ($version -gt $bestVersion -and $bestVersion -lt 17) {
                    $bestVersion = $version
                    $selectedJDK = $jdkPath
                }
            }
        }
    } catch {
        # Игнорируем ошибки
    }
}

if ($selectedJDK) {
    Write-Host "`n[OK] Выбран JDK: $selectedJDK (версия $bestVersion)" -ForegroundColor Green
    
    # Установка для текущей сессии
    $env:JAVA_HOME = $selectedJDK
    Write-Host "[OK] JAVA_HOME установлен для текущей сессии: $env:JAVA_HOME" -ForegroundColor Green
    
    # Проверка
    Write-Host "`n=== Проверка ===" -ForegroundColor Cyan
    Write-Host "JAVA_HOME = $env:JAVA_HOME"
    Write-Host "Java version:"
    java -version
    Write-Host "`nJDK version:"
    javac -version
    
    # Предложение постоянной установки
    Write-Host "`n=== Установка постоянно ===" -ForegroundColor Cyan
    Write-Host "Установить JAVA_HOME постоянно? (требуются права администратора)" -ForegroundColor Yellow
    $setPermanent = Read-Host "Введите Y для постоянной установки, или N для только текущей сессии"
    
    if ($setPermanent -eq "Y" -or $setPermanent -eq "y") {
        try {
            [System.Environment]::SetEnvironmentVariable("JAVA_HOME", $selectedJDK, "Machine")
            Write-Host "[OK] JAVA_HOME установлен постоянно" -ForegroundColor Green
            Write-Host "[INFO] Перезапустите терминал для применения изменений" -ForegroundColor Yellow
        } catch {
            Write-Host "[ERROR] Не удалось установить JAVA_HOME постоянно. Запустите скрипт от имени администратора." -ForegroundColor Red
            Write-Host "[INFO] JAVA_HOME установлен только для текущей сессии" -ForegroundColor Yellow
        }
    }
    
    Write-Host "`n[OK] Настройка завершена! Теперь можно запускать: mvnw.cmd spring-boot:run" -ForegroundColor Green
    
} else {
    Write-Host "[ERROR] Не удалось найти подходящий JDK" -ForegroundColor Red
    Write-Host "Установите JDK 17+ вручную:" -ForegroundColor Yellow
    Write-Host "1. Скачайте с https://adoptium.net/" -ForegroundColor Yellow
    Write-Host "2. Или используйте: winget install Microsoft.OpenJDK.17" -ForegroundColor Yellow
}

