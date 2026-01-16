package tapm.fin.service;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import io.micrometer.core.instrument.Timer;
import tapm.fin.config.MetricsConfig;
import tapm.fin.domain.Review;
import tapm.fin.domain.ReviewJob;
import tapm.fin.dto.ReviewDto;
import tapm.fin.parser.ReviewParser;
import tapm.fin.repository.ReviewJobRepository;
import tapm.fin.repository.ReviewRepository;
import tapm.fin.service.TracingService;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReviewCollectorService {

    private final List<ReviewParser> parsers;
    private final ReviewRepository reviewRepository;
    private final ReviewJobRepository jobRepository;
    private final ExecutorService collectorExecutor;
    private final ScheduledExecutorService schedulerExecutor;
    private final MetricsConfig.ParsingMetrics parsingMetrics;
    private final TracingService tracingService;

    private final BlockingQueue<UUID> jobQueue = new LinkedBlockingQueue<>();
    private final AtomicBoolean schedulerStarted = new AtomicBoolean(false);

    @Value("${collector.queue.poll-delay-seconds:3}")
    private long pollDelay;

    @Value("${collector.parallelism:8}")
    private int parallelism;

    @PostConstruct
    void init() {
        if (schedulerStarted.compareAndSet(false, true)) {
            schedulerExecutor.scheduleWithFixedDelay(
                    this::drainQueueSafely, 0, pollDelay, TimeUnit.SECONDS);
        }
    }

    @PreDestroy
    void shutdown() {
        schedulerExecutor.shutdown();
    }

    @Transactional
    public ReviewJob submitJob(String sourceUrl) {
        ReviewJob job = ReviewJob.builder()
                .id(UUID.randomUUID())
                .sourceUrl(sourceUrl)
                .status(ReviewJob.JobStatus.QUEUED)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
        jobRepository.save(job);
        jobQueue.offer(job.getId());
        log.info("Job {} queued for {}", job.getId(), sourceUrl);
        return job;
    }

    public Optional<ReviewJob> getJob(UUID id) {
        return jobRepository.findById(id);
    }

    public List<ReviewDto> fetchReviews(String marketplace, String sortBy, String direction, int page, int size) {
        // Оптимизация: используем пагинацию на уровне БД вместо загрузки всех данных
        Sort sort = buildSort(sortBy, direction);
        Pageable pageable = PageRequest.of(page, size, sort);
        
        // Используем оптимизированный запрос с фильтрацией на уровне БД
        Page<Review> reviewPage = reviewRepository.findByMarketplaceOptional(
                (marketplace == null || marketplace.isBlank()) ? null : marketplace,
                pageable
        );
        
        // Преобразуем в DTO (без параллельной обработки, так как данные уже отфильтрованы и отсортированы)
        return reviewPage.getContent().stream()
                .map(ReviewDto::fromEntity)
                .collect(Collectors.toList());
    }

    private Sort buildSort(String sortBy, String direction) {
        String sortField = sortBy == null ? "collectedAt" : sortBy;
        Sort.Direction sortDirection = "desc".equalsIgnoreCase(direction) 
                ? Sort.Direction.DESC 
                : Sort.Direction.ASC;
        
        // Обработка null значений через Sort.Order с NullHandling
        Sort.Order order = switch (sortField) {
            case "rating" -> new Sort.Order(sortDirection, "rating");
            case "author" -> new Sort.Order(sortDirection, "author").with(Sort.NullHandling.NULLS_LAST);
            case "reviewDate" -> new Sort.Order(sortDirection, "reviewDate").with(Sort.NullHandling.NULLS_LAST);
            default -> new Sort.Order(sortDirection, "collectedAt").with(Sort.NullHandling.NULLS_LAST);
        };
        
        return Sort.by(order);
    }

    private void drainQueueSafely() {
        try {
            UUID jobId = jobQueue.poll(pollDelay, TimeUnit.SECONDS);
            if (jobId != null) {
                processJobAsync(jobId);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("Queue polling was interrupted");
        }
    }

    private void processJobAsync(UUID jobId) {
        CompletableFuture.runAsync(() -> processJob(jobId), collectorExecutor)
                .exceptionally(throwable -> {
                    log.error("Execution failed for job {}", jobId, throwable);
                    return null;
                });
    }

    @Transactional
    void processJob(UUID jobId) {
        ReviewJob job = jobRepository.findById(jobId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown job: " + jobId));
        updateJob(job, ReviewJob.JobStatus.RUNNING, "Parsing started");
        
        String marketplace = "unknown";
        Timer.Sample timerSample = parsingMetrics.startParsingTimer();
        
        try {
            URI uri = URI.create(job.getSourceUrl());
            
            // Трейсинг: поиск парсера
            ReviewParser parser = tracingService.traceParsingStage("find.parser", job.getSourceUrl(), () -> {
                return parsers.stream()
                        .filter(candidate -> candidate.supports(uri))
                        .findFirst()
                        .orElseThrow(() -> new IllegalArgumentException("Unsupported source: " + uri));
            });

            marketplace = parser.marketplace();
            String tag = marketplace.toLowerCase().replace(" ", "-");
            
            // Трейсинг: парсинг данных
            List<Review> parsed = tracingService.traceParsingStage("parse.data", job.getSourceUrl(), () -> {
                List<Review> reviews = parser.parse(job.getSourceUrl());
                return reviews == null ? List.of() : reviews;
            });
            
            // Трейсинг: обработка тегов
            tracingService.traceParsingStage("process.tags", job.getSourceUrl(), () -> {
                // Оптимизация: используем обычный stream вместо parallelStream для модификации объектов
                // Set не является потокобезопасным для модификации, поэтому parallelStream может вызвать проблемы
                parsed.forEach(review -> {
                    if (review.getTags() == null) {
                        review.setTags(Set.of(tag));
                    } else {
                        review.getTags().clear();
                        review.getTags().add(tag);
                    }
                });
            });
            
            // Трейсинг: сохранение в БД
            List<Review> existing = tracingService.traceParsingStage("find.existing", job.getSourceUrl(), () -> {
                return reviewRepository.findBySourceUrl(job.getSourceUrl());
            });
            
            tracingService.traceParsingStage("delete.existing", job.getSourceUrl(), () -> {
                reviewRepository.deleteAll(existing);
            });
            
            List<Review> saved = tracingService.traceParsingStage("save.reviews", job.getSourceUrl(), () -> {
                return reviewRepository.saveAll(parsed);
            });
            
            // Записываем метрики
            parsingMetrics.recordParsingDuration(timerSample, marketplace);
            parsingMetrics.incrementSuccessfulParsing(marketplace);
            if (saved.size() > 0) {
                parsingMetrics.incrementRecordsSaved(saved.size(), marketplace);
            }
            
            updateJob(job, ReviewJob.JobStatus.COMPLETED, "Collected " + saved.size() + " reviews");
            log.info("Job {} completed with {} reviews", jobId, saved.size());
        } catch (Exception e) {
            // Записываем метрики для неудачного парсинга
            parsingMetrics.recordParsingDuration(timerSample, marketplace);
            String errorType = e.getClass().getSimpleName();
            parsingMetrics.incrementFailedParsing(marketplace, errorType);
            
            log.error("Job {} failed: {}", jobId, e.getMessage());
            updateJob(job, ReviewJob.JobStatus.FAILED, e.getMessage());
        }
    }

    private void updateJob(ReviewJob job, ReviewJob.JobStatus status, String message) {
        job.setStatus(status);
        job.setMessage(message);
        job.setUpdatedAt(Instant.now());
        jobRepository.save(job);
    }
}

