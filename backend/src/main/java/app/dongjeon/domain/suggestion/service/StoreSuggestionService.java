package app.dongjeon.domain.suggestion.service;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import app.dongjeon.domain.leaflet.service.DeviceIds;
import app.dongjeon.domain.region.repository.RegionRepository;
import app.dongjeon.domain.suggestion.dto.StoreSuggestionCreateRequest;
import app.dongjeon.domain.suggestion.entity.StoreSuggestion;
import app.dongjeon.domain.suggestion.repository.StoreSuggestionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class StoreSuggestionService {

    // 로그인 없이 받으므로 한 기기가 목록을 도배하지 않게 하루 건수를 막는다. 내용이 가게 이름뿐이라 저장소를 지워 넘는 경우는 허용한다.
    private static final int DAILY_LIMIT_PER_DEVICE = 5;

    private final StoreSuggestionRepository suggestionRepository;
    private final RegionRepository regionRepository;
    private final Clock clock;

    @Transactional
    public void createStoreSuggestion(Integer userIdOrNull, String deviceId, StoreSuggestionCreateRequest request) {
        String normalizedDeviceId = DeviceIds.normalize(deviceId);
        String storeName = request.storeName().strip();
        if (storeName.isEmpty()) {
            throw new ApiException(ErrorType.SUGGESTION_STORE_NAME_REQUIRED);
        }
        String memo = StringUtils.hasText(request.memo()) ? request.memo().strip() : null;
        if (regionRepository.countByCodeInAndActiveTrueAndDeletedAtIsNull(List.of(request.regionCode())) == 0) {
            throw new ApiException(ErrorType.SUGGESTION_REGION_INVALID);
        }
        long todayCount = suggestionRepository.countByDeviceIdAndCreatedAtGreaterThanEqual(
                normalizedDeviceId, LocalDate.now(clock).atStartOfDay());
        if (todayCount >= DAILY_LIMIT_PER_DEVICE) {
            throw new ApiException(ErrorType.SUGGESTION_DAILY_LIMIT);
        }
        suggestionRepository.save(StoreSuggestion.builder()
                .regionCode(request.regionCode())
                .storeName(storeName)
                .memo(memo)
                .userId(userIdOrNull)
                .deviceId(normalizedDeviceId)
                .build());
    }
}
