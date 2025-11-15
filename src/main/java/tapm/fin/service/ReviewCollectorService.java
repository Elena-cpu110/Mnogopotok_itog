package tapm.fin.service;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tapm.fin.domain.Review;
import tapm.fin.domain.ReviewJob;
import tapm.fin.dto.ReviewDto;
import tapm.fin.parser.ReviewParser;
import tapm.fin.repository.ReviewJobRepository;
import tapm.fin.repository.ReviewRepository;

import java.net.URI;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Predicate;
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
        List<Review> all = reviewRepository.findAll();
        ForkJoinPool pool = new ForkJoinPool(Math.max(2, Math.min(parallelism, Runtime.getRuntime().availableProcessors() * 2)));
        try {
            return pool.submit(() -> all.parallelStream()
                    .filter(buildMarketplacePredicate(marketplace))
                    .sorted(buildComparator(sortBy, direction))
                    .skip((long) page * size)
                    .limit(size)
                    .map(ReviewDto::fromEntity)
                    .collect(Collectors.toList()))
                    .join();
        } finally {
            pool.shutdown();
        }
    }

    private Predicate<Review> buildMarketplacePredicate(String marketplace) {
        if (marketplace == null || marketplace.isBlank()) {
            return review -> true;
        }
        return review -> marketplace.equalsIgnoreCase(review.getMarketplace());
    }

    private Comparator<Review> buildComparator(String sortBy, String direction) {
        Comparator<Review> comparator = switch (sortBy == null ? "collectedAt" : sortBy) {
            case "rating" -> Comparator.comparingInt(Review::getRating);
            case "author" -> Comparator.comparing(Review::getAuthor, Comparator.nullsLast(String::compareToIgnoreCase));
            case "reviewDate" -> Comparator.comparing(Review::getReviewDate, Comparator.nullsLast(Comparator.naturalOrder()));
            default -> Comparator.comparing(Review::getCollectedAt, Comparator.nullsLast(Comparator.naturalOrder()));
        };
        if ("desc".equalsIgnoreCase(direction)) {
            comparator = comparator.reversed();
        }
        return comparator;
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
        try {
            URI uri = URI.create(job.getSourceUrl());
            ReviewParser parser = parsers.stream()
                    .filter(candidate -> candidate.supports(uri))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Unsupported source: " + uri));

            String tag = parser.marketplace().toLowerCase().replace(" ", "-");
            List<Review> parsed = parser.parse(job.getSourceUrl());
            if (parsed == null) {
                parsed = List.of();
            }
            parsed.parallelStream().forEach(review -> {
                if (review.getTags() == null) {
                    review.setTags(Set.of(tag));
                } else {
                    review.getTags().clear();
                    review.getTags().add(tag);
                }
            });
            List<Review> existing = reviewRepository.findBySourceUrl(job.getSourceUrl());
            reviewRepository.deleteAll(existing);
            List<Review> saved = reviewRepository.saveAll(parsed);
            updateJob(job, ReviewJob.JobStatus.COMPLETED, "Collected " + saved.size() + " reviews");
            log.info("Job {} completed with {} reviews", jobId, saved.size());
        } catch (Exception e) {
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

