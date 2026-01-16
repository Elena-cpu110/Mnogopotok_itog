# Парсер отзывов - Многопоточное веб-приложение

Полностью функциональное многопоточное веб-приложение для сбора и обработки отзывов пользователей с маркетплейсов и специализированных форумов. Демонстрирует современные практики конкурентного программирования.

## Требования

- **JDK 17** (обязательно! Проект не будет компилироваться с Java 25+ из-за проблем совместимости)
- Доступ в интернет (для вызова публичных API)
- Maven (встроен в проект через `mvnw`)

> **Важно:** 
> - Проект настроен на Java 17 и **требует именно Java 17**
> - Java 25 вызывает ошибки компиляции: `ExceptionInInitializerError: com.sun.tools.javac.code.TypeTag :: UNKNOWN`
> - Если у вас установлена Java 25, установите Java 17: `winget install Microsoft.OpenJDK.17`
> - После установки Java 17 настройте `JAVA_HOME`: `$env:JAVA_HOME = "C:\Program Files\Microsoft\jdk-17.x.x"`
> - Проект использует Lombok для генерации геттеров, сеттеров и билдеров - annotation processing настроен автоматически

## Быстрый запуск (без дополнительных настроек)

### Шаг 1: Запуск приложения

Откройте терминал в корне проекта и выполните:

**Windows (PowerShell или CMD):**
```powershell
.\mvnw.cmd spring-boot:run
```

**Linux/Mac:**
```bash
./mvnw spring-boot:run
```

Приложение автоматически:
- Запустит встроенную базу данных H2
- Настроит все пулы потоков
- Поднимет REST API на `http://localhost:8080`
- Включит планировщик задач

**Дополнительная настройка не требуется!**

> **Примечание:** Если появится ошибка о JAVA_HOME, установите переменную окружения:
> ```powershell
> $env:JAVA_HOME = "путь_к_вашему_JDK"
> ```

---

## Последовательность действий для проверки

### Шаг 1: Запустить проект

Выполните команду запуска (см. выше). Дождитесь сообщения:
```
Started FinApplication in X.XXX seconds
```

### Шаг 2: Отправить POST-запрос на парсинг отзывов

**Полный URL:** `http://localhost:8080/api/v1/jobs`

**Метод:** `POST`

**Headers:**
```
Content-Type: application/json
```

**Тело запроса (JSON):**
```json
{
  "sourceUrl": "https://dummyjson.com/products/1"
}
```

**Примеры выполнения запроса:**

**1. Используя curl (Windows PowerShell):**
```powershell
curl.exe -X POST http://localhost:8080/api/v1/jobs -H "Content-Type: application/json" -d '{\"sourceUrl\": \"https://dummyjson.com/products/1\"}'
```

**2. Используя curl (Linux/Mac):**
```bash
curl -X POST http://localhost:8080/api/v1/jobs \
  -H "Content-Type: application/json" \
  -d '{"sourceUrl": "https://dummyjson.com/products/1"}'
```

**3. Используя Postman или другой HTTP-клиент:**
- URL: `http://localhost:8080/api/v1/jobs`
- Method: `POST`
- Headers: `Content-Type: application/json`
- Body (raw JSON): 
  ```json
  {
    "sourceUrl": "https://dummyjson.com/products/1"
  }
  ```

**Ожидаемый ответ:**
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "sourceUrl": "https://dummyjson.com/products/1",
  "status": "QUEUED",
  "message": null,
  "createdAt": "2025-01-15T10:00:00Z",
  "updatedAt": "2025-01-15T10:00:00Z"
}
```

Сохраните значение `id` из ответа для проверки статуса задачи.

### Шаг 3: Проверить статус задачи (опционально)

**Полный URL:** `http://localhost:8080/api/v1/jobs/{id}`

Замените `{id}` на идентификатор из предыдущего ответа.

**Пример:**
```
GET http://localhost:8080/api/v1/jobs/550e8400-e29b-41d4-a716-446655440000
```

**Статусы задачи:**
- `QUEUED` - задача в очереди
- `RUNNING` - задача выполняется
- `COMPLETED` - задача завершена успешно
- `FAILED` - задача завершена с ошибкой

### Шаг 4: Получить собранные отзывы

**Полный URL:** `http://localhost:8080/api/v1/answer`

**Метод:** `GET`

