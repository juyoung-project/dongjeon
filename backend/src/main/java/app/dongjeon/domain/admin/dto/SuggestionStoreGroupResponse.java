package app.dongjeon.domain.admin.dto;

import app.dongjeon.domain.suggestion.entity.StoreSuggestionStatus;

import java.time.LocalDateTime;
import java.util.List;

// 같은 동·같은 가게(정규화 이름)·같은 상태의 추천 묶음
public record SuggestionStoreGroupResponse(
        // 가장 최근 추천의 원래 이름
        String name,
        // 상태 변경 요청에 그대로 돌려보내는 묶음 키
        String normalizedName,
        StoreSuggestionStatus status,
        int count,
        // 최근 순, 빈 메모 제외
        List<String> memos,
        LocalDateTime firstSuggestedAt,
        LocalDateTime lastSuggestedAt
) {
}
