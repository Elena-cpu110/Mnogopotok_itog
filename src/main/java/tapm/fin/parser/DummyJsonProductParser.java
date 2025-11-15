package tapm.fin.parser;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import tapm.fin.client.DummyJsonFeignClient;
import tapm.fin.client.dto.DummyJsonProductResponse;
import tapm.fin.domain.Review;

import java.net.URI;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Component
@Slf4j
@RequiredArgsConstructor
public class DummyJsonProductParser implements ReviewParser {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE;
    private final DummyJsonFeignClient feignClient;

    @Override
    public boolean supports(URI uri) {
        return uri.getHost() != null
                && uri.getHost().contains("dummyjson.com")
                && uri.getPath() != null
                && uri.getPath().startsWith("/products/");
    }

    @Override
    public String marketplace() {
        return "DummyJSON Marketplace";
    }

    @Override
    public List<Review> parse(String sourceUrl) {
        try {
            URI uri = URI.create(sourceUrl);
            long productId = extractProductId(uri.getPath());
            DummyJsonProductResponse product = feignClient.fetchProduct(productId);
            
            return product.reviews().stream()
                    .map(review -> Review.builder()
                            .sourceUrl(sourceUrl)
                            .marketplace(marketplace())
                            .author(review.reviewerName() != null ? review.reviewerName() : review.reviewerEmail())
                            .rating(review.rating())
                            .content(review.comment())
                            .reviewDate(parseDate(review.date()))
                            .collectedAt(Instant.now())
                            .sentiment(resolveSentiment(review.rating()))
                            .build())
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("Failed to fetch product reviews for {}: {}", sourceUrl, e.getMessage());
            throw new RuntimeException("Failed to parse reviews from " + sourceUrl, e);
        }
    }

    private long extractProductId(String path) {
        String[] segments = path.split("/");
        if (segments.length < 3) {
            throw new IllegalArgumentException("Invalid product URL: " + path);
        }
        return Long.parseLong(segments[2]);
    }

    private LocalDate parseDate(String date) {
        if (date == null || date.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(date, DATE_FORMATTER);
        } catch (Exception e) {
            return null;
        }
    }

    private Review.Sentiment resolveSentiment(int rating) {
        if (rating >= 4) return Review.Sentiment.POSITIVE;
        if (rating <= 2) return Review.Sentiment.NEGATIVE;
        return Review.Sentiment.NEUTRAL;
    }
}

