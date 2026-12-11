package app.dongjeon.domain.admin.service;

import app.dongjeon.domain.admin.dto.AdminDashboardResponse;
import app.dongjeon.domain.admin.dto.OpenRegionResponse;
import app.dongjeon.domain.admin.dto.SuggestionRegionGroupResponse;
import app.dongjeon.domain.admin.dto.SuggestionStoreGroupResponse;
import app.dongjeon.domain.leaflet.entity.Leaflet;
import app.dongjeon.domain.leaflet.entity.LeafletEventType;
import app.dongjeon.domain.leaflet.entity.LeafletIssue;
import app.dongjeon.domain.leaflet.entity.LeafletReview;
import app.dongjeon.domain.leaflet.entity.LeafletReviewStatus;
import app.dongjeon.domain.leaflet.repository.EventTypeCount;
import app.dongjeon.domain.leaflet.repository.LeafletEventRepository;
import app.dongjeon.domain.leaflet.repository.LeafletIssueRepository;
import app.dongjeon.domain.leaflet.repository.LeafletRepository;
import app.dongjeon.domain.leaflet.repository.LeafletReviewRepository;
import app.dongjeon.domain.store.repository.StoreRepository;
import app.dongjeon.domain.suggestion.entity.StoreSuggestionStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AdminDashboardServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 11, 15, 0);

    private LeafletRepository leafletRepository;
    private LeafletReviewRepository reviewRepository;
    private LeafletIssueRepository issueRepository;
    private LeafletEventRepository eventRepository;
    private StoreRepository storeRepository;
    private AdminStoreSuggestionService suggestionService;
    private AdminRegionService regionService;
    private AdminDashboardService service;

    @BeforeEach
    void setUp() {
        leafletRepository = mock(LeafletRepository.class);
        reviewRepository = mock(LeafletReviewRepository.class);
        issueRepository = mock(LeafletIssueRepository.class);
        eventRepository = mock(LeafletEventRepository.class);
        storeRepository = mock(StoreRepository.class);
        suggestionService = mock(AdminStoreSuggestionService.class);
        regionService = mock(AdminRegionService.class);
        Clock clock = Clock.fixed(NOW.atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        service = new AdminDashboardService(leafletRepository, reviewRepository, issueRepository, eventRepository,
                storeRepository, suggestionService, regionService, clock);
    }

    private Leaflet leaflet(int id) {
        Leaflet leaflet = Leaflet.builder().title("t").build();
        ReflectionTestUtils.setField(leaflet, "id", id);
        return leaflet;
    }

    private LeafletReview review(LeafletReviewStatus status, long minutes) {
        LeafletReview review = LeafletReview.builder().leaflet(leaflet(1)).requestedBy(1).build();
        ReflectionTestUtils.setField(review, "status", status);
        ReflectionTestUtils.setField(review, "requestedAt", NOW.minusDays(1));
        ReflectionTestUtils.setField(review, "reviewedAt", NOW.minusDays(1).plusMinutes(minutes));
        return review;
    }

    private SuggestionStoreGroupResponse store(String name) {
        return new SuggestionStoreGroupResponse(name, name, StoreSuggestionStatus.RECEIVED, 1, List.of(), NOW, NOW);
    }

    @Test
    void getDashboard_countsEverything() {
        when(reviewRepository.findReviewQueue()).thenReturn(List.of(
                LeafletReview.builder().leaflet(leaflet(1)).build(), LeafletReview.builder().leaflet(leaflet(2)).build()));
        when(issueRepository.findIssueQueue()).thenReturn(List.of(
                LeafletIssue.builder().leaflet(leaflet(5)).build(), LeafletIssue.builder().leaflet(leaflet(5)).build(),
                LeafletIssue.builder().leaflet(leaflet(6)).build()));
        when(suggestionService.getStoreSuggestionList(StoreSuggestionStatus.RECEIVED)).thenReturn(List.of(
                new SuggestionRegionGroupResponse("1", "a", 2, List.of(store("x"), store("y"))),
                new SuggestionRegionGroupResponse("2", "b", 1, List.of(store("z")))));
        when(leafletRepository.countVisible(NOW)).thenReturn(12L);
        when(storeRepository.countByCreatedAtGreaterThanEqualAndDeletedAtIsNull(NOW.minusDays(7))).thenReturn(3L);
        when(eventRepository.countByTypeSince(anyCollection(), any())).thenReturn(List.of(
                new EventTypeCount(LeafletEventType.VIEW, 100L), new EventTypeCount(LeafletEventType.SHARE, 4L)));
        when(reviewRepository.findAllByStatusInAndReviewedAtGreaterThanEqual(
                Set.of(LeafletReviewStatus.APPROVED, LeafletReviewStatus.REJECTED), NOW.minusDays(30)))
                .thenReturn(List.of(review(LeafletReviewStatus.APPROVED, 10), review(LeafletReviewStatus.APPROVED, 20),
                        review(LeafletReviewStatus.REJECTED, 30), review(LeafletReviewStatus.APPROVED, 40)));
        List<OpenRegionResponse> regions = List.of(new OpenRegionResponse("3020011100", "대전광역시", "유성구", "봉명동", 5));
        when(regionService.getOpenRegionList()).thenReturn(regions);

        AdminDashboardResponse result = service.getDashboard();

        assertThat(result.pendingReviewCount()).isEqualTo(2);
        assertThat(result.issueLeafletCount()).isEqualTo(2);
        assertThat(result.suggestionStoreCount()).isEqualTo(3);
        assertThat(result.liveLeafletCount()).isEqualTo(12);
        assertThat(result.newStoreCount()).isEqualTo(3);
        assertThat(result.viewCount()).isEqualTo(100);
        assertThat(result.shareCount()).isEqualTo(4);
        assertThat(result.saveCount()).isZero();
        assertThat(result.reviewCount()).isEqualTo(4);
        assertThat(result.averageReviewMinutes()).isEqualTo(25);
        assertThat(result.rejectRate()).isEqualTo(0.25);
        assertThat(result.regions()).isEqualTo(regions);
    }

    @Test
    void getDashboard_eventWindowIsSevenDays() {
        service.getDashboard();

        org.mockito.Mockito.verify(eventRepository).countByTypeSince(
                Set.of(LeafletEventType.VIEW, LeafletEventType.SAVE, LeafletEventType.CALL,
                        LeafletEventType.DIRECTIONS, LeafletEventType.SHARE),
                NOW.minusDays(7));
    }

    @Test
    void getDashboard_noReviews_nullRates() {
        AdminDashboardResponse result = service.getDashboard();

        assertThat(result.reviewCount()).isZero();
        assertThat(result.averageReviewMinutes()).isNull();
        assertThat(result.rejectRate()).isNull();
    }
}
