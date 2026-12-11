package app.dongjeon.domain.leaflet.service;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import app.dongjeon.domain.leaflet.dto.LeafletIssueCreateRequest;
import app.dongjeon.domain.leaflet.entity.Leaflet;
import app.dongjeon.domain.leaflet.entity.LeafletIssue;
import app.dongjeon.domain.leaflet.entity.LeafletIssueReason;
import app.dongjeon.domain.leaflet.repository.LeafletIssueRepository;
import app.dongjeon.domain.leaflet.repository.LeafletRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class LeafletIssueService {

    private final LeafletIssueRepository issueRepository;
    private final LeafletRepository leafletRepository;
    private final Clock clock;

    // 같은 기기의 중복은 조회로만 막는다. 동시 요청으로 두 행이 생겨도 관리자가 전단 단위로 한 번에 처리하므로 유니크 인덱스를 두지 않는다.
    @Transactional
    public void createIssue(Integer userIdOrNull, Integer leafletId, String deviceId, LeafletIssueCreateRequest request) {
        String normalizedDeviceId = DeviceIds.normalize(deviceId);
        String detail = StringUtils.hasText(request.detail()) ? request.detail() : null;
        if (request.reason() == LeafletIssueReason.ETC && detail == null) {
            throw new ApiException(ErrorType.ISSUE_DETAIL_REQUIRED);
        }
        Leaflet leaflet = leafletRepository.findVisibleById(leafletId, LocalDateTime.now(clock))
                .orElseThrow(() -> new ApiException(ErrorType.LEAFLET_NOT_FOUND));
        if (issueRepository.existsByLeaflet_IdAndDeviceId(leafletId, normalizedDeviceId)) {
            throw new ApiException(ErrorType.ISSUE_ALREADY_REPORTED);
        }
        issueRepository.save(LeafletIssue.builder()
                .leaflet(leaflet)
                .userId(userIdOrNull)
                .deviceId(normalizedDeviceId)
                .reasonCode(request.reason())
                .detail(detail)
                .build());
    }
}
