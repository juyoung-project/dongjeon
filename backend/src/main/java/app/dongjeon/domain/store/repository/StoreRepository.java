package app.dongjeon.domain.store.repository;

import app.dongjeon.domain.store.entity.Store;
import jakarta.persistence.LockModeType;
import app.dongjeon.domain.store.entity.StoreStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface StoreRepository extends JpaRepository<Store, Integer> {
    boolean existsByBusinessNo(String businessNo);

    // 사장님 API 의 가게 소유 확인. 다른 회원의 가게와 지운 가게는 없는 가게와 같게 빈 값이다.
    Optional<Store> findByIdAndUser_IdAndDeletedAtIsNull(Integer id, Integer userId);

    List<Store> findAllByUser_IdAndDeletedAtIsNullOrderByIdAsc(Integer userId);

    long countByUser_IdAndDeletedAtIsNull(Integer userId);

    long countByCreatedAtGreaterThanEqualAndDeletedAtIsNull(LocalDateTime from);

    // 가게 상태를 판단하거나 바꾸는 쓰기용. 잠금 읽기는 스냅샷이 아닌 최신 행을 돌려준다.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Store s where s.id = :id and s.deletedAt is null")
    Optional<Store> findByIdForUpdate(@Param("id") Integer id);

    // 사장님 수정이 관리자 정지와 겹쳐도 정지 상태를 덮어쓰지 않도록 수정 시 잠금 읽기로 가져온다.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Store s where s.id = :id and s.user.id = :userId and s.deletedAt is null")
    Optional<Store> findOwnedByIdForUpdate(@Param("id") Integer id, @Param("userId") Integer userId);

    // keyword 가 null 이면 이름 조건을 두지 않는다. businessNo 는 정규화된 사업자번호일 때만 채운다.
    @Query(value = """
            select s from Store s join fetch s.user
            where s.deletedAt is null
              and (:keyword is null or s.name like concat('%', :keyword, '%') or s.businessNo = :businessNo)
              and (:status is null or s.status = :status)
            order by s.id desc
            """,
            countQuery = """
                    select count(s) from Store s
                    where s.deletedAt is null
                      and (:keyword is null or s.name like concat('%', :keyword, '%') or s.businessNo = :businessNo)
                      and (:status is null or s.status = :status)
                    """)
    Page<Store> searchStores(@Param("keyword") String keyword, @Param("businessNo") String businessNo,
                             @Param("status") StoreStatus status, Pageable pageable);
}
