package app.dongjeon.domain.suggestion.service;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import app.dongjeon.domain.region.repository.RegionRepository;
import app.dongjeon.domain.suggestion.dto.StoreSuggestionCreateRequest;
import app.dongjeon.domain.suggestion.entity.StoreSuggestion;
import app.dongjeon.domain.suggestion.entity.StoreSuggestionStatus;
import app.dongjeon.domain.suggestion.repository.StoreSuggestionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StoreSuggestionServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 11, 15, 0);
    private static final String REGION = "3017011200";
    private static final String DEVICE_ID = "6F1D2C3E-1A2B-4C5D-8E9F-0A1B2C3D4E5F";
    private static final String NORMALIZED_DEVICE_ID = "6f1d2c3e-1a2b-4c5d-8e9f-0a1b2c3d4e5f";

    private StoreSuggestionRepository suggestionRepository;
    private RegionRepository regionRepository;
    private StoreSuggestionService service;

    @BeforeEach
    void setUp() {
        suggestionRepository = mock(StoreSuggestionRepository.class);
        regionRepository = mock(RegionRepository.class);
        Clock clock = Clock.fixed(NOW.atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        service = new StoreSuggestionService(suggestionRepository, regionRepository, clock);
        when(regionRepository.countByCodeInAndActiveTrueAndDeletedAtIsNull(List.of(REGION))).thenReturn(1L);
    }

    private StoreSuggestion saved() {
        ArgumentCaptor<StoreSuggestion> captor = ArgumentCaptor.forClass(StoreSuggestion.class);
        verify(suggestionRepository).save(captor.capture());
        return captor.getValue();
    }

    @Test
    void createStoreSuggestion_saves() {
        service.createStoreSuggestion(7, DEVICE_ID, new StoreSuggestionCreateRequest(REGION, "  둔산마트 ", "정육 코너가 좋아요"));

        StoreSuggestion suggestion = saved();
        assertThat(suggestion.getRegionCode()).isEqualTo(REGION);
        assertThat(suggestion.getStoreName()).isEqualTo("둔산마트");
        assertThat(suggestion.getMemo()).isEqualTo("정육 코너가 좋아요");
        assertThat(suggestion.getUserId()).isEqualTo(7);
        assertThat(suggestion.getDeviceId()).isEqualTo(NORMALIZED_DEVICE_ID);
        assertThat(suggestion.getStatus()).isEqualTo(StoreSuggestionStatus.RECEIVED);
    }

    @Test
    void createStoreSuggestion_blankMemoStoredAsNull() {
        service.createStoreSuggestion(7, DEVICE_ID, new StoreSuggestionCreateRequest(REGION, "둔산마트", "  "));

        assertThat(saved().getMemo()).isNull();
    }

    @Test
    void createStoreSuggestion_anonymous() {
        service.createStoreSuggestion(null, DEVICE_ID, new StoreSuggestionCreateRequest(REGION, "둔산마트", null));

        assertThat(saved().getUserId()).isNull();
    }

    @Test
    void createStoreSuggestion_blankNameRejected() {
        assertThatThrownBy(() -> service.createStoreSuggestion(null, DEVICE_ID,
                new StoreSuggestionCreateRequest(REGION, "   ", null)))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.SUGGESTION_STORE_NAME_REQUIRED);
        verify(suggestionRepository, never()).save(any());
    }

    @Test
    void createStoreSuggestion_inactiveRegionRejected() {
        when(regionRepository.countByCodeInAndActiveTrueAndDeletedAtIsNull(List.of(REGION))).thenReturn(0L);

        assertThatThrownBy(() -> service.createStoreSuggestion(null, DEVICE_ID,
                new StoreSuggestionCreateRequest(REGION, "둔산마트", null)))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.SUGGESTION_REGION_INVALID);
        verify(suggestionRepository, never()).save(any());
    }

    @Test
    void createStoreSuggestion_dailyLimit() {
        when(suggestionRepository.countByDeviceIdAndCreatedAtGreaterThanEqual(anyString(), any())).thenReturn(5L);

        assertThatThrownBy(() -> service.createStoreSuggestion(null, DEVICE_ID,
                new StoreSuggestionCreateRequest(REGION, "둔산마트", null)))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.SUGGESTION_DAILY_LIMIT);
        verify(suggestionRepository, never()).save(any());
    }

    @Test
    void createStoreSuggestion_belowLimitSaves() {
        when(suggestionRepository.countByDeviceIdAndCreatedAtGreaterThanEqual(anyString(), any())).thenReturn(4L);

        service.createStoreSuggestion(null, DEVICE_ID, new StoreSuggestionCreateRequest(REGION, "둔산마트", null));

        saved();
    }

    @Test
    void createStoreSuggestion_countsFromStartOfToday() {
        service.createStoreSuggestion(null, DEVICE_ID, new StoreSuggestionCreateRequest(REGION, "둔산마트", null));

        verify(suggestionRepository).countByDeviceIdAndCreatedAtGreaterThanEqual(
                NORMALIZED_DEVICE_ID, LocalDateTime.of(2026, 12, 11, 0, 0));
    }

    @Test
    void createStoreSuggestion_invalidDeviceId() {
        assertThatThrownBy(() -> service.createStoreSuggestion(null, "1-1-1-1-1",
                new StoreSuggestionCreateRequest(REGION, "둔산마트", null)))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.INVALID_REQUEST);
    }
}
