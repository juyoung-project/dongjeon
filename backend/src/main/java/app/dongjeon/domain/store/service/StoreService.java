package app.dongjeon.domain.store.service;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import app.dongjeon.common.geo.AddressGeocoder;
import app.dongjeon.common.geo.GeocodedAddress;
import app.dongjeon.domain.store.dto.StoreCreateRequest;
import app.dongjeon.domain.store.dto.StoreResponse;
import app.dongjeon.domain.store.dto.StoreSummaryResponse;
import app.dongjeon.domain.store.dto.StoreUpdateRequest;
import app.dongjeon.domain.store.entity.Store;
import app.dongjeon.domain.store.repository.StoreRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class StoreService {

    private final StoreWriter storeWriter;
    private final StoreRepository storeRepository;
    private final AddressGeocoder addressGeocoder;

    public Integer createStore(Integer userId, StoreCreateRequest request) {
        storeWriter.validateStoreCreatable(userId, request.businessNo());
        GeocodedAddress location = geocode(request.roadAddress());
        return storeWriter.createStore(userId, request, location);
    }

    @Transactional(readOnly = true)
    public List<StoreSummaryResponse> getMyStoreList(Integer userId) {
        return storeRepository.findAllByUser_IdAndDeletedAtIsNullOrderByIdAsc(userId).stream()
                .map(StoreSummaryResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public StoreResponse getMyStore(Integer userId, Integer storeId) {
        return StoreResponse.from(findOwnedStore(userId, storeId));
    }

    public void updateMyStore(Integer userId, Integer storeId, StoreUpdateRequest request) {
        Store store = findOwnedStore(userId, storeId);
        // 동이 아직 없는 가게는 주소가 그대로여도 다시 변환해 동을 채운다.
        boolean addressChanged = !request.roadAddress().equals(store.getRoadAddress());
        GeocodedAddress location = null;
        if (addressChanged) {
            location = geocode(request.roadAddress());
        } else if (store.getRegionCode() == null) {
            location = geocodeOrNull(request.roadAddress());
        }
        storeWriter.updateStore(userId, storeId, request, location);
    }

    private Store findOwnedStore(Integer userId, Integer storeId) {
        return storeRepository.findByIdAndUser_IdAndDeletedAtIsNull(storeId, userId)
                .orElseThrow(() -> new ApiException(ErrorType.STORE_NOT_FOUND));
    }

    // 주소가 그대로인 가게는 동을 채우지 못해도 수정을 막지 않고 기존 좌표와 동을 유지한다.
    private GeocodedAddress geocodeOrNull(String roadAddress) {
        try {
            return geocode(roadAddress);
        } catch (ApiException e) {
            if (e.getErrorType() == ErrorType.GEOCODING_UNAVAILABLE || e.getErrorType() == ErrorType.ADDRESS_NOT_FOUND) {
                return null;
            }
            throw e;
        }
    }

    private GeocodedAddress geocode(String roadAddress) {
        return addressGeocoder.geocode(roadAddress)
                .orElseThrow(() -> new ApiException(ErrorType.ADDRESS_NOT_FOUND));
    }
}
