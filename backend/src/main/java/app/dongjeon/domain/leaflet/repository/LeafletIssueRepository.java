package app.dongjeon.domain.leaflet.repository;

import app.dongjeon.domain.leaflet.entity.LeafletIssue;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LeafletIssueRepository extends JpaRepository<LeafletIssue, Integer> {
}
