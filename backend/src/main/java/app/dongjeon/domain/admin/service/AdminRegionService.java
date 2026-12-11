package app.dongjeon.domain.admin.service;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import app.dongjeon.domain.admin.dto.OpenRegionResponse;
import app.dongjeon.domain.admin.dto.RegionSearchItemResponse;
import app.dongjeon.domain.leaflet.repository.LeafletRepository;
import app.dongjeon.domain.leaflet.repository.RegionLeafletCount;
import app.dongjeon.domain.region.entity.Region;
import app.dongjeon.domain.region.repository.RegionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

// 오픈 동네 관리. 닫아도 이미 게시된 전단은 끝날 때까지 보인다.
@Service
@RequiredArgsConstructor
public class AdminRegionService {

    static final int SEARCH_LIMIT = 30;
    private static final int KEYWORD_MAX = 20;

    private final RegionRepository regionRepository;
    private final LeafletRepository leafletRepository;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<OpenRegionResponse> getOpenRegionList() {
        List<Region> regions =
                regionRepository.findAllByOpenTrueAndActiveTrueAndDeletedAtIsNullOrderBySidoAscSigunguAscDongAsc();
        if (regions.isEmpty()) {
            return List.of();
        }
        Map<String, Long> counts = leafletRepository
                .countVisibleByRegionCodes(regions.stream().map(Region::getCode).toList(), LocalDateTime.now(clock))
                .stream()
                .collect(Collectors.toMap(RegionLeafletCount::regionCode, RegionLeafletCount::count));
        return regions.stream()
                .map(r -> new OpenRegionResponse(r.getCode(), r.getSido(), r.getSigungu(), r.getDong(),
                        counts.getOrDefault(r.getCode(), 0L)))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RegionSearchItemResponse> searchRegionList(String keyword) {
        String normalized = keyword == null ? "" : keyword.replaceAll("\\s+", "");
        if (normalized.isEmpty() || normalized.length() > KEYWORD_MAX) {
            throw new ApiException(ErrorType.INVALID_REQUEST);
        }
        return regionRepository.searchSelectableRegions(normalized, PageRequest.of(0, SEARCH_LIMIT)).stream()
                .map(RegionSearchItemResponse::from)
                .toList();
    }

    @Transactional
    public void changeRegionOpen(String code, boolean open) {
        Region region = regionRepository.findByCodeAndActiveTrueAndDeletedAtIsNull(code)
                .orElseThrow(() -> new ApiException(ErrorType.REGION_NOT_FOUND));
        region.changeOpen(open);
    }
}
