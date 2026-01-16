package tapm.fin.benchmark;

import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.runner.Runner;
import org.openjdk.jmh.runner.RunnerException;
import org.openjdk.jmh.runner.options.Options;
import org.openjdk.jmh.runner.options.OptionsBuilder;
import tapm.fin.domain.Review;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * JMH бенчмарки для сравнения производительности разных реализаций обработки списков отзывов:
 * - for loop
 * - Stream API
 * - parallelStream API
 */
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@State(Scope.Benchmark)
@Warmup(iterations = 3, time = 1, timeUnit = TimeUnit.SECONDS)
@Measurement(iterations = 5, time = 1, timeUnit = TimeUnit.SECONDS)
@Fork(1)
public class ParsingBenchmark {

    private List<Review> reviews;
    private static final String TAG = "test-marketplace";

    @Setup
    public void setup() {
        // Создаем тестовые данные - 1000 отзывов
        reviews = new ArrayList<>();
        for (int i = 0; i < 1000; i++) {
            reviews.add(Review.builder()
                    .sourceUrl("https://test.com/product/" + i)
                    .marketplace("Test Marketplace")
                    .author("User " + i)
                    .rating(i % 5 + 1)
                    .content("Review content " + i)
                    .reviewDate(LocalDate.now())
                    .collectedAt(Instant.now())
                    .sentiment(Review.Sentiment.POSITIVE)
                    .build());
        }
    }

    /**
     * Бенчмарк: обработка списка с использованием обычного for loop
     */
    @Benchmark
    public List<Review> processWithForLoop() {
        List<Review> result = new ArrayList<>();
        for (Review review : reviews) {
            if (review.getTags() == null) {
                review.setTags(Set.of(TAG));
            } else {
                review.getTags().clear();
                review.getTags().add(TAG);
            }
            result.add(review);
        }
        return result;
    }

    /**
     * Бенчмарк: обработка списка с использованием Stream API
     */
    @Benchmark
    public List<Review> processWithStream() {
        return reviews.stream()
                .peek(review -> {
                    if (review.getTags() == null) {
                        review.setTags(Set.of(TAG));
                    } else {
                        review.getTags().clear();
                        review.getTags().add(TAG);
                    }
                })
                .collect(Collectors.toList());
    }

    /**
     * Бенчмарк: обработка списка с использованием parallelStream API
     */
    @Benchmark
    public List<Review> processWithParallelStream() {
        return reviews.parallelStream()
                .peek(review -> {
                    if (review.getTags() == null) {
                        review.setTags(Set.of(TAG));
                    } else {
                        review.getTags().clear();
                        review.getTags().add(TAG);
                    }
                })
                .collect(Collectors.toList());
    }

    /**
     * Бенчмарк: фильтрация и сортировка с for loop
     */
    @Benchmark
    public List<Review> filterAndSortWithForLoop() {
        List<Review> filtered = new ArrayList<>();
        for (Review review : reviews) {
            if (review.getRating() >= 3) {
                filtered.add(review);
            }
        }
        filtered.sort((a, b) -> Integer.compare(b.getRating(), a.getRating()));
        return filtered;
    }

    /**
     * Бенчмарк: фильтрация и сортировка с Stream API
     */
    @Benchmark
    public List<Review> filterAndSortWithStream() {
        return reviews.stream()
                .filter(review -> review.getRating() >= 3)
                .sorted((a, b) -> Integer.compare(b.getRating(), a.getRating()))
                .collect(Collectors.toList());
    }

    /**
     * Бенчмарк: фильтрация и сортировка с parallelStream API
     */
    @Benchmark
    public List<Review> filterAndSortWithParallelStream() {
        return reviews.parallelStream()
                .filter(review -> review.getRating() >= 3)
                .sorted((a, b) -> Integer.compare(b.getRating(), a.getRating()))
                .collect(Collectors.toList());
    }

    /**
     * Запуск бенчмарков
     */
    public static void main(String[] args) throws RunnerException {
        Options opt = new OptionsBuilder()
                .include(ParsingBenchmark.class.getSimpleName())
                .build();

        new Runner(opt).run();
    }
}
