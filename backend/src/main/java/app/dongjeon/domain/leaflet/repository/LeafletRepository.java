package app.dongjeon.domain.leaflet.repository;

import app.dongjeon.domain.leaflet.entity.Leaflet;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface LeafletRepository extends JpaRepository<Leaflet, Integer> {

    Optional<Leaflet> findByIdAndStore_IdAndDeletedAtIsNull(Integer id, Integer storeId);

    // 상태를 바꾸는 쓰기는 행 잠금으로 직렬화한다. 같은 전단에 심사 대기(PENDING) 행이 둘 이상 생기지 않게 한다. 심사 승인·반려는 소유자 조건이 없는 findByIdForUpdate 로 같은 행을 잠근다.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from Leaflet l where l.id = :id and l.store.id = :storeId and l.deletedAt is null")
    Optional<Leaflet> findByIdAndStoreForUpdate(@Param("id") Integer id, @Param("storeId") Integer storeId);

    List<Leaflet> findAllByStore_IdAndDeletedAtIsNullOrderByUpdatedAtDesc(Integer storeId);

    // 관리자 심사 처리용. 사장님 쪽 잠금(findByIdAndStoreForUpdate)과 같은 전단 행을 잠가 순서를 정한다.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from Leaflet l where l.id = :id and l.deletedAt is null")
    Optional<Leaflet> findByIdForUpdate(@Param("id") Integer id);

    List<Leaflet> findAllByStore_IdAndDeletedAtIsNull(Integer storeId);

    // 한 번이라도 승인된(approvedAt 이 채워진) 전단이 있는 가게 id
    @Query("select distinct l.store.id from Leaflet l where l.store.id in :storeIds and l.approvedAt is not null")
    Set<Integer> findStoreIdsWithApprovedLeaflet(@Param("storeIds") Collection<Integer> storeIds);

    // 게시 중 조건: 승인됨, 기간 안(양 끝 포함), 전단·가게 모두 삭제되지 않았고 가게가 활성. 목록·상세·저장·기록이 이 조건을 함께 쓴다.
    // 같은 규칙이 findVisibleById 와 LeafletSaveService 의 visible 계산(phase LIVE + 가게 운영 중)에도 있어 함께 바꾼다.
    @Query("select l from Leaflet l join fetch l.store s join fetch l.category "
            + "where l.status = app.dongjeon.domain.leaflet.entity.LeafletStatus.APPROVED "
            + "and l.startAt <= :now and l.endAt >= :now and l.deletedAt is null "
            + "and s.status = app.dongjeon.domain.store.entity.StoreStatus.ACTIVE and s.deletedAt is null "
            + "and :regionCode member of l.regionCodes")
    List<Leaflet> findVisibleByRegionCode(@Param("regionCode") String regionCode, @Param("now") LocalDateTime now);

    // 게시 중 규칙은 findVisibleByRegionCode, LeafletSaveService 의 visible 계산과 같아야 한다.
    @Query("select l from Leaflet l join fetch l.store s join fetch l.category "
            + "where l.id = :id and l.status = app.dongjeon.domain.leaflet.entity.LeafletStatus.APPROVED "
            + "and l.startAt <= :now and l.endAt >= :now and l.deletedAt is null "
            + "and s.status = app.dongjeon.domain.store.entity.StoreStatus.ACTIVE and s.deletedAt is null")
    Optional<Leaflet> findVisibleById(@Param("id") Integer id, @Param("now") LocalDateTime now);

    // 게시 중 규칙은 findVisibleById 와 같아야 한다.
    @Query("select count(l) from Leaflet l join l.store s "
            + "where l.status = app.dongjeon.domain.leaflet.entity.LeafletStatus.APPROVED "
            + "and l.startAt <= :now and l.endAt >= :now and l.deletedAt is null "
            + "and s.status = app.dongjeon.domain.store.entity.StoreStatus.ACTIVE and s.deletedAt is null")
    long countVisible(@Param("now") LocalDateTime now);

    // 게시 중 규칙은 findVisibleById 와 같아야 한다. 전단이 없는 업종은 결과에 없다.
    @Query("select new app.dongjeon.domain.leaflet.repository.CategoryLeafletCount(l.category.id, count(l)) "
            + "from Leaflet l join l.store s "
            + "where l.status = app.dongjeon.domain.leaflet.entity.LeafletStatus.APPROVED "
            + "and l.startAt <= :now and l.endAt >= :now and l.deletedAt is null "
            + "and s.status = app.dongjeon.domain.store.entity.StoreStatus.ACTIVE and s.deletedAt is null "
            + "group by l.category.id")
    List<CategoryLeafletCount> countVisibleByCategory(@Param("now") LocalDateTime now);

    // 게시 중 규칙은 findVisibleById 와 같아야 한다. 전단이 없는 동은 결과에 없다.
    @Query("select new app.dongjeon.domain.leaflet.repository.RegionLeafletCount(rc, count(l)) "
            + "from Leaflet l join l.regionCodes rc join l.store s "
            + "where rc in :regionCodes and l.status = app.dongjeon.domain.leaflet.entity.LeafletStatus.APPROVED "
            + "and l.startAt <= :now and l.endAt >= :now and l.deletedAt is null "
            + "and s.status = app.dongjeon.domain.store.entity.StoreStatus.ACTIVE and s.deletedAt is null "
            + "group by rc")
    List<RegionLeafletCount> countVisibleByRegionCodes(@Param("regionCodes") Collection<String> regionCodes,
                                                       @Param("now") LocalDateTime now);

    // 게시 중 규칙은 findVisibleById 와 같아야 한다.
    @Query("select l from Leaflet l join fetch l.store s join fetch l.category "
            + "where s.id = :storeId and l.status = app.dongjeon.domain.leaflet.entity.LeafletStatus.APPROVED "
            + "and l.startAt <= :now and l.endAt >= :now and l.deletedAt is null "
            + "and s.status = app.dongjeon.domain.store.entity.StoreStatus.ACTIVE and s.deletedAt is null "
            + "order by l.endAt asc, l.id desc")
    List<Leaflet> findVisibleByStoreId(@Param("storeId") Integer storeId, @Param("now") LocalDateTime now);

    // 기간이 끝난 승인 전단만. 내린(HIDDEN)·지운 전단과 정지 가게는 마감 안내로도 드러내지 않는다.
    @Query("select l from Leaflet l join fetch l.store s "
            + "where l.id = :id and l.status = app.dongjeon.domain.leaflet.entity.LeafletStatus.APPROVED "
            + "and l.endAt < :now and l.deletedAt is null "
            + "and s.status = app.dongjeon.domain.store.entity.StoreStatus.ACTIVE and s.deletedAt is null")
    Optional<Leaflet> findEndedById(@Param("id") Integer id, @Param("now") LocalDateTime now);

    // updated_at 은 ON UPDATE CURRENT_TIMESTAMP 라 그대로 두지 않으면 조회 수 증가가 사장님 목록 정렬(updatedAt)을 바꾼다.
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Leaflet l set l.viewCount = l.viewCount + 1, l.updatedAt = l.updatedAt where l.id = :id")
    int incrementViewCount(@Param("id") Integer id);

    // 저장 수 갱신도 updated_at 을 그대로 둔다. 같은 트랜잭션의 이벤트 기록이 분리된 엔티티를 만나지 않게 영속성 컨텍스트는 비우지 않는다.
    @Modifying(flushAutomatically = true)
    @Query("update Leaflet l set l.saveCount = l.saveCount + 1, l.updatedAt = l.updatedAt where l.id = :id")
    int incrementSaveCount(@Param("id") Integer id);

    @Modifying(flushAutomatically = true)
    @Query("update Leaflet l set l.saveCount = case when l.saveCount > 0 then l.saveCount - 1 else 0 end, "
            + "l.updatedAt = l.updatedAt where l.id = :id")
    int decrementSaveCount(@Param("id") Integer id);
}
