package app.dongjeon.domain.admin.service;

import app.dongjeon.domain.admin.dto.AdminDashboardResponse;
import app.dongjeon.domain.leaflet.entity.LeafletEventType;
import app.dongjeon.domain.leaflet.entity.LeafletReview;
import app.dongjeon.domain.leaflet.entity.LeafletReviewStatus;
import app.dongjeon.domain.leaflet.repository.EventTypeCount;
import app.dongjeon.domain.leaflet.repository.LeafletEventRepository;
import app.dongjeon.domain.leaflet.repository.LeafletIssueRepository;
import app.dongjeon.domain.leaflet.repository.LeafletRepository;
import app.dongjeon.domain.leaflet.repository.LeafletReviewRepository;
import app.dongjeon.domain.store.repository.StoreRepository;
import app.dongjeon.domain.suggestion.entity.StoreSuggestionStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminDashboardService {

    private static final int ACTIVITY_DAYS = 7;
    private static final int REVIEW_DAYS = 30;
    private static final Set<LeafletEventType> EVENT_TYPES = Set.of(LeafletEventType.VIEW, LeafletEventType.SAVE,
            LeafletEventType.CALL, LeafletEventType.DIRECTIONS, LeafletEventType.SHARE);
    private static final Set<LeafletReviewStatus> HANDLED = Set.of(LeafletReviewStatus.APPROVED,
            LeafletReviewStatus.REJECTED);

    private final LeafletRepository leafletRepository;
    private final LeafletReviewRepository reviewRepository;
    private final LeafletIssueRepository issueRepository;
    private final LeafletEventRepository eventRepository;
    private final StoreRepository storeRepository;
    private final AdminStoreSuggestionService suggestionService;
    private final AdminRegionService regionService;
    private final Clock clock;

    // 처리할 일은 각 화면 목록을 그대로 세어 메뉴 배지와 숫자가 어긋나지 않게 한다.
    @Transactional(readOnly = true)
    public AdminDashboardResponse getDashboard() {
        LocalDateTime now = LocalDateTime.now(clock);
        int pending = reviewRepository.findReviewQueue().size();
        int issueLeaflets = (int) issueRepository.findIssueQueue().stream()
                .map(issue -> issue.getLeaflet().getId()).distinct().count();
        int suggestionStores = suggestionService.getStoreSuggestionList(StoreSuggestionStatus.RECEIVED).stream()
                .mapToInt(group -> group.stores().size()).sum();

        LocalDateTime activityFrom = now.minusDays(ACTIVITY_DAYS);
        Map<LeafletEventType, Long> events = eventRepository.countByTypeSince(EVENT_TYPES, activityFrom).stream()
                .collect(Collectors.toMap(EventTypeCount::eventType, EventTypeCount::count));

        List<LeafletReview> reviews = reviewRepository.findAllByStatusInAndReviewedAtGreaterThanEqual(
                HANDLED, now.minusDays(REVIEW_DAYS));
        Long averageMinutes = reviews.isEmpty() ? null : Math.round(reviews.stream()
                .mapToLong(r -> Duration.between(r.getRequestedAt(), r.getReviewedAt()).toMinutes())
                .average().orElseThrow());
        Double rejectRate = reviews.isEmpty() ? null
                : (double) reviews.stream().filter(r -> r.getStatus() == LeafletReviewStatus.REJECTED).count()
                / reviews.size();

        return new AdminDashboardResponse(pending, issueLeaflets, suggestionStores,
                leafletRepository.countVisible(now),
                storeRepository.countByCreatedAtGreaterThanEqualAndDeletedAtIsNull(activityFrom),
                events.getOrDefault(LeafletEventType.VIEW, 0L),
                events.getOrDefault(LeafletEventType.SAVE, 0L),
                events.getOrDefault(LeafletEventType.CALL, 0L),
                events.getOrDefault(LeafletEventType.DIRECTIONS, 0L),
                events.getOrDefault(LeafletEventType.SHARE, 0L),
                reviews.size(), averageMinutes, rejectRate,
                regionService.getOpenRegionList());
    }
}
