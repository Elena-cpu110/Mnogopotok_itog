package tapm.fin.parser;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import tapm.fin.domain.Review;

import java.net.URI;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class DummyJsonCommentParser implements ReviewParser {

    private final RestTemplate restTemplate;

    @Override
    public boolean supports(URI uri) {
        return uri.getHost() != null
                && uri.getHost().contains("dummyjson.com")
                && uri.getPath() != null
                && uri.getPath().startsWith("/comments/post/");
    }

    @Override
    public String marketplace() {
        return "DummyJSON Discussions";
    }

    @Override
    public List<Review> parse(String sourceUrl) {
        try {
            URI uri = URI.create(sourceUrl);
            int postId = extractPostId(uri.getPath());
            String endpoint = "https://dummyjson.com/comments/post/" + postId;
            @SuppressWarnings("unchecked")
            Map<String, Object> response = restTemplate.getForObject(endpoint, Map.class);
            
            if (response == null) {
                return List.of();
            }
            
            Object commentsObj = response.get("comments");
            if (!(commentsObj instanceof List<?> comments)) {
                return List.of();
            }
            
            List<Review> reviews = new ArrayList<>();
            for (Object commentObj : comments) {
                if (commentObj instanceof Map<?, ?> commentMap) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> comment = (Map<String, Object>) commentMap;
                    
                    Object bodyObj = comment.get("body");
                    String body = bodyObj != null ? bodyObj.toString() : "";
                    
                    Object userObj = comment.get("user");
                    String username = "anonymous";
                    if (userObj instanceof Map<?, ?> userMap) {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> user = (Map<String, Object>) userMap;
                        Object usernameObj = user.get("username");
                        username = usernameObj != null ? usernameObj.toString() : "anonymous";
                    }
                    
                    int rating = Math.min(5, Math.max(1, body.length() % 5 + 1));
                    
                    reviews.add(Review.builder()
                            .sourceUrl(sourceUrl)
                            .marketplace(marketplace())
                            .author(username)
                            .rating(rating)
                            .content(body)
                            .reviewDate(LocalDate.now())
                            .collectedAt(Instant.now())
                            .sentiment(rating >= 4 ? Review.Sentiment.POSITIVE : rating <= 2 ? Review.Sentiment.NEGATIVE : Review.Sentiment.NEUTRAL)
                            .build());
                }
            }
            return reviews;
        } catch (Exception e) {
            log.error("Failed to parse comments from {}: {}", sourceUrl, e.getMessage());
            throw new RuntimeException("Failed to parse reviews from " + sourceUrl, e);
        }
    }

    private int extractPostId(String path) {
        String[] segments = path.split("/");
        if (segments.length < 4) {
            throw new IllegalArgumentException("Invalid comments URL: " + path);
        }
        return Integer.parseInt(segments[3]);
    }
}

