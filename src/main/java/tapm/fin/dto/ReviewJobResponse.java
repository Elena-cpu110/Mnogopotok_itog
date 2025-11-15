package tapm.fin.dto;

import tapm.fin.domain.ReviewJob;

import java.time.Instant;
import java.util.UUID;

public record ReviewJobResponse(
        UUID id,
        String sourceUrl,
        ReviewJob.JobStatus status,
        String message,
        Instant createdAt,
        Instant updatedAt
) {
}

