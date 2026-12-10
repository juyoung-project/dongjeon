package app.dongjeon.domain.leaflet.service;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import app.dongjeon.domain.leaflet.entity.Leaflet;
import app.dongjeon.domain.leaflet.entity.LeafletEventType;
import app.dongjeon.domain.leaflet.entity.LeafletSave;
import app.dongjeon.domain.leaflet.repository.LeafletRepository;
import app.dongjeon.domain.leaflet.repository.LeafletSaveRepository;
import app.dongjeon.domain.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class LeafletSaveWriter {

    private final LeafletSaveRepository saveRepository;
    private final LeafletRepository leafletRepository;
    private final UserRepository userRepository;
    private final LeafletEventWriter leafletEventWriter;
    private final Clock clock;

    // saveAndFlush 로 유니크 키 위반이 커밋이 아니라 이 호출에서 드러나게 한다.
    @Transactional
    public void saveLeaflet(Integer userId, Integer leafletId, String deviceId) {
        Leaflet leaflet = leafletRepository.findVisibleById(leafletId, LocalDateTime.now(clock))
                .orElseThrow(() -> new ApiException(ErrorType.LEAFLET_NOT_FOUND));
        if (saveRepository.findByUser_IdAndLeaflet_Id(userId, leafletId).isPresent()) {
            return;
        }
        // 삽입이 전단 행에 공유 잠금을 먼저 잡으면 동시 저장끼리 배타 잠금을 기다리며 교착하므로 카운터 갱신을 앞에 둔다.
        leafletRepository.incrementSaveCount(leafletId);
        saveRepository.saveAndFlush(LeafletSave.builder()
                .leaflet(leaflet)
                .user(userRepository.getReferenceById(userId))
                .build());
        leafletEventWriter.writeSaveEvent(userId, leaflet, LeafletEventType.SAVE, deviceId);
    }

    // 마감·정지된 전단의 저장도 지울 수 있어야 하므로 게시 중 조건을 보지 않는다.
    @Transactional
    public void unsaveLeaflet(Integer userId, Integer leafletId, String deviceId) {
        saveRepository.findByUser_IdAndLeaflet_Id(userId, leafletId).ifPresent(save -> {
            Leaflet leaflet = save.getLeaflet();
            if (saveRepository.deleteByUserIdAndLeafletId(userId, leafletId) == 0) {
                return;
            }
            leafletRepository.decrementSaveCount(leafletId);
            leafletEventWriter.writeSaveEvent(userId, leaflet, LeafletEventType.UNSAVE, deviceId);
        });
    }
}
