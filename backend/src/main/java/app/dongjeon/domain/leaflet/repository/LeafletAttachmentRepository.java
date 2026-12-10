package app.dongjeon.domain.leaflet.repository;

import app.dongjeon.domain.leaflet.entity.LeafletAttachment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface LeafletAttachmentRepository extends JpaRepository<LeafletAttachment, Integer> {

    List<LeafletAttachment> findAllByLeaflet_IdInAndDeletedAtIsNullOrderBySortOrderAsc(Collection<Integer> leafletIds);
}
