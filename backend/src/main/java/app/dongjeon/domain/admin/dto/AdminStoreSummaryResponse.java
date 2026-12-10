package app.dongjeon.domain.admin.dto;

import app.dongjeon.domain.store.entity.Store;
import app.dongjeon.domain.store.entity.StoreStatus;

import java.time.LocalDateTime;

public record AdminStoreSummaryResponse(Integer id, String name, String businessNo, String ceoName,
                                        String roadAddress, StoreStatus status, LocalDateTime createdAt) {

    public static AdminStoreSummaryResponse from(Store store) {
        return new AdminStoreSummaryResponse(store.getId(), store.getName(), store.getBusinessNo(),
                store.getCeoName(), store.getRoadAddress(), store.getStatus(), store.getCreatedAt());
    }
}
