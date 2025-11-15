package tapm.fin.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import tapm.fin.domain.ReviewJob;
import tapm.fin.dto.ReviewDto;
import tapm.fin.dto.ReviewJobResponse;
import tapm.fin.dto.ReviewRequest;
import tapm.fin.service.ReviewCollectorService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@Validated
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewCollectorService collectorService;

    @PostMapping("/jobs")
    public ResponseEntity<ReviewJobResponse> submit(@Valid @RequestBody ReviewRequest request) {
        ReviewJob job = collectorService.submitJob(request.sourceUrl());
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(toResponse(job));
    }

    @GetMapping("/jobs/{id}")
    public ResponseEntity<ReviewJobResponse> status(@PathVariable("id") UUID jobId) {
        return collectorService.getJob(jobId)
                .map(job -> ResponseEntity.ok(toResponse(job)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/answer")
    public ResponseEntity<List<ReviewDto>> answer(
            @RequestParam(value = "marketplace", required = false) String marketplace,
            @RequestParam(value = "sortBy", defaultValue = "collectedAt") String sortBy,
            @RequestParam(value = "direction", defaultValue = "desc") String direction,
            @RequestParam(value = "page", defaultValue = "0") @Min(0) int page,
            @RequestParam(value = "size", defaultValue = "20") @Min(1) @Max(100) int size) {
        List<ReviewDto> result = collectorService.fetchReviews(marketplace, sortBy, direction, page, size);
        return ResponseEntity.ok(result);
    }

    private ReviewJobResponse toResponse(ReviewJob job) {
        return new ReviewJobResponse(
                job.getId(),
                job.getSourceUrl(),
                job.getStatus(),
                job.getMessage(),
                job.getCreatedAt(),
                job.getUpdatedAt()
        );
    }
}

