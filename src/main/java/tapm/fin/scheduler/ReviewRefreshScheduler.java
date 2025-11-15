package tapm.fin.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tapm.fin.domain.ReviewJob;
import tapm.fin.repository.ReviewJobRepository;
import tapm.fin.service.ReviewCollectorService;

import java.time.Instant;
import java.util.concurrent.atomic.AtomicReference;

@Component
@RequiredArgsConstructor
@Slf4j
public class ReviewRefreshScheduler {

    private final ReviewJobRepository jobRepository;
    private final ReviewCollectorService collectorService;

    @Value("${collector.refresh-enabled:true}")
    private boolean refreshEnabled;

    private final AtomicReference<String> lastScheduledSource = new AtomicReference<>();

    @Scheduled(fixedDelayString = "${collector.refresh-interval-ms:600000}", 
               initialDelayString = "${collector.refresh-initial-delay-ms:60000}")
    public void refreshLatestSuccessfulJob() {
        if (!refreshEnabled) {
            return;
        }
        jobRepository.findFirstByStatusOrderByUpdatedAtDesc(ReviewJob.JobStatus.COMPLETED)
                .filter(job -> shouldRefresh(job.getSourceUrl(), job.getUpdatedAt()))
                .ifPresent(job -> {
                    collectorService.submitJob(job.getSourceUrl());
                    lastScheduledSource.set(job.getSourceUrl());
                    log.info("Scheduled background refresh for {}", job.getSourceUrl());
                });
    }

    private boolean shouldRefresh(String sourceUrl, Instant updatedAt) {
        String lastSource = lastScheduledSource.get();
        boolean notRecentlyScheduled = lastSource == null || !lastSource.equalsIgnoreCase(sourceUrl);
        boolean stale = updatedAt.isBefore(Instant.now().minusSeconds(1800));
        return notRecentlyScheduled && stale;
    }
}

