package app.dongjeon.domain.store.service;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import app.dongjeon.common.geo.AddressGeocoder;
import app.dongjeon.common.geo.Coordinate;
import app.dongjeon.domain.store.dto.StoreCreateRequest;
import app.dongjeon.domain.store.dto.StoreResponse;
import app.dongjeon.domain.store.dto.StoreUpdateRequest;
import app.dongjeon.domain.store.entity.Store;
import app.dongjeon.domain.store.repository.StoreRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class StoreService {

    private final StoreWriter storeWriter;
    private final StoreRepository storeRepository;
    private final AddressGeocoder addressGeocoder;

    public Integer createStore(Integer userId, StoreCreateRequest request) {
        storeWriter.validateStoreCreatable(userId, request.businessNo());
        Coordinate coordinate = geocode(request.roadAddress());
        return storeWriter.createStore(userId, request, coordinate);
    }

    @Transactional(readOnly = true)
    public StoreResponse getMyStore(Integer userId) {
        return StoreResponse.from(findByUser(userId));
    }

    public void updateMyStore(Integer userId, StoreUpdateRequest request) {
        Store store = findByUser(userId);
        Coordinate coordinate = request.roadAddress().equals(store.getRoadAddress())
                ? null
                : geocode(request.roadAddress());
        storeWriter.updateStore(userId, request, coordinate);
    }

    private Store findByUser(Integer userId) {
        return storeRepository.findByUser_Id(userId)
                .orElseThrow(() -> new ApiException(ErrorType.STORE_NOT_FOUND));
    }

    private Coordinate geocode(String roadAddress) {
        return addressGeocoder.geocode(roadAddress)
                .orElseThrow(() -> new ApiException(ErrorType.ADDRESS_NOT_FOUND));
    }
}
