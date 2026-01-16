# Анализ управления памятью и Garbage Collection (GC)

## Обзор

Этот документ описывает методы анализа использования памяти и Garbage Collection в приложении для парсинга отзывов.

## Настройка JVM параметров для анализа GC

### Базовые параметры для мониторинга GC

Добавьте следующие JVM параметры при запуске приложения:

```bash
# Включение логирования GC
-XX:+PrintGCDetails
-XX:+PrintGCDateStamps
-XX:+PrintGCTimeStamps
-Xloggc:gc.log

# Или для Java 9+ используйте unified logging
-Xlog:gc*:file=gc.log:time,level,tags

# Включение heap dump при OutOfMemoryError
-XX:+HeapDumpOnOutOfMemoryError
-XX:HeapDumpPath=./heap-dumps/

# Настройка размера heap
-Xms512m
-Xmx2g

# Выбор GC алгоритма (G1GC рекомендуется для приложений с большим heap)
-XX:+UseG1GC
-XX:MaxGCPauseMillis=200
```

### Параметры для детального анализа

```bash
# Детальное логирование G1GC
-Xlog:gc*=debug:file=gc-detailed.log:time,level,tags

# Логирование аллокаций
-Xlog:gc+heap*=debug:file=allocations.log:time,level,tags

# Логирование safepoints
-Xlog:safepoint*=info:file=safepoints.log:time,level,tags
```

## Использование VisualVM

### Установка и запуск

1. Скачайте VisualVM с [официального сайта](https://visualvm.github.io/)
2. Запустите VisualVM
3. Подключитесь к вашему приложению (локальный процесс или удаленный JMX)

### Анализ GC в VisualVM

1. **Вкладка Monitor:**
   - Мониторинг использования heap и non-heap памяти
   - График использования CPU
   - Количество потоков

2. **Вкладка Sampler:**
   - Анализ объектов в памяти
   - Топ объектов по размеру
   - Анализ аллокаций

3. **Вкладка Profiler:**
   - CPU профилирование
   - Memory profiling (аллокации объектов)

### Создание heap dump

1. Правый клик на процессе → "Heap Dump"
2. Анализ heap dump через вкладку "Classes" для поиска объектов, занимающих много памяти

## Использование Java Flight Recorder (JFR)

### Включение JFR при запуске

```bash
-XX:+FlightRecorder
-XX:StartFlightRecording=duration=60s,filename=recording.jfr
```

### Запуск JFR во время работы

```bash
jcmd <pid> JFR.start name=myrecording duration=60s filename=recording.jfr
jcmd <pid> JFR.dump name=myrecording filename=recording.jfr
jcmd <pid> JFR.stop name=myrecording
```

### Анализ записи JFR

1. Откройте `recording.jfr` в JDK Mission Control (JMC) или VisualVM
2. Изучите вкладки:
   - **Memory**: анализ GC, аллокаций, утечек памяти
   - **Code**: горячие методы, компиляция
   - **Threads**: анализ потоков

## Анализ GC логов

### Парсинг GC логов

Используйте инструменты для анализа GC логов:

1. **GCViewer** - визуализация GC логов
2. **GCPlot** - онлайн анализ GC логов
3. **gceasy.io** - автоматический анализ

### Ключевые метрики для анализа

1. **GC Frequency (частота GC):**
   - Young GC: должно быть часто, но быстро (< 50ms)
   - Full GC: должно быть редко (< 1 раз в минуту)

2. **GC Pause Time (время паузы):**
   - Young GC: < 50ms
   - Full GC: < 200ms (для G1GC)

3. **Throughput (пропускная способность):**
   - Должно быть > 95% (время работы приложения / общее время)

4. **Memory Allocation Rate:**
   - Скорость аллокации памяти (MB/s)
   - Высокая скорость может указывать на проблемы

## Анализ влияния парсинга на GC

### Методы анализа

1. **Сравнение до/после парсинга:**
   ```bash
   # Запустите приложение с логированием GC
   # Выполните парсинг
   # Проанализируйте GC логи
   ```

2. **Профилирование памяти:**
   - Используйте VisualVM Memory Profiler
   - Найдите объекты, которые создаются при парсинге
   - Определите, какие объекты занимают больше всего памяти

3. **Анализ аллокаций:**
   - Включите логирование аллокаций
   - Найдите места с частыми аллокациями
   - Оптимизируйте создание объектов

### Типичные проблемы и решения

1. **Частые Full GC:**
   - Увеличьте размер heap
   - Оптимизируйте использование памяти
   - Проверьте утечки памяти

2. **Долгие паузы GC:**
   - Используйте G1GC или ZGC
   - Уменьшите размер heap
   - Оптимизируйте код

3. **Высокая скорость аллокаций:**
   - Используйте object pooling
   - Избегайте создания временных объектов
   - Используйте примитивные типы вместо объектов

## Примеры команд для анализа

### Запуск приложения с полным мониторингом GC

```bash
java -Xms1g -Xmx2g \
     -XX:+UseG1GC \
     -XX:MaxGCPauseMillis=200 \
     -Xlog:gc*:file=gc.log:time,level,tags \
     -XX:+HeapDumpOnOutOfMemoryError \
     -XX:HeapDumpPath=./heap-dumps/ \
     -jar fin-0.0.1-SNAPSHOT.jar
```

### Анализ heap dump

```bash
# Используйте jhat (устаревший) или VisualVM
jhat heap-dump.hprof

# Или используйте Eclipse MAT (Memory Analyzer Tool)
```

### Мониторинг в реальном времени

```bash
# Используйте jstat для мониторинга GC
jstat -gc <pid> 1000

# Или используйте jcmd
jcmd <pid> VM.classloader_stats
jcmd <pid> GC.run_finalization
```

## Рекомендации для приложения парсинга отзывов

1. **Настройка heap:**
   - Минимум: 512MB
   - Рекомендуется: 1-2GB в зависимости от объема данных

2. **Выбор GC:**
   - G1GC для heap > 4GB
   - Parallel GC для меньших heap

3. **Мониторинг:**
   - Используйте Micrometer для метрик GC
   - Настройте алерты на частые Full GC
   - Отслеживайте использование памяти

4. **Оптимизация:**
   - Избегайте создания больших временных объектов
   - Используйте streaming для больших данных
   - Кэшируйте часто используемые объекты

## Интеграция с Micrometer

Приложение уже настроено для экспорта метрик GC через Micrometer/Prometheus:

- `jvm.memory.used` - используемая память
- `jvm.gc.pause` - паузы GC
- `jvm.gc.collections` - количество сборок мусора

Эти метрики доступны через `/actuator/prometheus` и могут быть визуализированы в Grafana.
