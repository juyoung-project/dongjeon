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
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

@Service
@RequiredArgsConstructor
public class StoreStatsService {

    private static final int PERIOD_DAYS = 7;
    private static final Set<LeafletEventType> STATS_TYPES = EnumSet.of(
            LeafletEventType.VIEW, LeafletEventType.SAVE, LeafletEventType.CALL, LeafletEventType.DIRECTIONS);

    private final StoreRepository storeRepository;
    private final LeafletEventRepository leafletEventRepository;
    private final Clock clock;

    @Transactional(readOnly = true)
    public WeeklyStatsResponse getMyWeeklyStats(Integer userId, Integer storeId) {
        Store store = storeRepository.findByIdAndUser_IdAndDeletedAtIsNull(storeId, userId)
                .orElseThrow(() -> new ApiException(ErrorType.STORE_NOT_FOUND));

        LocalDate today = LocalDate.now(clock);
        LocalDateTime currentFrom = today.minusDays(PERIOD_DAYS - 1).atStartOfDay();
        LocalDateTime previousFrom = today.minusDays(PERIOD_DAYS * 2 - 1).atStartOfDay();
        LocalDateTime to = today.plusDays(1).atStartOfDay();

        List<EventStatsRow> rows = leafletEventRepository.findEventStatsRows(
                store.getId(), STATS_TYPES, previousFrom, to);
        List<EventStatsRow> current = rows.stream()
                .filter(row -> !row.occurredAt().isBefore(currentFrom)).toList();
        List<EventStatsRow> previous = rows.stream()
                .filter(row -> row.occurredAt().isBefore(currentFrom)).toList();

        return new WeeklyStatsResponse(
                count(current, LeafletEventType.VIEW), count(current, LeafletEventType.SAVE), contacts(current),
                count(previous, LeafletEventType.VIEW), count(previous, LeafletEventType.SAVE), contacts(previous),
                dailyViews(current, currentFrom.toLocalDate()));
    }

    private long count(List<EventStatsRow> rows, LeafletEventType type) {
        return rows.stream().filter(row -> row.eventType() == type).count();
    }

    private long contacts(List<EventStatsRow> rows) {
        return rows.stream().filter(isContact()).count();
    }

    private Predicate<EventStatsRow> isContact() {
        return row -> row.eventType() == LeafletEventType.CALL || row.eventType() == LeafletEventType.DIRECTIONS;
    }

    private List<DailyViewsResponse> dailyViews(List<EventStatsRow> current, LocalDate firstDay) {
        List<DailyViewsResponse> daily = new ArrayList<>(PERIOD_DAYS);
        for (int i = 0; i < PERIOD_DAYS; i++) {
            LocalDate day = firstDay.plusDays(i);
            long views = current.stream()
                    .filter(row -> row.eventType() == LeafletEventType.VIEW
                            && row.occurredAt().toLocalDate().equals(day))
                    .count();
            daily.add(new DailyViewsResponse(label(day.getDayOfWeek()), views));
        }
        return daily;
    }

    // JVM 로케일과 무관하게 한 글자 한국어 요일을 쓴다.
    private String label(DayOfWeek dayOfWeek) {
        return switch (dayOfWeek) {
            case MONDAY -> "월";
            case TUESDAY -> "화";
            case WEDNESDAY -> "수";
            case THURSDAY -> "목";
            case FRIDAY -> "금";
            case SATURDAY -> "토";
            case SUNDAY -> "일";
        };
    }
}
