package app.dongjeon.domain.leaflet.repository;

import app.dongjeon.domain.leaflet.entity.LeafletReview;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LeafletReviewRepository extends JpaRepository<LeafletReview, Integer> {
}
