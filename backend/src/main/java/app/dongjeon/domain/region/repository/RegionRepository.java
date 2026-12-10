package app.dongjeon.domain.region.repository;

import app.dongjeon.domain.region.entity.Region;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface RegionRepository extends JpaRepository<Region, String> {

    List<Region> findAllByActiveTrueAndDeletedAtIsNullOrderBySidoAscSigunguAscDongAsc();

    List<Region> findAllByCodeInAndActiveTrueAndDeletedAtIsNull(Collection<String> codes);

    long countByCodeInAndActiveTrueAndDeletedAtIsNull(Collection<String> codes);
}
