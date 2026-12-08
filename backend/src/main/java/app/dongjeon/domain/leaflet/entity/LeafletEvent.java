package app.dongjeon.domain.leaflet.entity;

import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

import static lombok.AccessLevel.PROTECTED;

// 노출/조회/클릭 원본 기록. 쓰기 성능과 90일 삭제를 위해 FK 없이 id 만 둔다.
@Entity
@Getter
@NoArgsConstructor(access = PROTECTED)
@EntityListeners(AuditingEntityListener.class)
@Table(name = "leaflet_events")
public class LeafletEvent {

    // 쌓이는 양이 많아 BIGINT 를 쓴다.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 앱이 만든 UUID. 재전송된 같은 이벤트를 유니크 키로 걸러낸다.
    @Column(name = "event_id", updatable = false)
    private String eventId;

    @Column(name = "leaflet_id")
    private Integer leafletId;

    @Column(name = "store_id")
    private Integer storeId;

    @Column(name = "event_type")
    @Enumerated(EnumType.STRING)
    private LeafletEventType eventType;

    // 익명 기기 ID (UUID)
    @Column(name = "device_id")
    private String deviceId;

    @Column(name = "user_id")
    private Integer userId;

    @Column
    @Enumerated(EnumType.STRING)
    private LeafletEventSource source;

    // 가게까지 거리, 100m 단위로 반올림한 값
    @Column(name = "distance_m")
    private Integer distanceM;

    @Column
    @Enumerated(EnumType.STRING)
    private Platform platform;

    @CreatedDate
    @Column(name = "occurred_at", updatable = false)
    private LocalDateTime occurredAt;

    @Builder
    public LeafletEvent(String eventId, Integer leafletId, Integer storeId, LeafletEventType eventType,
                        String deviceId, Integer userId, LeafletEventSource source, Integer distanceM,
                        Platform platform) {
        this.eventId = eventId;
        this.leafletId = leafletId;
        this.storeId = storeId;
        this.eventType = eventType;
        this.deviceId = deviceId;
        this.userId = userId;
        this.source = source;
        this.distanceM = distanceM;
        this.platform = platform;
    }
}
