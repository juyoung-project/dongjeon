package app.dongjeon.domain.leaflet.service;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import app.dongjeon.domain.category.entity.Category;
import app.dongjeon.domain.leaflet.dto.EndedLeafletResponse;
import app.dongjeon.domain.leaflet.dto.LeafletCardResponse;
import app.dongjeon.domain.leaflet.dto.LeafletDetailResponse;
import app.dongjeon.domain.leaflet.dto.LeafletSort;
import app.dongjeon.domain.leaflet.entity.Leaflet;
import app.dongjeon.domain.leaflet.entity.LeafletAttachment;
import app.dongjeon.domain.leaflet.repository.LeafletAttachmentRepository;
import app.dongjeon.domain.leaflet.repository.LeafletRepository;
import app.dongjeon.domain.leaflet.repository.LeafletSaveRepository;
import app.dongjeon.domain.region.entity.Region;
import app.dongjeon.domain.region.repository.RegionRepository;
import app.dongjeon.domain.store.entity.Store;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.Query;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class PublicLeafletServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 10, 12, 0);
    private static final String REGION = "3017010100";
    private static final double STORE_LAT = 36.3504;
    private static final double STORE_LNG = 127.3845;

    private LeafletRepository leafletRepository;
    private LeafletAttachmentRepository attachmentRepository;
    private LeafletSaveRepository saveRepository;
    private RegionRepository regionRepository;
    private PublicLeafletService service;

    @BeforeEach
    void setUp() {
        leafletRepository = mock(LeafletRepository.class);
        attachmentRepository = mock(LeafletAttachmentRepository.class);
        saveRepository = mock(LeafletSaveRepository.class);
        Clock clock = Clock.fixed(NOW.atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        regionRepository = mock(RegionRepository.class);
        service = new PublicLeafletService(leafletRepository, attachmentRepository, saveRepository, regionRepository,
                clock);
    }

    private Leaflet leaflet(int id, String title, LocalDateTime endAt, String storeName, String categoryCode,
                            String categoryName, double lat, double lng) {
        Store store = Store.builder().name(storeName).phone("0421234567").businessHours("09:00-18:00")
                .roadAddress("대전 서구 둔산로 1").addressDetail("2층")
                .latitude(BigDecimal.valueOf(lat)).longitude(BigDecimal.valueOf(lng)).build();
        Leaflet leaflet = Leaflet.builder().store(store).category(new Category(categoryCode, categoryName, null, 1))
                .title(title).summary("요약 " + title).description("설명").linkUrl("https://example.com")
                .startAt(NOW.minusDays(1)).endAt(endAt).build();
        ReflectionTestUtils.setField(leaflet, "id", id);
        return leaflet;
    }

    private Leaflet leaflet(int id, String title, LocalDateTime endAt) {
        return leaflet(id, title, endAt, "가게" + id, "CAFE", "카페", STORE_LAT, STORE_LNG);
    }

    private void stubList(Leaflet... leaflets) {
        when(leafletRepository.findVisibleByRegionCode(eq(REGION), any())).thenReturn(List.of(leaflets));
    }

    private List<LeafletCardResponse> list(String categoryCode, String keyword, LeafletSort sort, Double lat, Double lng) {
        return service.getLeafletList(null, REGION, categoryCode, keyword, sort, lat, lng);
    }

    private List<Integer> ids(List<LeafletCardResponse> cards) {
        return cards.stream().map(LeafletCardResponse::id).toList();
    }

    private void assertBadRequest(Runnable call, ErrorType type) {
        assertThatThrownBy(call::run).isInstanceOf(ApiException.class).extracting("errorType").isEqualTo(type);
    }

    @Test
    void getLeafletList_dueSort_endAtAscThenIdDesc() {
        stubList(leaflet(1, "a", NOW.plusDays(3)), leaflet(2, "b", NOW.plusDays(1)), leaflet(3, "c", NOW.plusDays(1)));

        assertThat(ids(list(null, null, LeafletSort.DUE, null, null))).containsExactly(3, 2, 1);
    }

    @Test
    void getLeafletList_nearSort_distanceAscThenEndAt() {
        stubList(leaflet(1, "far", NOW.plusDays(1), "far", "CAFE", "카페", STORE_LAT + 0.05, STORE_LNG),
                leaflet(2, "nearLate", NOW.plusDays(5), "n2", "CAFE", "카페", STORE_LAT + 0.01, STORE_LNG),
                leaflet(3, "nearSoon", NOW.plusDays(2), "n3", "CAFE", "카페", STORE_LAT + 0.01, STORE_LNG));

        assertThat(ids(list(null, null, LeafletSort.NEAR, STORE_LAT, STORE_LNG))).containsExactly(3, 2, 1);
    }

    @Test
    void getLeafletList_nearWithoutLocation_badRequest() {
        assertBadRequest(() -> list(null, null, LeafletSort.NEAR, null, null), ErrorType.LEAFLET_LOCATION_REQUIRED);
    }

    @Test
    void getLeafletList_onlyLat_badRequest() {
        assertBadRequest(() -> list(null, null, LeafletSort.DUE, 36.0, null), ErrorType.INVALID_REQUEST);
        assertBadRequest(() -> list(null, null, LeafletSort.DUE, null, 127.0), ErrorType.INVALID_REQUEST);
    }

    @Test
    void getLeafletList_latOutOfRange_badRequest() {
        assertBadRequest(() -> list(null, null, LeafletSort.DUE, 90.1, 127.0), ErrorType.INVALID_REQUEST);
        assertBadRequest(() -> list(null, null, LeafletSort.DUE, 36.0, -180.1), ErrorType.INVALID_REQUEST);
    }

    @Test
    void getLeafletList_distanceRoundedTo10m() {
        // 위도 0.0111도 차이는 약 1234.3m
        stubList(leaflet(1, "a", NOW.plusDays(1), "s", "CAFE", "카페", STORE_LAT + 0.0111, STORE_LNG));

        assertThat(list(null, null, LeafletSort.DUE, STORE_LAT, STORE_LNG).get(0).distanceM()).isEqualTo(1230);
    }

    @Test
    void getLeafletList_cardCarriesStoreIdAndCoordinate() {
        Leaflet leaflet = leaflet(1, "a", NOW.plusDays(1));
        ReflectionTestUtils.setField(leaflet.getStore(), "id", 31);
        stubList(leaflet);

        LeafletCardResponse card = list(null, null, LeafletSort.DUE, null, null).get(0);

        // 지도 보기가 같은 가게 전단을 핀 하나로 묶고 가게 위치에 찍는다.
        assertThat(card.storeId()).isEqualTo(31);
        assertThat(card.latitude()).isEqualByComparingTo(BigDecimal.valueOf(STORE_LAT));
        assertThat(card.longitude()).isEqualByComparingTo(BigDecimal.valueOf(STORE_LNG));
    }

    @Test
    void getLeafletList_storeWithoutCoordinate_nullCoordinate() {
        Leaflet leaflet = leaflet(1, "a", NOW.plusDays(1));
        ReflectionTestUtils.setField(leaflet.getStore(), "latitude", null);
        ReflectionTestUtils.setField(leaflet.getStore(), "longitude", null);
        stubList(leaflet);

        LeafletCardResponse card = list(null, null, LeafletSort.DUE, null, null).get(0);

        assertThat(card.latitude()).isNull();
        assertThat(card.longitude()).isNull();
    }

    @Test
    void getLeafletList_noLocation_distanceNull() {
        stubList(leaflet(1, "a", NOW.plusDays(1)));

        assertThat(list(null, null, LeafletSort.DUE, null, null).get(0).distanceM()).isNull();
    }

    @Test
    void getLeafletList_categoryFilter() {
        stubList(leaflet(1, "a", NOW.plusDays(1), "s1", "CAFE", "카페", STORE_LAT, STORE_LNG),
                leaflet(2, "b", NOW.plusDays(1), "s2", "FOOD", "음식점", STORE_LAT, STORE_LNG));

        assertThat(ids(list("FOOD", null, LeafletSort.DUE, null, null))).containsExactly(2);
    }

    @Test
    void getLeafletList_keywordMatchesStoreAndCategoryName_caseInsensitive() {
        stubList(leaflet(1, "a", NOW.plusDays(1), "Bakery House", "CAFE", "카페", STORE_LAT, STORE_LNG),
                leaflet(2, "b", NOW.plusDays(1), "s2", "FOOD", "음식점", STORE_LAT, STORE_LNG),
                leaflet(3, "c", NOW.plusDays(1), "s3", "CAFE", "카페", STORE_LAT, STORE_LNG));

        assertThat(ids(list(null, "  BAKERY ", LeafletSort.DUE, null, null))).containsExactly(1);
        assertThat(ids(list(null, "음식", LeafletSort.DUE, null, null))).containsExactly(2);
        assertThat(ids(list(null, "요약 c", LeafletSort.DUE, null, null))).containsExactly(3);
    }

    @Test
    void getLeafletList_keyword31Chars_badRequest() {
        assertBadRequest(() -> list(null, "a".repeat(31), LeafletSort.DUE, null, null), ErrorType.INVALID_REQUEST);
    }

    @Test
    void getLeafletList_blankKeyword_ignored() {
        stubList(leaflet(1, "a", NOW.plusDays(1)));

        assertThat(ids(list(null, "   ", LeafletSort.DUE, null, null))).containsExactly(1);
    }

    @Test
    void getLeafletList_capsAt100() {
        List<Leaflet> many = new ArrayList<>();
        for (int i = 1; i <= 120; i++) {
            many.add(leaflet(i, "t" + i, NOW.plusHours(i)));
        }
        when(leafletRepository.findVisibleByRegionCode(eq(REGION), any())).thenReturn(many);

        List<LeafletCardResponse> cards = list(null, null, LeafletSort.DUE, null, null);

        assertThat(cards).hasSize(100);
        assertThat(cards.get(0).id()).isEqualTo(1);
        assertThat(cards.get(99).id()).isEqualTo(100);
    }

    @Test
    void getLeafletList_loggedIn_marksSaved() {
        stubList(leaflet(1, "a", NOW.plusDays(1)), leaflet(2, "b", NOW.plusDays(2)));
        when(saveRepository.findLeafletIdsByUserIdAndLeafletIdIn(eq(7), anyCollection())).thenReturn(Set.of(2));

        List<LeafletCardResponse> cards = service.getLeafletList(7, REGION, null, null, LeafletSort.DUE, null, null);

        assertThat(cards).extracting(LeafletCardResponse::saved).containsExactly(false, true);
    }

    @Test
    void getLeafletList_anonymous_savedFalse() {
        stubList(leaflet(1, "a", NOW.plusDays(1)));

        assertThat(list(null, null, LeafletSort.DUE, null, null).get(0).saved()).isFalse();
        verifyNoInteractions(saveRepository);
    }

    @Test
    void getLeafletList_coverImage_firstBySortOrder() {
        Leaflet leaflet = leaflet(1, "a", NOW.plusDays(1));
        stubList(leaflet);
        when(attachmentRepository.findAllByLeaflet_IdInAndDeletedAtIsNullOrderBySortOrderAsc(anyCollection()))
                .thenReturn(List.of(attachment(leaflet, "a/1.jpg"), attachment(leaflet, "a/2.jpg")));

        assertThat(list(null, null, LeafletSort.DUE, null, null).get(0).coverImageUrl()).isEqualTo("/files/a/1.jpg");
    }

    @Test
    void getLeafletList_boundaryTimes() {
        stubList();

        list(null, null, LeafletSort.DUE, null, null);

        verify(leafletRepository).findVisibleByRegionCode(REGION, NOW);
        for (String name : List.of("findVisibleByRegionCode", "findVisibleById")) {
            assertThat(jpqlOf(name)).contains("l.startAt <= :now and l.endAt >= :now");
        }
    }

    private String jpqlOf(String methodName) {
        return java.util.Arrays.stream(LeafletRepository.class.getMethods())
                .filter(m -> m.getName().equals(methodName)).findFirst().orElseThrow()
                .getAnnotation(Query.class).value();
    }

    @Test
    void getLeaflet_notVisible_notFound() {
        when(leafletRepository.findVisibleById(eq(9), any())).thenReturn(Optional.empty());

        assertBadRequest(() -> service.getLeaflet(null, 9, null, null), ErrorType.LEAFLET_NOT_FOUND);
        verify(leafletRepository).findVisibleById(9, NOW);
    }

    @Test
    void getLeaflet_imagesInOrder_andAddress() {
        Leaflet leaflet = leaflet(1, "a", NOW.plusDays(1));
        when(leafletRepository.findVisibleById(eq(1), any())).thenReturn(Optional.of(leaflet));
        when(attachmentRepository.findAllByLeaflet_IdInAndDeletedAtIsNullOrderBySortOrderAsc(anyCollection()))
                .thenReturn(List.of(attachment(leaflet, "a/1.jpg"), attachment(leaflet, "a/2.jpg")));
        when(saveRepository.findLeafletIdsByUserIdAndLeafletIdIn(eq(7), anyCollection())).thenReturn(Set.of(1));

        LeafletDetailResponse detail = service.getLeaflet(7, 1, STORE_LAT, STORE_LNG);

        assertThat(detail.imageUrls()).containsExactly("/files/a/1.jpg", "/files/a/2.jpg");
        assertThat(detail.storeAddress()).isEqualTo("대전 서구 둔산로 1 2층");
        assertThat(detail.categoryName()).isEqualTo("카페");
        assertThat(detail.distanceM()).isZero();
        assertThat(detail.saved()).isTrue();
        assertThat(detail.latitude()).isEqualByComparingTo(BigDecimal.valueOf(STORE_LAT));
    }

    private Leaflet endedLeaflet() {
        Leaflet ended = leaflet(1, "지난 행사", NOW.minusDays(1), "둔산마트", "MART", "마트", STORE_LAT, STORE_LNG);
        ReflectionTestUtils.setField(ended.getStore(), "id", 30);
        ReflectionTestUtils.setField(ended.getStore(), "regionCode", REGION);
        when(leafletRepository.findEndedById(eq(1), eq(NOW))).thenReturn(Optional.of(ended));
        return ended;
    }

    @Test
    void getEndedLeaflet_returnsStoreRegionAndLiveLeaflets() {
        endedLeaflet();
        Leaflet live = leaflet(2, "이번 주 행사", NOW.plusDays(2));
        when(leafletRepository.findVisibleByStoreId(30, NOW)).thenReturn(List.of(live));
        when(attachmentRepository.findAllByLeaflet_IdInAndDeletedAtIsNullOrderBySortOrderAsc(List.of(2)))
                .thenReturn(List.of(attachment(live, "leaflets/2/a.jpg")));
        when(regionRepository.findAllByCodeInAndActiveTrueAndDeletedAtIsNull(List.of(REGION))).thenReturn(List.of(
                Region.builder().code(REGION).sido("대전광역시").sigungu("서구").dong("둔산동").build()));

        EndedLeafletResponse result = service.getEndedLeaflet(1);

        assertThat(result.storeName()).isEqualTo("둔산마트");
        assertThat(result.region().dong()).isEqualTo("둔산동");
        assertThat(result.storeLeaflets()).extracting(LeafletCardResponse::id).containsExactly(2);
        assertThat(result.storeLeaflets().get(0).coverImageUrl()).isNotNull();
        assertThat(result.storeLeaflets().get(0).saved()).isFalse();
    }

    @Test
    void getEndedLeaflet_limitsLiveLeaflets() {
        endedLeaflet();
        List<Leaflet> many = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            many.add(leaflet(100 + i, "행사" + i, NOW.plusDays(i + 1)));
        }
        when(leafletRepository.findVisibleByStoreId(30, NOW)).thenReturn(many);
        when(attachmentRepository.findAllByLeaflet_IdInAndDeletedAtIsNullOrderBySortOrderAsc(anyCollection()))
                .thenReturn(List.of());

        assertThat(service.getEndedLeaflet(1).storeLeaflets()).hasSize(PublicLeafletService.MAX_ENDED_STORE_LEAFLETS);
    }

    @Test
    void getEndedLeaflet_inactiveRegion_nullRegion() {
        endedLeaflet();
        when(leafletRepository.findVisibleByStoreId(30, NOW)).thenReturn(List.of());
        when(regionRepository.findAllByCodeInAndActiveTrueAndDeletedAtIsNull(List.of(REGION)))
                .thenReturn(Collections.emptyList());

        EndedLeafletResponse result = service.getEndedLeaflet(1);

        assertThat(result.region()).isNull();
        assertThat(result.storeLeaflets()).isEmpty();
    }

    @Test
    void getEndedLeaflet_hiddenOrMissing_notFound() {
        when(leafletRepository.findEndedById(eq(9), any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getEndedLeaflet(9))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.LEAFLET_NOT_FOUND);
    }

    private LeafletAttachment attachment(Leaflet leaflet, String path) {
        return LeafletAttachment.builder().leaflet(leaflet).filePath(path).build();
    }
}
