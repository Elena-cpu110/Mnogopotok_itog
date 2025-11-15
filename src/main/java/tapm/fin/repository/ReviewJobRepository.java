package tapm.fin.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tapm.fin.domain.ReviewJob;

import java.util.Optional;
import java.util.UUID;

public interface ReviewJobRepository extends JpaRepository<ReviewJob, UUID> {
    Optional<ReviewJob> findFirstByStatusOrderByUpdatedAtDesc(ReviewJob.JobStatus status);
}

