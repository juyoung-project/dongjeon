package app.dongjeon.domain.region.service;

import app.dongjeon.domain.region.dto.RegionResponse;
import app.dongjeon.domain.region.entity.Region;
import app.dongjeon.domain.region.repository.RegionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RegionServiceTest {

    @Mock private RegionRepository regionRepository;

    @InjectMocks
    private RegionService regionService;

    @Test
    void getServiceRegions_returnsActiveRegionsInRepositoryOrder() {
        when(regionRepository.findAllByActiveTrueAndDeletedAtIsNullOrderBySidoAscSigunguAscDongAsc())
                .thenReturn(List.of(
                        Region.builder().code("3020011100").sido("대전광역시").sigungu("유성구").dong("봉명동").build(),
                        Region.builder().code("3611010100").sido("세종특별자치시").dong("반곡동").build()));

        List<RegionResponse> regions = regionService.getServiceRegions();

        assertThat(regions).containsExactly(
                new RegionResponse("3020011100", "대전광역시", "유성구", "봉명동"),
                new RegionResponse("3611010100", "세종특별자치시", null, "반곡동"));
    }

    @Test
    void getOpenRegionList_returnsOpenRegions() {
        when(regionRepository.findAllByOpenTrueAndActiveTrueAndDeletedAtIsNullOrderBySidoAscSigunguAscDongAsc())
                .thenReturn(List.of(
                        Region.builder().code("3020011100").sido("대전광역시").sigungu("유성구").dong("봉명동").build()));

        assertThat(regionService.getOpenRegionList())
                .containsExactly(new RegionResponse("3020011100", "대전광역시", "유성구", "봉명동"));
    }
}
