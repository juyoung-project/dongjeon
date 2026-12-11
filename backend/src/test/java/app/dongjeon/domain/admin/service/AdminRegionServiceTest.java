package app.dongjeon.domain.admin.service;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import app.dongjeon.domain.admin.dto.OpenRegionResponse;
import app.dongjeon.domain.admin.dto.RegionSearchItemResponse;
import app.dongjeon.domain.leaflet.repository.LeafletRepository;
import app.dongjeon.domain.leaflet.repository.RegionLeafletCount;
import app.dongjeon.domain.region.entity.Region;
import app.dongjeon.domain.region.repository.RegionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AdminRegionServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 11, 15, 0);
    private static final String BONGMYEONG = "3020011100";
    private static final String GUNG = "3020012700";

    private RegionRepository regionRepository;
    private LeafletRepository leafletRepository;
    private AdminRegionService service;

    @BeforeEach
    void setUp() {
        regionRepository = mock(RegionRepository.class);
        leafletRepository = mock(LeafletRepository.class);
        Clock clock = Clock.fixed(NOW.atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        service = new AdminRegionService(regionRepository, leafletRepository, clock);
    }

    private Region region(String code, String dong, boolean open) {
        Region region = Region.builder().code(code).sido("대전광역시").sigungu("유성구").dong(dong).build();
        ReflectionTestUtils.setField(region, "active", true);
        ReflectionTestUtils.setField(region, "open", open);
        return region;
    }

    @Test
    void getOpenRegionList_withLiveCounts() {
        when(regionRepository.findAllByOpenTrueAndActiveTrueAndDeletedAtIsNullOrderBySidoAscSigunguAscDongAsc())
                .thenReturn(List.of(region(BONGMYEONG, "봉명동", true), region(GUNG, "궁동", true)));
        when(leafletRepository.countVisibleByRegionCodes(List.of(BONGMYEONG, GUNG), NOW))
                .thenReturn(List.of(new RegionLeafletCount(BONGMYEONG, 3L)));

        List<OpenRegionResponse> result = service.getOpenRegionList();

        assertThat(result).extracting(OpenRegionResponse::code).containsExactly(BONGMYEONG, GUNG);
        assertThat(result).extracting(OpenRegionResponse::liveLeafletCount).containsExactly(3L, 0L);
    }

    @Test
    void getOpenRegionList_empty() {
        when(regionRepository.findAllByOpenTrueAndActiveTrueAndDeletedAtIsNullOrderBySidoAscSigunguAscDongAsc())
                .thenReturn(List.of());

        assertThat(service.getOpenRegionList()).isEmpty();
        verifyNoInteractions(leafletRepository);
    }

    @Test
    void searchRegionList_trimsAndLimits() {
        when(regionRepository.searchSelectableRegions("봉명", PageRequest.of(0, AdminRegionService.SEARCH_LIMIT)))
                .thenReturn(List.of(region(BONGMYEONG, "봉명동", true)));

        List<RegionSearchItemResponse> result = service.searchRegionList(" 봉 명 ");

        assertThat(result).singleElement().satisfies(item -> {
            assertThat(item.code()).isEqualTo(BONGMYEONG);
            assertThat(item.open()).isTrue();
        });
    }

    @Test
    void searchRegionList_invalidKeyword_badRequest() {
        for (String keyword : new String[]{null, "  ", "가".repeat(21)}) {
            assertThatThrownBy(() -> service.searchRegionList(keyword))
                    .isInstanceOf(ApiException.class)
                    .extracting("errorType").isEqualTo(ErrorType.INVALID_REQUEST);
        }
        verifyNoInteractions(regionRepository);
    }

    @Test
    void changeRegionOpen_opensAndCloses() {
        Region region = region(BONGMYEONG, "봉명동", false);
        when(regionRepository.findByCodeAndActiveTrueAndDeletedAtIsNull(BONGMYEONG)).thenReturn(Optional.of(region));

        service.changeRegionOpen(BONGMYEONG, true);
        assertThat(region.isOpen()).isTrue();

        service.changeRegionOpen(BONGMYEONG, false);
        assertThat(region.isOpen()).isFalse();
    }

    @Test
    void changeRegionOpen_notSelectable_notFound() {
        when(regionRepository.findByCodeAndActiveTrueAndDeletedAtIsNull(any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.changeRegionOpen("9999999999", true))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.REGION_NOT_FOUND);
    }

    @Test
    void getOpenRegionList_usesSameCodesForCount() {
        when(regionRepository.findAllByOpenTrueAndActiveTrueAndDeletedAtIsNullOrderBySidoAscSigunguAscDongAsc())
                .thenReturn(List.of(region(BONGMYEONG, "봉명동", true)));
        when(leafletRepository.countVisibleByRegionCodes(any(), any())).thenReturn(List.of());

        service.getOpenRegionList();

        verify(leafletRepository).countVisibleByRegionCodes(List.of(BONGMYEONG), NOW);
    }
}
