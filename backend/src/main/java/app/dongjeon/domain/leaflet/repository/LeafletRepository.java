package app.dongjeon.domain.leaflet.repository;

import app.dongjeon.domain.leaflet.entity.Leaflet;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LeafletRepository extends JpaRepository<Leaflet, Integer> {
}
