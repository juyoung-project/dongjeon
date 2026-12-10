package app.dongjeon.domain.leaflet.service;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import app.dongjeon.domain.leaflet.dto.LeafletCardResponse;
import app.dongjeon.domain.leaflet.dto.LeafletImageResponse;
import app.dongjeon.domain.leaflet.dto.SavedLeafletResponse;
import app.dongjeon.domain.leaflet.entity.Leaflet;
import app.dongjeon.domain.leaflet.entity.LeafletAttachment;
import app.dongjeon.domain.leaflet.entity.LeafletPhase;
import app.dongjeon.domain.leaflet.entity.LeafletSave;
import app.dongjeon.domain.leaflet.repository.LeafletAttachmentRepository;
import app.dongjeon.domain.leaflet.repository.LeafletSaveRepository;
import app.dongjeon.domain.store.entity.Store;
import app.dongjeon.domain.store.entity.StoreStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

// 트랜잭션 밖에서 기기 ID 를 검증하고, 같은 사용자·전단의 동시 저장으로 생기는 유니크 키 위반은 이미 저장됨으로 본다.
@Service
@RequiredArgsConstructor
public class LeafletSaveService {

    private static final String SAVE_UNIQUE_KEY = "uq_leaflet_saves_user_leaflet";
    // UUID.fromString 은 "1-1-1-1-1" 같은 축약형도 받아서 형식을 직접 검사한다.
    private static final Pattern UUID_FORMAT =
            Pattern.compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");

    private final LeafletSaveWriter leafletSaveWriter;
    private final LeafletSaveRepository saveRepository;
    private final LeafletAttachmentRepository attachmentRepository;
    private final Clock clock;

    public void saveLeaflet(Integer userId, Integer leafletId, String deviceId) {
        String normalizedDeviceId = normalizeDeviceId(deviceId);
        try {
            leafletSaveWriter.saveLeaflet(userId, leafletId, normalizedDeviceId);
        } catch (DataIntegrityViolationException e) {
            if (!String.valueOf(e.getMostSpecificCause().getMessage()).contains(SAVE_UNIQUE_KEY)) {
                throw e;
            }
        }
    }

    public void unsaveLeaflet(Integer userId, Integer leafletId, String deviceId) {
        leafletSaveWriter.unsaveLeaflet(userId, leafletId, normalizeDeviceId(deviceId));
    }

    @Transactional(readOnly = true)
    public List<SavedLeafletResponse> getSavedLeafletList(Integer userId) {
        List<LeafletSave> saves = saveRepository.findAllByUser_IdAndLeaflet_DeletedAtIsNullOrderByIdDesc(userId);
        if (saves.isEmpty()) {
            return List.of();
        }
        LocalDateTime now = LocalDateTime.now(clock);
        Map<Integer, String> coverUrls = findCoverUrls(saves.stream().map(s -> s.getLeaflet().getId()).toList());
        return saves.stream().map(s -> {
            Leaflet leaflet = s.getLeaflet();
            // visible 은 LeafletRepository 의 게시 중 조건과 같아야 한다(phase LIVE + isOperating).
            LeafletPhase phase = leaflet.getPhase(now);
            return new SavedLeafletResponse(
                    LeafletCardResponse.of(leaflet, coverUrls.get(leaflet.getId()), null, true),
                    phase, phase == LeafletPhase.LIVE && isOperating(leaflet.getStore()));
        }).toList();
    }

    // 게시 중 조건 중 가게 쪽: 활성이고 삭제되지 않음. 전단 쪽은 phase 와 삭제 필터가 다룬다.
    // LeafletRepository 의 findVisibleByRegionCode·findVisibleById 와 같은 규칙이라 함께 바꾼다.
    private boolean isOperating(Store store) {
        return store.getStatus() == StoreStatus.ACTIVE && store.getDeletedAt() == null;
    }

    private String normalizeDeviceId(String deviceId) {
        if (deviceId == null || !UUID_FORMAT.matcher(deviceId).matches()) {
            throw new ApiException(ErrorType.INVALID_REQUEST);
        }
        return UUID.fromString(deviceId).toString();
    }

    private Map<Integer, String> findCoverUrls(List<Integer> leafletIds) {
        Map<Integer, String> covers = new LinkedHashMap<>();
        for (LeafletAttachment a : attachmentRepository.findAllByLeaflet_IdInAndDeletedAtIsNullOrderBySortOrderAsc(leafletIds)) {
            covers.putIfAbsent(a.getLeaflet().getId(), LeafletImageResponse.urlOf(a.getFilePath()));
        }
        return covers;
    }
}
