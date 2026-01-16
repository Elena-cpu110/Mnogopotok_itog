# Быстрый старт: Запуск бенчмарков

## Самый простой способ

### 1. Соберите проект:

```bash
mvn clean package
```

### 2. Запустите все бенчмарки:

```bash
java -jar target/benchmarks.jar
```

**Готово!** Вы увидите результаты сравнения производительности разных подходов.

---

## Дополнительные команды

### Запуск конкретного бенчмарка:

```bash
# Только Stream бенчмарки
java -jar target/benchmarks.jar ParsingBenchmark.*Stream

# Только for loop бенчмарки
java -jar target/benchmarks.jar ParsingBenchmark.*ForLoop

# Конкретный бенчмарк
java -jar target/benchmarks.jar ParsingBenchmark.processWithStream
```

### Сохранение результатов в файл:

```bash
# JSON формат
java -jar target/benchmarks.jar -rf json -rff benchmark-results.json

# CSV формат
java -jar target/benchmarks.jar -rf csv -rff benchmark-results.csv
```

### Больше итераций для точности:

```bash
java -jar target/benchmarks.jar -i 10 -wi 5 -f 3
```

Где:
- `-i 10` - 10 итераций измерения (вместо 5)
- `-wi 5` - 5 итераций разогрева (вместо 3)
- `-f 3` - 3 форка (вместо 1)

---

## Что вы увидите

Пример вывода:

```
# JMH version: 1.37
# VM version: JDK 17, OpenJDK 64-Bit Server VM, 17+35

Benchmark                                    Mode  Cnt     Score     Error  Units
ParsingBenchmark.filterAndSortWithForLoop   avgt    5   125.234 ±  12.345  us/op
ParsingBenchmark.filterAndSortWithStream    avgt    5   118.456 ±   8.901  us/op
ParsingBenchmark.filterAndSortWithParallel  avgt    5    45.123 ±   3.456  us/op
ParsingBenchmark.processWithForLoop         avgt    5    98.765 ±   7.890  us/op
ParsingBenchmark.processWithStream          avgt    5   102.345 ±   9.012  us/op
ParsingBenchmark.processWithParallelStream  avgt    5    38.901 ±   2.345  us/op
```

**Интерпретация:**
- Меньше `Score` = быстрее
- `Error` показывает погрешность измерения
- `parallelStream` обычно быстрее для больших объемов данных

---

## Запуск через IDE

1. Откройте файл `src/test/java/tapm/fin/benchmark/ParsingBenchmark.java`
2. Найдите метод `main()`
3. Запустите его (правый клик → Run)

**Примечание:** Убедитесь, что тесты скомпилированы: `mvn test-compile`

---

## Устранение проблем

**Ошибка: "Could not find or load main class"**
→ Выполните `mvn clean package` сначала

**Ошибка: "Benchmark not found"**
→ Убедитесь, что класс находится в `src/test/java/`

**Бенчмарк работает очень долго**
→ Это нормально! JMH делает разогрев для точных измерений
