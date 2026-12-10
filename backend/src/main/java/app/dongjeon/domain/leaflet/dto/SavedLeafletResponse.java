package app.dongjeon.domain.leaflet.dto;

import app.dongjeon.domain.leaflet.entity.LeafletPhase;

// visible 이 false 인 저장은 목록에 남기되 상세로 보내지 않는다(마감·정지 등).
public record SavedLeafletResponse(LeafletCardResponse leaflet, LeafletPhase phase, boolean visible) {
}
