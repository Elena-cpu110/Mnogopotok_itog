# Review Collector Service

Полностью функциональный многопоточный (конкурентный) сервис для сбора пользовательских отзывов с публичных источников. Приложение демонстрирует работу с несколькими подходами к сетевому взаимодействию (Spring WebFlux `WebClient`, `RestTemplate`, `FeignClient`), хранит результаты в встроенной БД H2, использует кастомные пуллы потоков, `ScheduledExecutorService` и `parallelStream()` для обработки данных.

## Быстрый старт

### ⚠️ Важно: Настройка JAVA_HOME

**Если при запуске появляется ошибка "JAVA_HOME environment variable is not defined correctly":**

**Вариант 1: Прямая команда (рекомендуется)**
```powershell
$env:JAVA_HOME = "C:\Program Files\JetBrains\PyCharm Community Edition 2023.1\jbr"
```

**Вариант 2: Использование .bat файла (если PowerShell блокирует скрипты)**
```cmd
setup-java-home.bat
```

**Вариант 3: PowerShell скрипт (если разрешена политика выполнения)**
```powershell
.\setup-java-home.ps1
```

**Если PowerShell блокирует выполнение скриптов**, используйте **Вариант 1** (прямую команду) или **Вариант 2** (.bat файл).

**Важно:** Эта команда должна выполняться в каждом новом терминале перед запуском проекта.

---

1. Убедитесь, что у вас установлен JDK 17+ и открыт доступ в интернет (для вызова публичных API).

2. В корне проекта выполните:

   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

4. Приложение запустится на `http://localhost:8080`. Все необходимые зависимости (H2, пулы потоков, планировщики) поднимаются автоматически, дополнительная конфигурация не требуется.

## Последовательность проверки

1. **Запуск сервиса**
   - Команда: `mvnw.cmd spring-boot:run`

2. **Поставить задачу на парсинг**
   
   Выполните POST-запрос на полный URL:
   
   **URL:** `http://localhost:8080/api/v1/jobs`
   
   **Метод:** `POST`
   
   **Headers:** `Content-Type: application/json`
   
   **Тело запроса (JSON):**
   
   ```json
   {
     "sourceUrl": "https://dummyjson.com/products/1"
   }
   ```
   
   **Пример с использованием curl:**
   ```bash
   curl -X POST http://localhost:8080/api/v1/jobs \
     -H "Content-Type: application/json" \
     -d "{\"sourceUrl\": \"https://dummyjson.com/products/1\"}"
   ```
   
   **Пример ответа:**
   ```json
   {
     "id": "550e8400-e29b-41d4-a716-446655440000",
     "sourceUrl": "https://dummyjson.com/products/1",
     "status": "QUEUED",
     "message": null,
     "createdAt": "2025-11-12T10:00:00Z",
     "updatedAt": "2025-11-12T10:00:00Z"
   }
   ```
   
   В ответе вернётся идентификатор задачи (`id`) и статус `QUEUED`. Сохраните `id` для проверки статуса.

3. **Проверить статус задачи**
   - `GET http://localhost:8080/api/v1/jobs/{id}`
   - Статусы: `QUEUED`, `RUNNING`, `COMPLETED`, `FAILED`.

4. **Получить собранные отзывы**
   
   Выполните GET-запрос на эндпоинт получения результатов:
   
   **URL:** `http://localhost:8080/api/v1/answer`
   
   **Метод:** `GET`
   
   **Параметры запроса (query parameters):**
     - `marketplace` (опционально) — фильтр по маркетплейсу;
     - `sortBy` (по умолчанию `collectedAt`, доступны: `rating`, `author`, `reviewDate`, `collectedAt`);
     - `direction` (`asc`/`desc`, по умолчанию `desc`);
     - `page` (по умолчанию `0`) — номер страницы;
     - `size` (по умолчанию `20`, максимум `100`) — размер страницы.
   
   **Примеры запросов:**
   
   - Базовый запрос: `GET http://localhost:8080/api/v1/answer`
   - С сортировкой: `GET http://localhost:8080/api/v1/answer?sortBy=rating&direction=desc&size=5`
   - С фильтром: `GET http://localhost:8080/api/v1/answer?marketplace=DummyJSON Marketplace&sortBy=reviewDate`
   - С пагинацией: `GET http://localhost:8080/api/v1/answer?page=0&size=10`
   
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
       "collectedAt": "2025-11-12T10:05:00Z",
       "sentiment": "POSITIVE",
       "tags": ["dummyjson-marketplace"]
     }
   ]
   ```

5. **Альтернативные источники**
   - `https://dummyjson.com/comments/post/5` — парсер на основе `RestTemplate`.
   - `https://jsonplaceholder.typicode.com/posts/3` — парсер на основе `WebClient`.

   Достаточно заменить `sourceUrl` в POST-запросе.

6. **H2 Console (опционально)**
   - `http://localhost:8080/h2`
   - JDBC URL: `jdbc:h2:mem:reviewsdb`

## Реализованные требования

- **Многопоточность и конкурентность**
  - Кастомный `ExecutorService` (`collectorExecutor`) для параллельных задач.
  - `ScheduledExecutorService` и `@Scheduled`-задача для фонового обновления источников.
  - Потокобезопасные коллекции (`LinkedBlockingQueue`, `AtomicBoolean`, `AtomicReference`).
  - Параллельная обработка данных (`parallelStream` + кастомный `ForkJoinPool`).

- **Парсеры и сетевое взаимодействие**
  - `FeignClient` (`DummyJsonFeignClient`) — получение отзывов о товарах.
  - `RestTemplate` — сбор комментариев как отзывов.
  - `WebClient` (WebFlux) — реактивный запрос к JSONPlaceholder.
  - HTML/JSON разбираются через регулярный доступ и эндпоинты DummyJSON / JSONPlaceholder.

- **Хранение данных**
  - Встроенная H2, Spring Data JPA, автоматическое создание схемы.

- **REST API**
  - `/api/v1/jobs` — запуск задач.
  - `/api/v1/jobs/{id}` — мониторинг статуса.
  - `/api/v1/answer` — получение результатов с фильтрацией/сортировкой/пагинацией.

- **Документация**
  - Полное описание действий проверяющего в `README.md`.

## Полезные сценарии

- Повторный запуск той же ссылки автоматически очищает старые записи и записывает актуальные отзывы.
- Планировщик (`ReviewRefreshScheduler`) периодически пере-запускает последнюю успешную задачу (при необходимости можно отключить свойством `collector.refresh-enabled=false`).
- Через H2-консоль можно проверить данные вручную.

## Завершение работы

Остановите приложение комбинацией `Ctrl+C` в терминале, где запущен `mvnw spring-boot:run`.

