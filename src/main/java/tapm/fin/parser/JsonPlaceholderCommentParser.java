package tapm.fin.parser;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import tapm.fin.domain.Review;

import java.net.URI;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class JsonPlaceholderCommentParser implements ReviewParser {

    private final WebClient.Builder webClientBuilder;

    @Override
    public boolean supports(URI uri) {
        return uri.getHost() != null
                && uri.getHost().contains("jsonplaceholder.typicode.com")
                && uri.getPath() != null
                && uri.getPath().startsWith("/posts/");
    }

    @Override
    public String marketplace() {
        return "JSONPlaceholder Forum";
    }

    @Override
    public List<Review> parse(String sourceUrl) {
        try {
            URI uri = URI.create(sourceUrl);
            int postId = extractPostId(uri.getPath());

            WebClient client = webClientBuilder
                    .baseUrl("https://jsonplaceholder.typicode.com")
                    .build();

            @SuppressWarnings("unchecked")
            Flux<Map<String, Object>> commentsFlux = client.get()
                    .uri("/posts/{id}/comments", postId)
                    .retrieve()
                    .bodyToFlux(Map.class)
                    .cast(Map.class)
                    .map(m -> (Map<String, Object>) m)
                    .doOnError(error -> log.warn("Failed to fetch comments for {}: {}", sourceUrl, error.getMessage()));

            return commentsFlux.map(comment -> Review.builder()
                            .sourceUrl(sourceUrl)
                            .marketplace(marketplace())
                            .author((String) comment.getOrDefault("name", "anonymous"))
                            .rating(3)
                            .content((String) comment.getOrDefault("body", ""))
                            .reviewDate(LocalDate.now())
                            .collectedAt(Instant.now())
                            .sentiment(Review.Sentiment.UNKNOWN)
                            .build())
                    .collectList()
                    .block();
        } catch (Exception e) {
            log.error("Failed to parse comments from {}: {}", sourceUrl, e.getMessage());
            throw new RuntimeException("Failed to parse reviews from " + sourceUrl, e);
        }
    }

    private int extractPostId(String path) {
        String[] segments = path.split("/");
        if (segments.length < 3) {
            throw new IllegalArgumentException("Invalid post URL: " + path);
        }
        return Integer.parseInt(segments[2]);
    }
}

