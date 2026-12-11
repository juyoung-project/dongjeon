package app.dongjeon.domain.leaflet.dto;

import app.dongjeon.domain.region.dto.RegionResponse;

import java.util.List;

// 마감된 전단 링크로 들어온 사람에게 보여 줄 가게와 동네
public record EndedLeafletResponse(
        String storeName,
        // 가게가 있는 동. 서비스하지 않는 동이 되었으면 null
        RegionResponse region,
        // 같은 가게의 게시 중 전단, 마감 임박순
        List<LeafletCardResponse> storeLeaflets
) {
}
