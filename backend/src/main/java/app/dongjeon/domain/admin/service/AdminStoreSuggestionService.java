package app.dongjeon.domain.admin.service;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import app.dongjeon.domain.admin.dto.SuggestionRegionGroupResponse;
import app.dongjeon.domain.admin.dto.SuggestionStatusChangeRequest;
import app.dongjeon.domain.admin.dto.SuggestionStoreGroupResponse;
import app.dongjeon.domain.region.entity.Region;
import app.dongjeon.domain.region.repository.RegionRepository;
import app.dongjeon.domain.suggestion.entity.StoreSuggestion;
import app.dongjeon.domain.suggestion.entity.StoreSuggestionStatus;
import app.dongjeon.domain.suggestion.repository.StoreSuggestionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminStoreSuggestionService {

    private static final Comparator<SuggestionStoreGroupResponse> STORE_ORDER =
            Comparator.comparingInt(SuggestionStoreGroupResponse::count).reversed()
                    .thenComparing(SuggestionStoreGroupResponse::lastSuggestedAt, Comparator.reverseOrder());

    private final StoreSuggestionRepository suggestionRepository;
    private final RegionRepository regionRepository;
    private final Clock clock;

    // 출시 전후 수백 건 이하로 보고 전부 읽어 서비스에서 묶는다.
    @Transactional(readOnly = true)
    public List<SuggestionRegionGroupResponse> getStoreSuggestionList(StoreSuggestionStatus statusOrNull) {
        List<StoreSuggestion> rows = statusOrNull == null
                ? suggestionRepository.findAllByOrderByCreatedAtDescIdDesc()
                : suggestionRepository.findAllByStatusOrderByCreatedAtDescIdDesc(statusOrNull);
        if (rows.isEmpty()) {
            return List.of();
        }
        // 최근 순으로 읽으므로 묶음의 첫 행이 가장 최근 추천이다.
        Map<String, Map<GroupKey, List<StoreSuggestion>>> byRegion = new LinkedHashMap<>();
        for (StoreSuggestion row : rows) {
            GroupKey key = new GroupKey(StoreSuggestion.normalizeName(row.getStoreName()), row.getStatus());
            byRegion.computeIfAbsent(row.getRegionCode(), k -> new LinkedHashMap<>())
                    .computeIfAbsent(key, k -> new ArrayList<>()).add(row);
        }
        Map<String, Region> regions = regionRepository.findAllById(byRegion.keySet()).stream()
                .collect(Collectors.toMap(Region::getCode, Function.identity()));

        return byRegion.entrySet().stream()
                .map(entry -> toRegionGroup(entry.getKey(), regions.get(entry.getKey()), entry.getValue()))
                .sorted(Comparator.comparingInt(SuggestionRegionGroupResponse::count).reversed()
                        .thenComparing(group -> group.stores().stream()
                                .map(SuggestionStoreGroupResponse::lastSuggestedAt)
                                .max(Comparator.naturalOrder()).orElseThrow(), Comparator.reverseOrder()))
                .toList();
    }

    // 두 관리자가 같은 묶음을 동시에 바꾸면 나중 값이 남는다. 사장님에게 영향이 없는 운영 메모라 잠그지 않는다.
    @Transactional
    public void changeStoreSuggestionStatus(Integer adminId, SuggestionStatusChangeRequest request) {
        List<StoreSuggestion> targets = suggestionRepository
                .findAllByRegionCodeAndStatus(request.regionCode(), request.fromStatus()).stream()
                .filter(row -> StoreSuggestion.normalizeName(row.getStoreName()).equals(request.normalizedName()))
                .toList();
        if (targets.isEmpty()) {
            throw new ApiException(ErrorType.SUGGESTION_ALREADY_CHANGED);
        }
        LocalDateTime now = LocalDateTime.now(clock);
        targets.forEach(row -> row.changeStatus(request.toStatus(), adminId, now));
    }

    private SuggestionRegionGroupResponse toRegionGroup(String regionCode, Region region,
                                                        Map<GroupKey, List<StoreSuggestion>> groups) {
        List<SuggestionStoreGroupResponse> stores = groups.entrySet().stream()
                .map(entry -> toStoreGroup(entry.getKey(), entry.getValue()))
                .sorted(STORE_ORDER)
                .toList();
        int count = stores.stream().mapToInt(SuggestionStoreGroupResponse::count).sum();
        return new SuggestionRegionGroupResponse(regionCode, regionNameOf(regionCode, region), count, stores);
    }

    private static SuggestionStoreGroupResponse toStoreGroup(GroupKey key, List<StoreSuggestion> rows) {
        StoreSuggestion latest = rows.get(0);
        List<String> memos = rows.stream().map(StoreSuggestion::getMemo).filter(Objects::nonNull).toList();
        return new SuggestionStoreGroupResponse(latest.getStoreName(), key.normalizedName(), key.status(), rows.size(),
                memos, rows.get(rows.size() - 1).getCreatedAt(), latest.getCreatedAt());
    }

    private static String regionNameOf(String regionCode, Region region) {
        if (region == null) {
            return regionCode;
        }
        return (region.getSigungu() != null ? region.getSigungu() : region.getSido()) + " " + region.getDong();
    }

    private record GroupKey(String normalizedName, StoreSuggestionStatus status) {
    }
}
