package app.dongjeon.domain.leaflet.entity;

// 화면 단계. 저장하지 않고 status 와 start_at, end_at 으로 계산한다.
public enum LeafletPhase {
    DRAFT,
    PENDING,
    REJECTED,
    SCHEDULED,
    LIVE,
    EXPIRED,
    HIDDEN;
}
