package app.dongjeon.domain.store.service;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import app.dongjeon.domain.leaflet.entity.LeafletEventType;
import app.dongjeon.domain.leaflet.repository.EventStatsRow;
import app.dongjeon.domain.leaflet.repository.LeafletEventRepository;
import app.dongjeon.domain.store.dto.DailyViewsResponse;
import app.dongjeon.domain.store.dto.WeeklyStatsResponse;
import app.dongjeon.domain.store.entity.Store;
import app.dongjeon.domain.store.repository.StoreRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class StoreStatsServiceTest {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private static final Integer STORE_ID = 7;

    private final StoreRepository storeRepository = mock(StoreRepository.class);
    private final LeafletEventRepository eventRepository = mock(LeafletEventRepository.class);
    // 2026-12-10(목) 12:00
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-10T03:00:00Z"), SEOUL);
    private final StoreStatsService service = new StoreStatsService(storeRepository, eventRepository, clock);

    @BeforeEach
    void setUp() {
        Store store = mock(Store.class);
        when(store.getId()).thenReturn(STORE_ID);
        when(storeRepository.findByIdAndUser_IdAndDeletedAtIsNull(12, 1)).thenReturn(Optional.of(store));
    }

    private void givenRows(EventStatsRow... rows) {
        when(eventRepository.findEventStatsRows(eq(STORE_ID), any(), any(), any())).thenReturn(List.of(rows));
    }

    private EventStatsRow row(LeafletEventType type, String at) {
        return new EventStatsRow(type, LocalDateTime.parse(at));
    }

    @Test
    void getMyWeeklyStats_countsByType() {
        givenRows(
                row(LeafletEventType.VIEW, "2026-12-10T09:00:00"),
                row(LeafletEventType.VIEW, "2026-12-09T09:00:00"),
                row(LeafletEventType.VIEW, "2026-12-08T09:00:00"),
                row(LeafletEventType.SAVE, "2026-12-10T10:00:00"),
                row(LeafletEventType.CALL, "2026-12-10T11:00:00"),
                row(LeafletEventType.DIRECTIONS, "2026-12-10T11:00:00"),
                row(LeafletEventType.DIRECTIONS, "2026-12-09T11:00:00"));

        WeeklyStatsResponse stats = service.getMyWeeklyStats(1, 12);

        assertThat(stats.views()).isEqualTo(3);
        assertThat(stats.saves()).isEqualTo(1);
        assertThat(stats.contacts()).isEqualTo(3);
        assertThat(stats.previousViews()).isZero();
    }

    @Test
    void getMyWeeklyStats_previousPeriod() {
        givenRows(
                row(LeafletEventType.VIEW, "2026-12-01T09:00:00"),
                row(LeafletEventType.VIEW, "2026-11-30T09:00:00"),
                row(LeafletEventType.SAVE, "2026-11-28T10:00:00"),
                row(LeafletEventType.CALL, "2026-11-27T11:00:00"),
                row(LeafletEventType.DIRECTIONS, "2026-12-02T11:00:00"));

        WeeklyStatsResponse stats = service.getMyWeeklyStats(1, 12);

        assertThat(stats.views()).isZero();
        assertThat(stats.previousViews()).isEqualTo(2);
        assertThat(stats.previousSaves()).isEqualTo(1);
        assertThat(stats.previousContacts()).isEqualTo(2);
    }

    @Test
    void getMyWeeklyStats_boundaries() {
        givenRows(
                row(LeafletEventType.VIEW, "2026-12-04T00:00:00"),
                row(LeafletEventType.VIEW, "2026-12-03T23:59:59"));

        WeeklyStatsResponse stats = service.getMyWeeklyStats(1, 12);

        assertThat(stats.views()).isEqualTo(1);
        assertThat(stats.previousViews()).isEqualTo(1);
        ArgumentCaptor<LocalDateTime> from = ArgumentCaptor.forClass(LocalDateTime.class);
        ArgumentCaptor<LocalDateTime> to = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(eventRepository).findEventStatsRows(eq(STORE_ID),
                eq(Set.of(LeafletEventType.VIEW, LeafletEventType.SAVE, LeafletEventType.CALL,
                        LeafletEventType.DIRECTIONS)), from.capture(), to.capture());
        assertThat(from.getValue()).isEqualTo(LocalDateTime.parse("2026-11-27T00:00:00"));
        assertThat(to.getValue()).isEqualTo(LocalDateTime.parse("2026-12-11T00:00:00"));
    }

    @Test
    void getMyWeeklyStats_dailyLabelsAndZeros() {
        givenRows(
                row(LeafletEventType.VIEW, "2026-12-10T09:00:00"),
                row(LeafletEventType.VIEW, "2026-12-10T10:00:00"),
                row(LeafletEventType.VIEW, "2026-12-05T10:00:00"),
                row(LeafletEventType.SAVE, "2026-12-07T10:00:00"));

        List<DailyViewsResponse> daily = service.getMyWeeklyStats(1, 12).daily();

        assertThat(daily).extracting(DailyViewsResponse::label)
                .containsExactly("금", "토", "일", "월", "화", "수", "목");
        assertThat(daily).extracting(DailyViewsResponse::views)
                .containsExactly(0L, 1L, 0L, 0L, 0L, 0L, 2L);
    }

    @Test
    void getMyWeeklyStats_othersStore_notFound() {
        when(storeRepository.findByIdAndUser_IdAndDeletedAtIsNull(12, 2)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getMyWeeklyStats(2, 12))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.STORE_NOT_FOUND);
        verifyNoInteractions(eventRepository);
    }
}
