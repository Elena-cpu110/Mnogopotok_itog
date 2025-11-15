package tapm.fin.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tapm.fin.domain.Review;

import java.util.List;
import java.util.UUID;

public interface ReviewRepository extends JpaRepository<Review, UUID> {
    List<Review> findBySourceUrl(String sourceUrl);
}

