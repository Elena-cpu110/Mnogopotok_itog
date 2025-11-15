package tapm.fin.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "review_jobs")
@Getter
@Setter
@ToString
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@NoArgsConstructor
public class ReviewJob {

    @Id
    private UUID id;

    private String sourceUrl;

    @Enumerated(EnumType.STRING)
    private JobStatus status;

    @Column(length = 2000)
    private String message;

    private Instant createdAt;

    private Instant updatedAt;

    public enum JobStatus {
        QUEUED,
        RUNNING,
        COMPLETED,
        FAILED
    }
}

