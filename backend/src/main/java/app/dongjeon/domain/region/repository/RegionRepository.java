package app.dongjeon.domain.region.repository;

import app.dongjeon.domain.region.entity.Region;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface RegionRepository extends JpaRepository<Region, String> {

    List<Region> findAllByActiveTrueAndDeletedAtIsNullOrderBySidoAscSigunguAscDongAsc();

    List<Region> findAllByCodeInAndActiveTrueAndDeletedAtIsNull(Collection<String> codes);

    long countByCodeInAndActiveTrueAndDeletedAtIsNull(Collection<String> codes);

    Optional<Region> findByCodeAndActiveTrueAndDeletedAtIsNull(String code);

    List<Region> findAllByOpenTrueAndActiveTrueAndDeletedAtIsNullOrderBySidoAscSigunguAscDongAsc();

    List<Region> findAllByCodeInAndOpenTrueAndActiveTrueAndDeletedAtIsNull(Collection<String> codes);

    long countByCodeInAndOpenTrueAndActiveTrueAndDeletedAtIsNull(Collection<String> codes);

    // 관리자 오픈 동네 고르기. 동 이름이나 시군구 이름으로 찾는다.
    @Query("select r from Region r where r.active = true and r.deletedAt is null "
            + "and (r.dong like concat('%', :keyword, '%') or r.sigungu like concat('%', :keyword, '%')) "
            + "order by r.sido, r.sigungu, r.dong")
    List<Region> searchSelectableRegions(@Param("keyword") String keyword, Pageable pageable);
}
