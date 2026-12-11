package app.dongjeon.domain.leaflet.service;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import app.dongjeon.common.geo.GeoDistance;
import app.dongjeon.domain.leaflet.dto.EndedLeafletResponse;
import app.dongjeon.domain.leaflet.dto.LeafletCardResponse;
import app.dongjeon.domain.leaflet.dto.LeafletDetailResponse;
import app.dongjeon.domain.leaflet.dto.LeafletImageResponse;
import app.dongjeon.domain.leaflet.dto.LeafletSort;
import app.dongjeon.domain.leaflet.entity.Leaflet;
import app.dongjeon.domain.leaflet.entity.LeafletAttachment;
import app.dongjeon.domain.leaflet.repository.LeafletAttachmentRepository;
import app.dongjeon.domain.leaflet.repository.LeafletRepository;
import app.dongjeon.domain.leaflet.repository.LeafletSaveRepository;
import app.dongjeon.domain.region.dto.RegionResponse;
import app.dongjeon.domain.region.repository.RegionRepository;
import app.dongjeon.domain.store.entity.Store;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

// 로그인 없이 보는 게시 중 전단 목록·상세. 사용자 좌표는 거리 계산에만 쓰고 저장하거나 로그에 남기지 않는다.
@Service
@RequiredArgsConstructor
public class PublicLeafletService {

    static final int MAX_LIST_SIZE = 100;
    static final int MAX_KEYWORD_LENGTH = 30;
    // 마감 안내 화면에 이어 보여 줄 같은 가게 전단 수
    static final int MAX_ENDED_STORE_LEAFLETS = 10;

