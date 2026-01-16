package tapm.fin.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "reviews", indexes = {
        @Index(name = "idx_reviews_source_url", columnList = "sourceUrl"),
        @Index(name = "idx_reviews_collected_at", columnList = "collectedAt"),
        @Index(name = "idx_reviews_marketplace", columnList = "marketplace"),
        @Index(name = "idx_reviews_rating", columnList = "rating")
})
@Getter
@Setter
@ToString
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Review {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private String sourceUrl;

    private String marketplace;

    private String author;

    private int rating;

    @Column(length = 4000)
    private String content;

    private LocalDate reviewDate;

    private Instant collectedAt;

    @Enumerated(EnumType.STRING)
    private Sentiment sentiment;

    @ElementCollection
    @Builder.Default
    private Set<String> tags = new HashSet<>();

    public enum Sentiment {
        POSITIVE, NEGATIVE, NEUTRAL, UNKNOWN
    }
}

