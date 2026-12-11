package app.dongjeon.domain.admin.dto;

import java.util.List;

public record SuggestionRegionGroupResponse(
        String regionCode,
        // "구 동". 시군구가 없으면 "시도 동", 지역 행이 없으면 코드
        String regionName,
        int count,
        List<SuggestionStoreGroupResponse> stores
) {
}