    private final LeafletRepository leafletRepository;
    private final LeafletAttachmentRepository attachmentRepository;
    private final LeafletSaveRepository saveRepository;
    private final RegionRepository regionRepository;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<LeafletCardResponse> getLeafletList(Integer userIdOrNull, String regionCode, String categoryCode,
                                                    String keyword, LeafletSort sort, Double lat, Double lng) {
        validateLocation(lat, lng);
        LeafletSort effectiveSort = sort == null ? LeafletSort.DUE : sort;
        if (effectiveSort == LeafletSort.NEAR && lat == null) {
            throw new ApiException(ErrorType.LEAFLET_LOCATION_REQUIRED);
        }
        String normalizedKeyword = normalizeKeyword(keyword);

        List<Candidate> candidates = leafletRepository.findVisibleByRegionCode(regionCode, LocalDateTime.now(clock)).stream()
                .filter(l -> categoryCode == null || categoryCode.isBlank() || categoryCode.equals(l.getCategory().getCode()))
                .filter(matchesKeyword(normalizedKeyword))
                .map(l -> new Candidate(l, distanceOf(l.getStore(), lat, lng)))
                .sorted(comparatorOf(effectiveSort))
                .limit(MAX_LIST_SIZE)
                .toList();
        if (candidates.isEmpty()) {
            return List.of();
        }

        List<Integer> ids = candidates.stream().map(c -> c.leaflet().getId()).toList();
        Map<Integer, String> coverUrls = findCoverUrls(ids);
        Set<Integer> savedIds = findSavedIds(userIdOrNull, ids);
        return candidates.stream()
                .map(c -> toCard(c, coverUrls.get(c.leaflet().getId()), savedIds.contains(c.leaflet().getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public EndedLeafletResponse getEndedLeaflet(Integer leafletId) {
        LocalDateTime now = LocalDateTime.now(clock);
        Leaflet leaflet = leafletRepository.findEndedById(leafletId, now)
                .orElseThrow(() -> new ApiException(ErrorType.LEAFLET_NOT_FOUND));
        Store store = leaflet.getStore();
        RegionResponse region = regionRepository
                .findAllByCodeInAndActiveTrueAndDeletedAtIsNull(List.of(store.getRegionCode())).stream()
                .findFirst().map(RegionResponse::from).orElse(null);

        List<Leaflet> live = leafletRepository.findVisibleByStoreId(store.getId(), now).stream()
                .limit(MAX_ENDED_STORE_LEAFLETS)
                .toList();
        Map<Integer, String> coverUrls = live.isEmpty() ? Map.of() : findCoverUrls(live.stream().map(Leaflet::getId).toList());
        List<LeafletCardResponse> cards = live.stream()
                .map(l -> LeafletCardResponse.of(l, coverUrls.get(l.getId()), null, false))
                .toList();
        return new EndedLeafletResponse(store.getName(), region, cards);
    }

    @Transactional(readOnly = true)
    public LeafletDetailResponse getLeaflet(Integer userIdOrNull, Integer leafletId, Double lat, Double lng) {
        validateLocation(lat, lng);
        Leaflet leaflet = leafletRepository.findVisibleById(leafletId, LocalDateTime.now(clock))
                .orElseThrow(() -> new ApiException(ErrorType.LEAFLET_NOT_FOUND));
        Store store = leaflet.getStore();
        List<String> imageUrls = attachmentRepository
                .findAllByLeaflet_IdInAndDeletedAtIsNullOrderBySortOrderAsc(List.of(leafletId)).stream()
                .map(a -> LeafletImageResponse.urlOf(a.getFilePath()))
                .toList();
        boolean saved = findSavedIds(userIdOrNull, List.of(leafletId)).contains(leafletId);
        return new LeafletDetailResponse(leaflet.getId(), leaflet.getCategory().getCode(), leaflet.getCategory().getName(),
                leaflet.getTitle(), leaflet.getSummary(), leaflet.getDescription(), leaflet.getLinkUrl(),
                leaflet.getStartAt(), leaflet.getEndAt(), imageUrls, roundedDistance(distanceOf(store, lat, lng)),
                saved, leaflet.getSaveCount(), store.getName(), store.getPhone(), addressOf(store),
                store.getBusinessHours(), store.getLatitude(), store.getLongitude());
    }

    private void validateLocation(Double lat, Double lng) {
        if ((lat == null) != (lng == null)) {
            throw new ApiException(ErrorType.INVALID_REQUEST);
        }
        if (lat != null && !(Math.abs(lat) <= 90 && Math.abs(lng) <= 180)) {
            throw new ApiException(ErrorType.INVALID_REQUEST);
        }
    }

    private String normalizeKeyword(String keyword) {
        if (keyword == null) {
            return null;
        }
        String trimmed = keyword.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        if (trimmed.length() > MAX_KEYWORD_LENGTH) {
            throw new ApiException(ErrorType.INVALID_REQUEST);
        }
        return trimmed.toLowerCase(Locale.ROOT);
    }

    private Predicate<Leaflet> matchesKeyword(String keyword) {
        if (keyword == null) {
            return l -> true;
        }
        return l -> contains(l.getTitle(), keyword) || contains(l.getSummary(), keyword)
                || contains(l.getStore().getName(), keyword) || contains(l.getCategory().getName(), keyword);
    }

    private boolean contains(String text, String lowerKeyword) {
        return text != null && text.toLowerCase(Locale.ROOT).contains(lowerKeyword);
    }

    // 가게 좌표가 비어 있으면 거리를 알 수 없다.
    private Double distanceOf(Store store, Double lat, Double lng) {
        if (lat == null || store.getLatitude() == null || store.getLongitude() == null) {
            return null;
        }
        return GeoDistance.calculateMeters(lat, lng, store.getLatitude().doubleValue(), store.getLongitude().doubleValue());
    }

    private Integer roundedDistance(Double meters) {
        return meters == null ? null : (int) (Math.round(meters / 10.0) * 10);
    }

    private Comparator<Candidate> comparatorOf(LeafletSort sort) {
        Comparator<Candidate> due = Comparator.<Candidate, LocalDateTime>comparing(c -> c.leaflet().getEndAt())
                .thenComparing(c -> c.leaflet().getId(), Comparator.reverseOrder());
        if (sort == LeafletSort.NEAR) {
            return Comparator.<Candidate, Double>comparing(Candidate::distanceMeters, Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(c -> c.leaflet().getEndAt())
                    .thenComparing(c -> c.leaflet().getId(), Comparator.reverseOrder());
        }
        return due;
    }

    private Map<Integer, String> findCoverUrls(List<Integer> leafletIds) {
        Map<Integer, String> covers = new LinkedHashMap<>();
        for (LeafletAttachment a : attachmentRepository.findAllByLeaflet_IdInAndDeletedAtIsNullOrderBySortOrderAsc(leafletIds)) {
            covers.putIfAbsent(a.getLeaflet().getId(), LeafletImageResponse.urlOf(a.getFilePath()));
        }
        return covers;
    }

    private Set<Integer> findSavedIds(Integer userIdOrNull, List<Integer> leafletIds) {
        if (userIdOrNull == null) {
            return Set.of();
        }
        return saveRepository.findLeafletIdsByUserIdAndLeafletIdIn(userIdOrNull, leafletIds).stream()
                .collect(Collectors.toSet());
    }

    private LeafletCardResponse toCard(Candidate c, String coverUrl, boolean saved) {
        return LeafletCardResponse.of(c.leaflet(), coverUrl, roundedDistance(c.distanceMeters()), saved);
    }

    private String addressOf(Store store) {
        String detail = store.getAddressDetail();
        return detail == null || detail.isBlank() ? store.getRoadAddress() : store.getRoadAddress() + " " + detail;
    }

    private record Candidate(Leaflet leaflet, Double distanceMeters) {
    }
}
