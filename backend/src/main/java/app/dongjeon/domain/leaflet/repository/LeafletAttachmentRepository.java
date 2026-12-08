package app.dongjeon.domain.leaflet.repository;

import app.dongjeon.domain.leaflet.entity.LeafletAttachment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LeafletAttachmentRepository extends JpaRepository<LeafletAttachment, Integer> {
}