**Параметры запроса (query parameters, все опциональны):**
- `marketplace` - фильтр по маркетплейсу (например: `DummyJSON Marketplace`)
- `sortBy` - поле для сортировки: `rating`, `author`, `reviewDate`, `collectedAt` (по умолчанию: `collectedAt`)
- `direction` - направление сортировки: `asc` или `desc` (по умолчанию: `desc`)
- `page` - номер страницы (по умолчанию: `0`)
- `size` - размер страницы (по умолчанию: `20`, максимум: `100`)

**Примеры запросов:**

1. **Базовый запрос (все отзывы):**
   ```
   GET http://localhost:8080/api/v1/answer
   ```

2. **С сортировкой по рейтингу:**
   ```
   GET http://localhost:8080/api/v1/answer?sortBy=rating&direction=desc&size=10
   ```

3. **С фильтром по маркетплейсу:**
   ```
   GET http://localhost:8080/api/v1/answer?marketplace=DummyJSON Marketplace
   ```

4. **С пагинацией:**
   ```
   GET http://localhost:8080/api/v1/answer?page=0&size=5
   ```

**Пример ответа:**
```json
[
  {
    "id": "550e8400-e29b-41d4-a716-446655440001",
    "sourceUrl": "https://dummyjson.com/products/1",
    "marketplace": "DummyJSON Marketplace",
    "author": "John Doe",
    "rating": 5,
    "content": "Great product!",
    "reviewDate": "2024-01-15",
    "collectedAt": "2025-01-15T10:05:00Z",
    "sentiment": "POSITIVE",
    "tags": ["dummyjson-marketplace"]
  }
]
```

### Шаг 5: Альтернативные источники данных

Вы можете использовать другие источники, просто изменив `sourceUrl` в POST-запросе:

1. **DummyJSON Comments (использует RestTemplate):**
   ```json
   {
     "sourceUrl": "https://dummyjson.com/comments/post/5"
   }
   ```

2. **JSONPlaceholder (использует WebClient/WebFlux):**
   ```json
   {
     "sourceUrl": "https://jsonplaceholder.typicode.com/posts/3"
   }
   ```

---

## Дополнительные возможности

### H2 Console (просмотр базы данных)

После запуска приложения доступна консоль H2:

- **URL:** `http://localhost:8080/h2`
- **JDBC URL:** `jdbc:h2:mem:reviewsdb`
- **Username:** `sa`
- **Password:** (оставьте пустым)

### Проверка логов

В консоли приложения отображаются логи выполнения задач:
- Создание задач
- Статус парсинга
- Количество собранных отзывов
- Ошибки (если есть)

---

## Реализованные требования по многопоточности

✅ **Кастомный ExecutorService** - `collectorExecutor` для параллельной обработки задач парсинга

✅ **ForkJoinPool** - используется для параллельной обработки данных через `parallelStream()` в методе получения результатов

✅ **@Scheduled** - аннотация используется в `ReviewRefreshScheduler` для периодического обновления данных

✅ **ScheduledExecutorService** - кастомный планировщик для обработки очереди задач

✅ **H2 база данных** - встроенная БД с автоматической инициализацией схемы через JPA

✅ **REST API эндпоинты:**
   - `POST /api/v1/jobs` - запуск задачи парсинга
   - `GET /api/v1/jobs/{id}` - проверка статуса задачи
   - `GET /api/v1/answer` - получение результатов с пагинацией и сортировкой

✅ **parallelStream API** - используется для параллельной фильтрации, сортировки и обработки отзывов из H2

✅ **Межсервисное взаимодействие:**
   - **WebFlux (WebClient)** - `JsonPlaceholderCommentParser`
   - **RestTemplate** - `DummyJsonCommentParser`
   - **FeignClient** - `DummyJsonFeignClient` в `DummyJsonProductParser`

✅ **Потокобезопасные структуры данных:**
   - `LinkedBlockingQueue<UUID>` - очередь задач
   - `AtomicBoolean` - флаг запуска планировщика
   - `AtomicReference<String>` - последний запланированный источник

---

## Архитектура

- **Парсеры** - реализуют интерфейс `ReviewParser`, каждый поддерживает свой тип источника
- **Сервис сбора** - `ReviewCollectorService` управляет очередью задач и их выполнением
- **Планировщик** - `ReviewRefreshScheduler` периодически обновляет данные
- **Контроллер** - `ReviewController` предоставляет REST API
- **База данных** - H2 с JPA для хранения отзывов и задач

---

## Завершение работы

Для остановки приложения нажмите `Ctrl+C` в терминале, где запущен сервис.

