# Исправление проблемы с зависимостью OpenTelemetry

## Проблема
```
[ERROR] Could not find artifact io.opentelemetry:opentelemetry-semconv:jar:1.32.0-alpha
```

## Решение

Проблемная зависимость `opentelemetry-semconv:1.32.0-alpha` была удалена из `pom.xml`, так как она недоступна в Maven Central.

Вместо использования `ResourceAttributes` из этой библиотеки, теперь используются строковые константы напрямую:

**Было:**
```java
import io.opentelemetry.semconv.ResourceAttributes;

ResourceAttributes.SERVICE_NAME, serviceName
```

**Стало:**
```java
Attributes.stringKey("service.name"), serviceName
```

## Проверка

После исправления попробуйте снова запустить:

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-25"
.\mvnw.cmd clean compile
```

Если компиляция прошла успешно, запустите приложение:

```powershell
.\mvnw.cmd spring-boot:run
```

## Альтернативное решение (если проблема останется)

Если все еще есть проблемы с зависимостями OpenTelemetry, можно временно отключить OpenTelemetry, закомментировав соответствующие зависимости в `pom.xml` и класс `OpenTelemetryConfig`.
