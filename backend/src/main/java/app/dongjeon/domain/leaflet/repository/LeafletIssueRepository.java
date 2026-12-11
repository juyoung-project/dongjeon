package app.dongjeon.domain.leaflet.repository;

import app.dongjeon.domain.leaflet.entity.LeafletIssue;
import app.dongjeon.domain.leaflet.entity.LeafletIssueStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

public interface LeafletIssueRepository extends JpaRepository<LeafletIssue, Integer> {

    boolean existsByLeaflet_IdAndDeviceId(Integer leafletId, String deviceId);

    // 관리자 신고 목록. 정지된 가게의 전단도 해제 뒤 판단이 필요해 포함한다.
    @Query("select i from LeafletIssue i join fetch i.leaflet l join fetch l.store join fetch l.category "
            + "where i.status = app.dongjeon.domain.leaflet.entity.LeafletIssueStatus.RECEIVED "
            + "and l.deletedAt is null order by i.createdAt asc, i.id asc")
    List<LeafletIssue> findIssueQueue();

    List<LeafletIssue> findAllByLeaflet_IdAndStatus(Integer leafletId, LeafletIssueStatus status);

    List<LeafletIssue> findAllByLeaflet_IdInAndStatusOrderByCreatedAtAscIdAsc(Collection<Integer> leafletIds,
                                                                             LeafletIssueStatus status);
}
