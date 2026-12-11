package app.dongjeon.domain.leaflet.service;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import app.dongjeon.domain.leaflet.dto.LeafletEventRequest;
import app.dongjeon.domain.leaflet.entity.LeafletEventSource;
import app.dongjeon.domain.leaflet.entity.LeafletEventType;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.util.Set;

// 트랜잭션 밖에서 검증하고, 같은 eventId 동시 재전송으로 생기는 유니크 키 위반은 중복으로 보고 넘긴다.
@Service
@RequiredArgsConstructor
public class LeafletEventService {

    // SAVE·UNSAVE 는 저장 API 가 서버에서 남기므로 받지 않는다.
    private static final Set<LeafletEventType> ACCEPTED_TYPES = Set.of(LeafletEventType.VIEW, LeafletEventType.CALL,
            LeafletEventType.DIRECTIONS, LeafletEventType.URL_CLICK, LeafletEventType.SHARE);
    // STORE_PAGE 는 가게 화면이 아직 없어 받지 않는다.
    private static final Set<LeafletEventSource> ACCEPTED_SOURCES = Set.of(LeafletEventSource.HOME,
            LeafletEventSource.CATEGORY, LeafletEventSource.SEARCH, LeafletEventSource.SAVED, LeafletEventSource.SHARE_LINK);

    private static final String EVENT_ID_UNIQUE_KEY = "uq_leaflet_events_event_id";

    private final LeafletEventWriter leafletEventWriter;

    public void recordLeafletEvent(Integer userIdOrNull, LeafletEventRequest request) {
        if (!ACCEPTED_TYPES.contains(request.eventType())
                || (request.source() != null && !ACCEPTED_SOURCES.contains(request.source()))) {
            throw new ApiException(ErrorType.INVALID_REQUEST);
        }
        try {
            leafletEventWriter.writeEvent(userIdOrNull, request);
        } catch (DataIntegrityViolationException e) {
            // 같은 eventId 가 이미 기록됨. 다른 제약 위반(NOT NULL 등)은 버그이므로 숨기지 않는다.
            if (!String.valueOf(e.getMostSpecificCause().getMessage()).contains(EVENT_ID_UNIQUE_KEY)) {
                throw e;
            }
        }
    }
}
