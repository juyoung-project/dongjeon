package app.dongjeon.domain.store.service;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import app.dongjeon.common.geo.AddressGeocoder;
import app.dongjeon.common.geo.Coordinate;
import app.dongjeon.common.geo.GeocodedAddress;
import app.dongjeon.domain.store.dto.StoreCreateRequest;
import app.dongjeon.domain.store.dto.StoreResponse;
import app.dongjeon.domain.store.dto.StoreUpdateRequest;
import app.dongjeon.domain.store.dto.StoreSummaryResponse;
import app.dongjeon.domain.store.entity.Store;
import app.dongjeon.domain.store.repository.StoreRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StoreServiceTest {

    private static final Integer STORE_ID = 12;

    private static final String ROAD = "대전 유성구 봉명로 1";
    private static final GeocodedAddress COORD = new GeocodedAddress(
            new Coordinate(new BigDecimal("36.35"), new BigDecimal("127.34")), "3020011100");

    @Mock private StoreWriter storeWriter;
    @Mock private StoreRepository storeRepository;
    @Mock private AddressGeocoder addressGeocoder;

    @InjectMocks
    private StoreService storeService;

    @Test
    void createStore_geocodesRoadAddressThenWrites() {
        StoreCreateRequest request = createRequest();
        when(addressGeocoder.geocode(ROAD)).thenReturn(Optional.of(COORD));
        when(storeWriter.createStore(1, request, COORD)).thenReturn(7);

        Integer id = storeService.createStore(1, request);

        assertThat(id).isEqualTo(7);
        InOrder order = inOrder(storeWriter, addressGeocoder);
        order.verify(storeWriter).validateStoreCreatable(1, "1234567890");
        order.verify(addressGeocoder).geocode(ROAD);
        order.verify(storeWriter).createStore(1, request, COORD);
    }

    @Test
    void createStore_notCreatable_skipsGeocoding() {
        doThrow(new ApiException(ErrorType.STORE_CONVERSION_NOT_ALLOWED))
                .when(storeWriter).validateStoreCreatable(1, "1234567890");

        assertThatThrownBy(() -> storeService.createStore(1, createRequest()))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.STORE_CONVERSION_NOT_ALLOWED);
        verifyNoInteractions(addressGeocoder);
    }

    @Test
    void createStore_addressNotFound() {
        when(addressGeocoder.geocode(ROAD)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> storeService.createStore(1, createRequest()))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.ADDRESS_NOT_FOUND);
        verify(storeWriter, never()).createStore(any(), any(), any());
    }

    @Test
    void updateMyStore_sameRoadAddressWithRegion_noGeocoding() {
        StoreUpdateRequest request = updateRequest(ROAD, "3층");
        when(storeRepository.findByIdAndUser_IdAndDeletedAtIsNull(STORE_ID, 1)).thenReturn(Optional.of(store("3020011100")));

        storeService.updateMyStore(1, STORE_ID, request);

        verifyNoInteractions(addressGeocoder);
        verify(storeWriter).updateStore(1, STORE_ID, request, null);
    }

    @Test
    void updateMyStore_sameRoadAddressButNoRegion_geocodes() {
        StoreUpdateRequest request = updateRequest(ROAD, "3층");
        when(storeRepository.findByIdAndUser_IdAndDeletedAtIsNull(STORE_ID, 1)).thenReturn(Optional.of(store(null)));
        when(addressGeocoder.geocode(ROAD)).thenReturn(Optional.of(COORD));

        storeService.updateMyStore(1, STORE_ID, request);

        verify(addressGeocoder, times(1)).geocode(ROAD);
        verify(storeWriter).updateStore(1, STORE_ID, request, COORD);
    }

    @Test
    void updateMyStore_sameRoadAddressNoRegion_geocodingUnavailable_keepsExisting() {
        StoreUpdateRequest request = updateRequest(ROAD, "3층");
        when(storeRepository.findByIdAndUser_IdAndDeletedAtIsNull(STORE_ID, 1)).thenReturn(Optional.of(store(null)));
        when(addressGeocoder.geocode(ROAD)).thenThrow(new ApiException(ErrorType.GEOCODING_UNAVAILABLE));

        storeService.updateMyStore(1, STORE_ID, request);

        verify(storeWriter).updateStore(1, STORE_ID, request, null);
    }

    @Test
    void updateMyStore_sameRoadAddressNoRegion_notFound_keepsExisting() {
        StoreUpdateRequest request = updateRequest(ROAD, "3층");
        when(storeRepository.findByIdAndUser_IdAndDeletedAtIsNull(STORE_ID, 1)).thenReturn(Optional.of(store(null)));
        when(addressGeocoder.geocode(ROAD)).thenReturn(Optional.empty());

        storeService.updateMyStore(1, STORE_ID, request);

        verify(storeWriter).updateStore(1, STORE_ID, request, null);
    }

    @Test
    void updateMyStore_changedRoadAddress_geocodingUnavailable_propagates() {
        StoreUpdateRequest request = updateRequest("대전 유성구 대학로 99", null);
        when(storeRepository.findByIdAndUser_IdAndDeletedAtIsNull(STORE_ID, 1)).thenReturn(Optional.of(store("3020011100")));
        when(addressGeocoder.geocode(anyString())).thenThrow(new ApiException(ErrorType.GEOCODING_UNAVAILABLE));

        assertThatThrownBy(() -> storeService.updateMyStore(1, STORE_ID, request))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.GEOCODING_UNAVAILABLE);
        verify(storeWriter, never()).updateStore(any(), any(), any(), any());
    }

    @Test
    void updateMyStore_changedRoadAddress_geocodes() {
        StoreUpdateRequest request = updateRequest("대전 유성구 대학로 99", null);
        when(storeRepository.findByIdAndUser_IdAndDeletedAtIsNull(STORE_ID, 1)).thenReturn(Optional.of(store("3020011100")));
        when(addressGeocoder.geocode("대전 유성구 대학로 99")).thenReturn(Optional.of(COORD));

        storeService.updateMyStore(1, STORE_ID, request);

        verify(storeWriter).updateStore(1, STORE_ID, request, COORD);
    }

    @Test
    void updateMyStore_changedRoadAddress_notFound() {
        StoreUpdateRequest request = updateRequest("대전 유성구 대학로 99", null);
        when(storeRepository.findByIdAndUser_IdAndDeletedAtIsNull(STORE_ID, 1)).thenReturn(Optional.of(store("3020011100")));
        when(addressGeocoder.geocode(anyString())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> storeService.updateMyStore(1, STORE_ID, request))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.ADDRESS_NOT_FOUND);
        verify(storeWriter, never()).updateStore(any(), any(), any(), any());
    }

    @Test
    void updateMyStore_noStore_notFound() {
        when(storeRepository.findByIdAndUser_IdAndDeletedAtIsNull(STORE_ID, 1)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> storeService.updateMyStore(1, STORE_ID, updateRequest(ROAD, null)))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.STORE_NOT_FOUND);
    }

    @Test
    void getMyStore_returnsStore() {
        Store store = store("3020011100");
        ReflectionTestUtils.setField(store, "id", 7);
        when(storeRepository.findByIdAndUser_IdAndDeletedAtIsNull(STORE_ID, 1)).thenReturn(Optional.of(store));

        StoreResponse response = storeService.getMyStore(1, STORE_ID);

        assertThat(response.id()).isEqualTo(7);
        assertThat(response.businessNo()).isEqualTo("1234567890");
        assertThat(response.roadAddress()).isEqualTo(ROAD);
        assertThat(response.regionCode()).isEqualTo("3020011100");
    }

    @Test
    void getMyStore_noStore_notFound() {
        when(storeRepository.findByIdAndUser_IdAndDeletedAtIsNull(STORE_ID, 1)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> storeService.getMyStore(1, STORE_ID))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.STORE_NOT_FOUND);
    }

    private StoreCreateRequest createRequest() {
        return new StoreCreateRequest("봉명 헬스", "1234567890", "김사장", "0421234567", null,
                "34111", ROAD, null, null);
    }

    private StoreUpdateRequest updateRequest(String roadAddress, String addressDetail) {
        return new StoreUpdateRequest("봉명 헬스", "0421234567", null, "34111", roadAddress, null, addressDetail);
    }

    private Store store(String regionCode) {
        return Store.builder().regionCode(regionCode).name("봉명 헬스").businessNo("1234567890").ceoName("김사장")
                .phone("0421234567").zipCode("34111").roadAddress(ROAD).build();
    }

    @Test
    void getMyStoreList_returnsOwnedStoresInOrder() {
        Store first = store("3020011100");
        ReflectionTestUtils.setField(first, "id", 3);
        Store second = store(null);
        ReflectionTestUtils.setField(second, "id", 8);
        when(storeRepository.findAllByUser_IdAndDeletedAtIsNullOrderByIdAsc(1)).thenReturn(List.of(first, second));

        List<StoreSummaryResponse> result = storeService.getMyStoreList(1);

        assertThat(result).extracting(StoreSummaryResponse::id).containsExactly(3, 8);
        assertThat(result.get(0).regionCode()).isEqualTo("3020011100");
    }

    @Test
    void getMyStore_othersStore_notFound() {
        when(storeRepository.findByIdAndUser_IdAndDeletedAtIsNull(99, 1)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> storeService.getMyStore(1, 99))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.STORE_NOT_FOUND);
    }
}
