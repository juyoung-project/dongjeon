package app.dongjeon.domain.store.dto;

import app.dongjeon.domain.store.entity.Store;
import app.dongjeon.domain.store.entity.StoreStatus;

// 사장님 가게 바꾸기 목록과 관리자 업체 상세의 같은 사장님 가게 목록용
public record StoreSummaryResponse(Integer id, String name, StoreStatus status, String regionCode) {

    public static StoreSummaryResponse from(Store store) {
        return new StoreSummaryResponse(store.getId(), store.getName(), store.getStatus(), store.getRegionCode());
    }
}
