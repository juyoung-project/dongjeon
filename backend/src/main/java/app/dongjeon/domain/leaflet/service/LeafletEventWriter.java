package app.dongjeon.domain.leaflet.service;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import app.dongjeon.domain.leaflet.dto.LeafletEventRequest;
import app.dongjeon.domain.leaflet.entity.Leaflet;
import app.dongjeon.domain.leaflet.entity.LeafletEvent;
import app.dongjeon.domain.leaflet.entity.LeafletEventType;
import app.dongjeon.domain.leaflet.entity.Platform;
import app.dongjeon.domain.leaflet.repository.LeafletEventRepository;
import app.dongjeon.domain.leaflet.repository.LeafletRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class LeafletEventWriter {

    // leaflet_events.distance_m 은 SMALLINT UNSIGNED
    private static final int MAX_DISTANCE_M = 65535;

    private final LeafletEventRepository leafletEventRepository;
    private final LeafletRepository leafletRepository;
    private final Clock clock;

    // saveAndFlush 로 유니크 키 위반이 커밋이 아니라 이 호출에서 드러나게 한다.
    @Transactional
    public void writeEvent(Integer userIdOrNull, LeafletEventRequest request) {
        String eventId = request.eventId().toString();
        if (leafletEventRepository.existsByEventId(eventId)) {
            return;
        }
        LocalDateTime now = LocalDateTime.now(clock);
        Leaflet leaflet = leafletRepository.findVisibleById(request.leafletId(), now)
                .orElseThrow(() -> new ApiException(ErrorType.LEAFLET_NOT_FOUND));

        String deviceId = request.deviceId().toString();
        // view_count 는 같은 기기·전단의 오늘 첫 VIEW 에서만 올린다. 기록은 늘 남긴다.
        if (request.eventType() == LeafletEventType.VIEW && !leafletEventRepository
                .existsByLeafletIdAndDeviceIdAndEventTypeAndOccurredAtGreaterThanEqual(
                        leaflet.getId(), deviceId, LeafletEventType.VIEW, LocalDate.now(clock).atStartOfDay())) {
            leafletRepository.incrementViewCount(leaflet.getId());
        }
        leafletEventRepository.saveAndFlush(LeafletEvent.builder()
                .eventId(eventId)
                .leafletId(leaflet.getId())
                .storeId(leaflet.getStore().getId())
                .eventType(request.eventType())
                .deviceId(deviceId)
                .userId(userIdOrNull)
                .source(request.source())
                .distanceM(roundDistance(request.distanceM()))
                .platform(Platform.WEB)
                .build());
    }

    // 저장 API 가 자기 트랜잭션 안에서 SAVE·UNSAVE 를 남길 때 쓴다.
    public void writeSaveEvent(Integer userId, Leaflet leaflet, LeafletEventType type, String deviceId) {
        leafletEventRepository.saveAndFlush(LeafletEvent.builder()
                .eventId(UUID.randomUUID().toString())
                .leafletId(leaflet.getId())
                .storeId(leaflet.getStore().getId())
                .eventType(type)
                .deviceId(deviceId)
                .userId(userId)
                .platform(Platform.WEB)
                .build());
    }

    private Integer roundDistance(Integer distanceM) {
        if (distanceM == null || distanceM < 0) {
            return null;
        }
        long rounded = Math.round(distanceM / 100.0) * 100;
        return rounded > MAX_DISTANCE_M ? null : (int) rounded;
    }
}
