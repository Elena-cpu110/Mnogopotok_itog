# Настройка OpenTelemetry и Jaeger

## Обзор

Этот документ описывает настройку распределенного трейсинга с использованием OpenTelemetry и Jaeger для приложения парсинга отзывов.

## Установка Jaeger

### Использование Docker (рекомендуется)

```bash
docker run -d --name jaeger \
  -e COLLECTOR_ZIPKIN_HOST_PORT=:9411 \
  -p 5775:5775/udp \
  -p 6831:6831/udp \
  -p 6832:6832/udp \
  -p 5778:5778 \
  -p 16686:16686 \
  -p 14250:14250 \
  -p 14268:14268 \
  -p 14269:14269 \
  -p 9411:9411 \
  jaegertracing/all-in-one:latest
```

### Использование Docker Compose

Создайте файл `docker-compose.yml`:

```yaml
version: '3.8'
services:
  jaeger:
    image: jaegertracing/all-in-one:latest
    ports:
      - "5775:5775/udp"
      - "6831:6831/udp"
      - "6832:6832/udp"
      - "5778:5778"
      - "16686:16686"
      - "14250:14250"
      - "14268:14268"
      - "14269:14269"
      - "9411:9411"
    environment:
      - COLLECTOR_ZIPKIN_HOST_PORT=:9411
```

Запустите:
```bash
docker-compose up -d
```

## Конфигурация приложения

### application.properties

Убедитесь, что в `application.properties` настроен endpoint Jaeger:

```properties
opentelemetry.jaeger.endpoint=http://localhost:14250
```

### Проверка работы

1. Запустите приложение
2. Выполните несколько запросов на парсинг отзывов
3. Откройте Jaeger UI: http://localhost:16686
4. Выберите сервис `review-collector` и нажмите "Find Traces"

## Структура трейсов

Приложение создает следующие spans:

1. **parsing.find.parser** - поиск подходящего парсера для источника
2. **parsing.parse.data** - парсинг данных из источника
3. **parsing.process.tags** - обработка тегов для отзывов
4. **parsing.find.existing** - поиск существующих отзывов в БД
5. **parsing.delete.existing** - удаление существующих отзывов
6. **parsing.save.reviews** - сохранение новых отзывов в БД

## Просмотр трейсов в Jaeger

### Основные функции

1. **Service Selection**: Выберите сервис `review-collector`
2. **Operation Selection**: Выберите операцию (например, `parsing.parse.data`)
3. **Time Range**: Выберите временной диапазон
4. **Tags**: Фильтрация по тегам (например, `source.url`, `error`)

### Анализ производительности

1. Откройте конкретный trace
2. Изучите временную диаграмму выполнения
3. Найдите узкие места (долгие spans)
4. Проверьте ошибки (красные spans)

### Примеры запросов

1. **Все трейсы с ошибками:**
   - Service: `review-collector`
   - Tags: `error=true`

2. **Трейсы для конкретного источника:**
   - Service: `review-collector`
   - Tags: `source.url=https://dummyjson.com/products/1`

3. **Медленные операции:**
   - Service: `review-collector`
   - Min Duration: установите минимальное время (например, 1s)

## Интеграция с метриками

Трейсы автоматически связаны с метриками Micrometer:

- Время выполнения каждого этапа записывается в spans
- Ошибки записываются в spans с атрибутом `error=true`
- Метрики доступны через `/actuator/prometheus`

## Отладка

### Проверка подключения к Jaeger

```bash
# Проверьте, что Jaeger запущен
docker ps | grep jaeger

# Проверьте логи приложения на наличие ошибок подключения
```

### Проблемы с подключением

Если трейсы не появляются в Jaeger:

1. Проверьте, что endpoint правильный в `application.properties`
2. Убедитесь, что Jaeger запущен и доступен
3. Проверьте логи приложения на ошибки
4. Убедитесь, что порт 14250 открыт

### Логирование трейсов

Для отладки можно включить логирование трейсов:

```properties
logging.level.io.opentelemetry=DEBUG
```

## Производительность

OpenTelemetry использует batch processing для отправки spans, что минимизирует влияние на производительность приложения.

Настройки batch processing можно изменить в `OpenTelemetryConfig.java`:

```java
BatchSpanProcessor.builder(spanExporter)
    .setMaxExportBatchSize(512)
    .setExportTimeout(Duration.ofSeconds(30))
    .setScheduleDelay(Duration.ofSeconds(5))
    .build()
```

## Дополнительные ресурсы

- [OpenTelemetry Documentation](https://opentelemetry.io/docs/)
- [Jaeger Documentation](https://www.jaegertracing.io/docs/)
- [Spring Boot OpenTelemetry](https://docs.spring.io/spring-boot/docs/current/reference/html/actuator.html#actuator.micrometer-tracing)
