package app.dongjeon.domain.store.dto;

import java.util.List;

// 최근 7일과 그 전 7일 비교. contacts 는 전화 + 길찾기.
public record WeeklyStatsResponse(long views, long saves, long contacts,
                                  long previousViews, long previousSaves, long previousContacts,
                                  List<DailyViewsResponse> daily) {
}
