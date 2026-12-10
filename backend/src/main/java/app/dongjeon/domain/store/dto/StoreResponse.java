package app.dongjeon.domain.store.dto;

import app.dongjeon.domain.store.entity.Store;
import app.dongjeon.domain.store.entity.StoreStatus;

public record StoreResponse(Integer id, String name, String businessNo, String ceoName, String phone,
                            String businessHours, String zipCode, String roadAddress, String jibunAddress,
                            String addressDetail, String regionCode, StoreStatus status) {

    public static StoreResponse from(Store store) {
        return new StoreResponse(store.getId(), store.getName(), store.getBusinessNo(), store.getCeoName(),
                store.getPhone(), store.getBusinessHours(), store.getZipCode(), store.getRoadAddress(),
                store.getJibunAddress(), store.getAddressDetail(), store.getRegionCode(),
                store.getStatus());
    }
}
