# Скрипт для автоматической настройки JAVA_HOME
Write-Host "=== Настройка JAVA_HOME ===" -ForegroundColor Cyan

# Проверка наличия javac
try {
    $javacPath = (Get-Command javac).Source
    Write-Host "[OK] javac найден: $javacPath" -ForegroundColor Green
    
    # Получаем реальный путь к JDK
    $jdkPath = $null
    
    # Метод 1: Если это символическая ссылка
    try {
        $link = Get-Item $javacPath -ErrorAction SilentlyContinue
        if ($link.LinkType -eq 'SymbolicLink' -or $link.Target) {
            $target = if ($link.Target) { $link.Target } else { $link | Select-Object -ExpandProperty Target }
            if ($target) {
                $jdkPath = Split-Path (Split-Path $target)
                Write-Host "[INFO] Найден через символическую ссылку: $jdkPath" -ForegroundColor Yellow
            }
        }
    } catch {
        # Игнорируем ошибки
    }
    
    # Метод 2: Просто поднимаемся на два уровня вверх от javac
    if (-not $jdkPath -or -not (Test-Path "$jdkPath\bin\javac.exe")) {
        $jdkPath = Split-Path (Split-Path $javacPath)
        Write-Host "[INFO] Найден через путь к javac: $jdkPath" -ForegroundColor Yellow
    }
    
    # Метод 3: Поиск в стандартных местах
    if (-not $jdkPath -or -not (Test-Path "$jdkPath\bin\javac.exe")) {
        $possiblePaths = @(
            "C:\Program Files\Java\jdk-25",
            "C:\Program Files\Java\jdk-21",
            "C:\Program Files\Java\jdk-17",
            "C:\Program Files\Eclipse Adoptium\jdk-25*",
            "C:\Program Files\Eclipse Adoptium\jdk-21*",
            "C:\Program Files\Eclipse Adoptium\jdk-17*",
            "C:\Program Files\Microsoft\jdk-25*",
            "C:\Program Files\Microsoft\jdk-21*",
            "C:\Program Files\Microsoft\jdk-17*"
        )
        
        foreach ($pattern in $possiblePaths) {
            $paths = Get-ChildItem -Path (Split-Path $pattern) -Filter (Split-Path -Leaf $pattern) -Directory -ErrorAction SilentlyContinue
            foreach ($path in $paths) {
                if (Test-Path "$($path.FullName)\bin\javac.exe") {
                    $jdkPath = $path.FullName
                    Write-Host "[INFO] Найден в стандартном месте: $jdkPath" -ForegroundColor Yellow
                    break
                }
            }
            if ($jdkPath) { break }
        }
    }
    
    # Проверка найденного пути
    if ($jdkPath -and (Test-Path "$jdkPath\bin\javac.exe")) {
        Write-Host "`n[OK] JDK найден: $jdkPath" -ForegroundColor Green
        
        # Установка JAVA_HOME для текущей сессии
        $env:JAVA_HOME = $jdkPath
        Write-Host "[OK] JAVA_HOME установлен для текущей сессии: $env:JAVA_HOME" -ForegroundColor Green
        
        # Предложение постоянной установки
        Write-Host "`nУстановить JAVA_HOME постоянно? (требуются права администратора)" -ForegroundColor Yellow
        $setPermanent = Read-Host "Введите Y для постоянной установки, или N для только текущей сессии"
        
        if ($setPermanent -eq "Y" -or $setPermanent -eq "y") {
            try {
                [System.Environment]::SetEnvironmentVariable("JAVA_HOME", $jdkPath, "Machine")
                Write-Host "[OK] JAVA_HOME установлен постоянно" -ForegroundColor Green
                Write-Host "[INFO] Перезапустите терминал для применения изменений" -ForegroundColor Yellow
            } catch {
                Write-Host "[ERROR] Не удалось установить JAVA_HOME постоянно. Запустите скрипт от имени администратора." -ForegroundColor Red
                Write-Host "[INFO] JAVA_HOME установлен только для текущей сессии" -ForegroundColor Yellow
            }
        }
        
        # Проверка
        Write-Host "`n=== Проверка ===" -ForegroundColor Cyan
        Write-Host "JAVA_HOME = $env:JAVA_HOME"
        Write-Host "Java version:"
        java -version
        Write-Host "`nJDK version:"
        javac -version
        
        Write-Host "`n[OK] Настройка завершена! Теперь можно запускать: mvnw.cmd spring-boot:run" -ForegroundColor Green
        
    } else {
        Write-Host "[ERROR] Не удалось найти JDK. Установите JDK 17+ вручную." -ForegroundColor Red
        Write-Host "Скачайте с: https://adoptium.net/" -ForegroundColor Yellow
    }
    
} catch {
    Write-Host "[ERROR] javac не найден. Установите JDK 17+." -ForegroundColor Red
    Write-Host "Скачайте с: https://adoptium.net/" -ForegroundColor Yellow
}

