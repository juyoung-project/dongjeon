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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AdminStoreSuggestionServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 11, 15, 0);
    private static final String DUNSAN = "3017011200";
    private static final String WOLPYEONG = "3017011300";

    private StoreSuggestionRepository suggestionRepository;
    private RegionRepository regionRepository;
    private AdminStoreSuggestionService service;
    private int nextId = 1;

    @BeforeEach
    void setUp() {
        suggestionRepository = mock(StoreSuggestionRepository.class);
        regionRepository = mock(RegionRepository.class);
        Clock clock = Clock.fixed(NOW.atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        service = new AdminStoreSuggestionService(suggestionRepository, regionRepository, clock);
        when(regionRepository.findAllById(anyCollection())).thenReturn(List.of(
                Region.builder().code(DUNSAN).sido("대전광역시").sigungu("서구").dong("둔산동").build()));
    }

    private StoreSuggestion suggestion(String region, String name, String memo, StoreSuggestionStatus status,
                                       LocalDateTime createdAt) {
        StoreSuggestion result = StoreSuggestion.builder().regionCode(region).storeName(name).memo(memo)
                .deviceId("d").build();
        ReflectionTestUtils.setField(result, "id", nextId++);
        ReflectionTestUtils.setField(result, "createdAt", createdAt);
        ReflectionTestUtils.setField(result, "status", status);
        return result;
    }

    // 저장소는 최근 추천 순으로 돌려준다.
    private void stubAll(StoreSuggestion... rows) {
        List<StoreSuggestion> sorted = new ArrayList<>(List.of(rows));
        sorted.sort(Comparator.comparing(StoreSuggestion::getCreatedAt).reversed());
        when(suggestionRepository.findAllByOrderByCreatedAtDescIdDesc()).thenReturn(sorted);
    }

    @Test
    void getStoreSuggestionList_groupsByNormalizedName() {
        stubAll(
                suggestion(DUNSAN, "둔산 마트", null, StoreSuggestionStatus.RECEIVED, NOW.minusHours(5)),
                suggestion(DUNSAN, "둔산마트", null, StoreSuggestionStatus.RECEIVED, NOW.minusHours(3)),
                suggestion(DUNSAN, "ABC", null, StoreSuggestionStatus.RECEIVED, NOW.minusHours(2)),
                suggestion(DUNSAN, "abc", null, StoreSuggestionStatus.RECEIVED, NOW.minusHours(1)));

        List<SuggestionStoreGroupResponse> stores = service.getStoreSuggestionList(null).get(0).stores();

        assertThat(stores).hasSize(2);
        SuggestionStoreGroupResponse mart = stores.stream().filter(s -> s.normalizedName().equals("둔산마트"))
                .findFirst().orElseThrow();
        assertThat(mart.name()).isEqualTo("둔산마트");
        assertThat(mart.count()).isEqualTo(2);
        assertThat(mart.firstSuggestedAt()).isEqualTo(NOW.minusHours(5));
        assertThat(mart.lastSuggestedAt()).isEqualTo(NOW.minusHours(3));
        assertThat(stores).extracting(SuggestionStoreGroupResponse::normalizedName).contains("abc");
    }

    @Test
    void getStoreSuggestionList_splitsByStatus() {
        stubAll(
                suggestion(DUNSAN, "둔산마트", null, StoreSuggestionStatus.RECEIVED, NOW.minusHours(2)),
                suggestion(DUNSAN, "둔산마트", null, StoreSuggestionStatus.CONTACTED, NOW.minusHours(1)));

        List<SuggestionStoreGroupResponse> stores = service.getStoreSuggestionList(null).get(0).stores();

        assertThat(stores).extracting(SuggestionStoreGroupResponse::status)
                .containsExactlyInAnyOrder(StoreSuggestionStatus.RECEIVED, StoreSuggestionStatus.CONTACTED);
    }

    @Test
    void getStoreSuggestionList_filtersByStatus() {
        when(suggestionRepository.findAllByStatusOrderByCreatedAtDescIdDesc(StoreSuggestionStatus.RECEIVED))
                .thenReturn(List.of(suggestion(DUNSAN, "둔산마트", null, StoreSuggestionStatus.RECEIVED, NOW)));

        assertThat(service.getStoreSuggestionList(StoreSuggestionStatus.RECEIVED)).hasSize(1);
    }

    @Test
    void getStoreSuggestionList_ordersRegionsAndStores() {
        stubAll(
                suggestion(WOLPYEONG, "월평빵집", null, StoreSuggestionStatus.RECEIVED, NOW.minusMinutes(1)),
                suggestion(DUNSAN, "둔산마트", null, StoreSuggestionStatus.RECEIVED, NOW.minusHours(4)),
                suggestion(DUNSAN, "둔산학원", null, StoreSuggestionStatus.RECEIVED, NOW.minusHours(3)),
                suggestion(DUNSAN, "둔산학원", null, StoreSuggestionStatus.RECEIVED, NOW.minusHours(2)));

        List<SuggestionRegionGroupResponse> result = service.getStoreSuggestionList(null);

        assertThat(result).extracting(SuggestionRegionGroupResponse::regionCode).containsExactly(DUNSAN, WOLPYEONG);
        assertThat(result.get(0).count()).isEqualTo(3);
        assertThat(result.get(0).stores()).extracting(SuggestionStoreGroupResponse::name)
                .containsExactly("둔산학원", "둔산마트");
    }

    @Test
    void getStoreSuggestionList_tieBreaksRegionsByLatest() {
        stubAll(
                suggestion(DUNSAN, "둔산마트", null, StoreSuggestionStatus.RECEIVED, NOW.minusHours(4)),
                suggestion(WOLPYEONG, "월평빵집", null, StoreSuggestionStatus.RECEIVED, NOW.minusHours(1)));

        assertThat(service.getStoreSuggestionList(null)).extracting(SuggestionRegionGroupResponse::regionCode)
                .containsExactly(WOLPYEONG, DUNSAN);
    }

    @Test
    void getStoreSuggestionList_memosRecentFirstWithoutBlank() {
        stubAll(
                suggestion(DUNSAN, "둔산마트", "처음 메모", StoreSuggestionStatus.RECEIVED, NOW.minusHours(3)),
                suggestion(DUNSAN, "둔산마트", null, StoreSuggestionStatus.RECEIVED, NOW.minusHours(2)),
                suggestion(DUNSAN, "둔산마트", "나중 메모", StoreSuggestionStatus.RECEIVED, NOW.minusHours(1)));

        assertThat(service.getStoreSuggestionList(null).get(0).stores().get(0).memos())
                .containsExactly("나중 메모", "처음 메모");
    }

    @Test
    void getStoreSuggestionList_regionName() {
        stubAll(
                suggestion(DUNSAN, "둔산마트", null, StoreSuggestionStatus.RECEIVED, NOW.minusHours(2)),
                suggestion(WOLPYEONG, "월평빵집", null, StoreSuggestionStatus.RECEIVED, NOW.minusHours(3)));

        assertThat(service.getStoreSuggestionList(null)).extracting(SuggestionRegionGroupResponse::regionName)
                .containsExactly("서구 둔산동", WOLPYEONG);
    }

    @Test
    void getStoreSuggestionList_empty() {
        stubAll();

        assertThat(service.getStoreSuggestionList(null)).isEmpty();
    }

    @Test
    void changeStoreSuggestionStatus_changesAllRows() {
        StoreSuggestion a = suggestion(DUNSAN, "둔산 마트", null, StoreSuggestionStatus.RECEIVED, NOW.minusHours(2));
        StoreSuggestion b = suggestion(DUNSAN, "둔산마트", null, StoreSuggestionStatus.RECEIVED, NOW.minusHours(1));
        StoreSuggestion other = suggestion(DUNSAN, "둔산학원", null, StoreSuggestionStatus.RECEIVED, NOW);
        when(suggestionRepository.findAllByRegionCodeAndStatus(DUNSAN, StoreSuggestionStatus.RECEIVED))
                .thenReturn(List.of(a, b, other));

        service.changeStoreSuggestionStatus(9, new SuggestionStatusChangeRequest(
                DUNSAN, "둔산마트", StoreSuggestionStatus.RECEIVED, StoreSuggestionStatus.CONTACTED));

        assertThat(List.of(a, b)).allSatisfy(s -> {
            assertThat(s.getStatus()).isEqualTo(StoreSuggestionStatus.CONTACTED);
            assertThat(s.getHandledBy()).isEqualTo(9);
            assertThat(s.getHandledAt()).isEqualTo(NOW);
        });
        assertThat(other.getStatus()).isEqualTo(StoreSuggestionStatus.RECEIVED);
        assertThat(other.getHandledBy()).isNull();
    }

    @Test
    void changeStoreSuggestionStatus_noRows_conflict() {
        when(suggestionRepository.findAllByRegionCodeAndStatus(DUNSAN, StoreSuggestionStatus.RECEIVED))
                .thenReturn(List.of(suggestion(DUNSAN, "둔산학원", null, StoreSuggestionStatus.RECEIVED, NOW)));

        assertThatThrownBy(() -> service.changeStoreSuggestionStatus(9, new SuggestionStatusChangeRequest(
                DUNSAN, "둔산마트", StoreSuggestionStatus.RECEIVED, StoreSuggestionStatus.CONTACTED)))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.SUGGESTION_ALREADY_CHANGED);
    }
}
