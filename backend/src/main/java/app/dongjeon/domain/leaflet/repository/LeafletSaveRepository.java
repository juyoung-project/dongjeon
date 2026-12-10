package app.dongjeon.domain.leaflet.repository;

import app.dongjeon.domain.leaflet.entity.LeafletSave;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface LeafletSaveRepository extends JpaRepository<LeafletSave, Integer> {

    @Query("select s.leaflet.id from LeafletSave s where s.user.id = :userId and s.leaflet.id in :leafletIds")
    Set<Integer> findLeafletIdsByUserIdAndLeafletIdIn(@Param("userId") Integer userId,
                                                      @Param("leafletIds") Collection<Integer> leafletIds);

    // 취소 경로가 지연 로딩 없이 전단·가게 id 를 쓰도록 함께 읽는다.
    @EntityGraph(attributePaths = {"leaflet", "leaflet.store"})
    Optional<LeafletSave> findByUser_IdAndLeaflet_Id(Integer userId, Integer leafletId);

    // 같은 저장을 동시에 취소해도 한쪽만 1 을 돌려받아 카운터가 두 번 줄지 않는다.
    @Modifying(flushAutomatically = true)
    @Query("delete from LeafletSave s where s.user.id = :userId and s.leaflet.id = :leafletId")
    int deleteByUserIdAndLeafletId(@Param("userId") Integer userId, @Param("leafletId") Integer leafletId);

    @EntityGraph(attributePaths = {"leaflet", "leaflet.store", "leaflet.category"})
    List<LeafletSave> findAllByUser_IdAndLeaflet_DeletedAtIsNullOrderByIdDesc(Integer userId);
}
