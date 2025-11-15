package tapm.fin.dto;

import tapm.fin.domain.Review;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

public record ReviewDto(
        UUID id,
        String sourceUrl,
        String marketplace,
        String author,
        int rating,
        String content,
        LocalDate reviewDate,
        Instant collectedAt,
        Review.Sentiment sentiment,
        Set<String> tags
) {
    public static ReviewDto fromEntity(Review review) {
        return new ReviewDto(
                review.getId(),
                review.getSourceUrl(),
                review.getMarketplace(),
                review.getAuthor(),
                review.getRating(),
                review.getContent(),
                review.getReviewDate(),
                review.getCollectedAt(),
                review.getSentiment(),
                review.getTags()
        );
    }
}

