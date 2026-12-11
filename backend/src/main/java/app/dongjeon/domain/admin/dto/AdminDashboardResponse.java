package app.dongjeon.domain.admin.dto;

import java.util.List;

// 관리자 첫 화면. 처리할 일 수는 메뉴 배지와 같은 기준이다.
public record AdminDashboardResponse(
        int pendingReviewCount,
        // 처리 안 된 신고가 있는 전단 수
        int issueLeafletCount,
        // 받음 상태 가게 추천 묶음 수
        int suggestionStoreCount,
        long liveLeafletCount,
        // 최근 7일 새 가게
        long newStoreCount,
        // 최근 7일 이벤트
        long viewCount,
        long saveCount,
        long callCount,
        long directionsCount,
        long shareCount,
        // 최근 30일 승인·반려 건수. 0이면 아래 두 값은 null
        int reviewCount,
        Long averageReviewMinutes,
        Double rejectRate,
        List<OpenRegionResponse> regions
) {
}
