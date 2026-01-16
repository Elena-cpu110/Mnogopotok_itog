package tapm.fin.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tapm.fin.domain.Review;

import java.util.List;
import java.util.UUID;

public interface ReviewRepository extends JpaRepository<Review, UUID> {
    List<Review> findBySourceUrl(String sourceUrl);
    
    @Query("SELECT r FROM Review r WHERE (:marketplace IS NULL OR LOWER(r.marketplace) = LOWER(:marketplace))")
    Page<Review> findByMarketplaceOptional(@Param("marketplace") String marketplace, Pageable pageable);
}

