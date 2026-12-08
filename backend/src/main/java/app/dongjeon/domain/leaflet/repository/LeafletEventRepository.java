package app.dongjeon.domain.leaflet.repository;

import app.dongjeon.domain.leaflet.entity.LeafletEvent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LeafletEventRepository extends JpaRepository<LeafletEvent, Long> {
}
