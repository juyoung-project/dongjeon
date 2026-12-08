package app.dongjeon.domain.leaflet.entity;

// 저장하는 처리 상태. 예약/게시 중/마감은 APPROVED 이면서 start_at, end_at 으로 계산한다.
public enum LeafletStatus {
    DRAFT,
    PENDING,
    APPROVED,
    REJECTED,
    HIDDEN;
}
