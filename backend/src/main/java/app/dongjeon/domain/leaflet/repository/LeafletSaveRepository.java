package app.dongjeon.domain.leaflet.repository;

import app.dongjeon.domain.leaflet.entity.LeafletSave;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LeafletSaveRepository extends JpaRepository<LeafletSave, Integer> {
}
