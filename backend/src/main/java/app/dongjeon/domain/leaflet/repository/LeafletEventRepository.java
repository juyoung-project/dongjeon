package app.dongjeon.domain.leaflet.repository;

import app.dongjeon.domain.leaflet.entity.LeafletEvent;
import app.dongjeon.domain.leaflet.entity.LeafletEventType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface LeafletEventRepository extends JpaRepository<LeafletEvent, Long> {

    boolean existsByEventId(String eventId);

    boolean existsByLeafletIdAndDeviceIdAndEventTypeAndOccurredAtGreaterThanEqual(
            Integer leafletId, String deviceId, LeafletEventType type, LocalDateTime from);

    // 관리자 대시보드. occurred_at 단독 인덱스가 없어 표를 훑는다. 90일 보관이라 초기 양에서는 문제없다.
    @Query("""
            select new app.dongjeon.domain.leaflet.repository.EventTypeCount(e.eventType, count(e))
            from LeafletEvent e
            where e.eventType in :types and e.occurredAt >= :from
            group by e.eventType
            """)
    List<EventTypeCount> countByTypeSince(@Param("types") Collection<LeafletEventType> types,
                                          @Param("from") LocalDateTime from);

    // idx_leaflet_events_store (store_id, occurred_at) 범위 조회. 날짜별 집계는 호출한 쪽에서 한다.
    @Query("""
            select new app.dongjeon.domain.leaflet.repository.EventStatsRow(e.eventType, e.occurredAt)
            from LeafletEvent e
            where e.storeId = :storeId and e.eventType in :types
              and e.occurredAt >= :from and e.occurredAt < :to
            """)
    List<EventStatsRow> findEventStatsRows(@Param("storeId") Integer storeId,
                                           @Param("types") Collection<LeafletEventType> types,
                                           @Param("from") LocalDateTime from,
                                           @Param("to") LocalDateTime to);
}
