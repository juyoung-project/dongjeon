package app.dongjeon.domain.leaflet.repository;

import app.dongjeon.domain.leaflet.entity.LeafletReview;
import app.dongjeon.domain.leaflet.entity.LeafletReviewStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface LeafletReviewRepository extends JpaRepository<LeafletReview, Integer> {

    List<LeafletReview> findAllByLeaflet_IdInOrderByIdDesc(Collection<Integer> leafletIds);

    List<LeafletReview> findAllByStatusInAndReviewedAtGreaterThanEqual(Collection<LeafletReviewStatus> statuses,
                                                                       LocalDateTime from);

    Optional<LeafletReview> findFirstByLeaflet_IdAndStatusOrderByIdDesc(Integer leafletId, LeafletReviewStatus status);

    // 심사 대기 목록. 정지된 가게와 삭제된 전단은 뺀다.
    @Query("""
            select r from LeafletReview r
            join fetch r.leaflet l join fetch l.store s join fetch l.category
            where r.status = app.dongjeon.domain.leaflet.entity.LeafletReviewStatus.PENDING
              and l.status = app.dongjeon.domain.leaflet.entity.LeafletStatus.PENDING
              and l.deletedAt is null
              and s.status = app.dongjeon.domain.store.entity.StoreStatus.ACTIVE
            order by r.requestedAt, r.id
            """)
    List<LeafletReview> findReviewQueue();

    // 엔티티를 올리지 않고 전단 id 만 읽는다. 잠금 전 일반 읽기의 결과는 스냅샷이라 상태 판단에 쓰지 않는다.
    @Query("select r.leaflet.id from LeafletReview r where r.id = :id")
    Optional<Integer> findLeafletIdById(@Param("id") Integer id);

    // 전단 잠금 뒤 심사 상태를 판단하는 읽기. 일반 읽기는 REPEATABLE READ 스냅샷의 낡은 행을 줄 수 있어 잠금 읽기로 최신 행을 얻는다.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from LeafletReview r where r.id = :id")
    Optional<LeafletReview> findByIdForUpdate(@Param("id") Integer id);
}
