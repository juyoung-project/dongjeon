package app.dongjeon.domain.store.service;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import app.dongjeon.common.geo.Coordinate;
import app.dongjeon.common.geo.GeocodedAddress;
import app.dongjeon.domain.region.repository.RegionRepository;
import app.dongjeon.domain.store.dto.StoreCreateRequest;
import app.dongjeon.domain.store.dto.StoreUpdateRequest;
import app.dongjeon.domain.store.entity.Store;
import app.dongjeon.domain.store.repository.StoreRepository;
import app.dongjeon.domain.user.entity.User;
import app.dongjeon.domain.user.entity.UserRole;
import app.dongjeon.domain.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StoreWriterTest {

    private static final Integer STORE_ID = 12;

    private static final GeocodedAddress COORD = new GeocodedAddress(
            new Coordinate(new BigDecimal("36.35"), new BigDecimal("127.34")), "3020011100");

    @Mock private UserRepository userRepository;
    @Mock private StoreRepository storeRepository;
    @Mock private RegionRepository regionRepository;

    @InjectMocks
    private StoreWriter storeWriter;

    @Test
    void createStore_savesStoreAndChangesRoleToMerchant() {
        User user = user(UserRole.USER);
        when(userRepository.findByIdForUpdate(1)).thenReturn(Optional.of(user));
        when(storeRepository.save(any(Store.class))).thenAnswer(invocation -> {
            Store saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 7);
            return saved;
        });

        when(regionRepository.existsById("3020011100")).thenReturn(true);

        Integer id = storeWriter.createStore(1, createRequest(), COORD);

        ArgumentCaptor<Store> captor = ArgumentCaptor.forClass(Store.class);
        verify(storeRepository).save(captor.capture());
        Store saved = captor.getValue();
        assertThat(id).isEqualTo(7);
        assertThat(saved.getUser()).isSameAs(user);
        assertThat(saved.getName()).isEqualTo("봉명 헬스");
        assertThat(saved.getBusinessNo()).isEqualTo("1234567890");
        assertThat(saved.getBusinessHours()).isEqualTo("09:00~18:00");
        assertThat(saved.getLatitude()).isEqualByComparingTo("36.35");
        assertThat(saved.getLongitude()).isEqualByComparingTo("127.34");
        assertThat(saved.getRegionCode()).isEqualTo("3020011100");
        assertThat(user.getRole()).isEqualTo(UserRole.MERCHANT);
    }

    @Test
    void createStore_unknownRegionCode_savesNull() {
        when(userRepository.findByIdForUpdate(1)).thenReturn(Optional.of(user(UserRole.USER)));
        when(regionRepository.existsById("3020011100")).thenReturn(false);
        when(storeRepository.save(any(Store.class))).thenAnswer(invocation -> invocation.getArgument(0));

        storeWriter.createStore(1, createRequest(), COORD);

        ArgumentCaptor<Store> captor = ArgumentCaptor.forClass(Store.class);
        verify(storeRepository).save(captor.capture());
        assertThat(captor.getValue().getRegionCode()).isNull();
    }

    @Test
    void createStore_reloadsUserWithLock_rejectsAdmin() {
        when(userRepository.findByIdForUpdate(1)).thenReturn(Optional.of(user(UserRole.ADMIN)));

        assertThatThrownBy(() -> storeWriter.createStore(1, createRequest(), COORD))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.STORE_CONVERSION_NOT_ALLOWED);
        verify(storeRepository, never()).save(any());
    }

    @Test
    void createStore_merchant_addsStoreKeepsRole() {
        User merchant = user(UserRole.MERCHANT);
        when(userRepository.findByIdForUpdate(1)).thenReturn(Optional.of(merchant));
        when(storeRepository.countByUser_IdAndDeletedAtIsNull(1)).thenReturn(4L);
        when(storeRepository.save(any(Store.class))).thenAnswer(invocation -> invocation.getArgument(0));

        storeWriter.createStore(1, createRequest(), COORD);

        verify(storeRepository).save(any(Store.class));
        assertThat(merchant.getRole()).isEqualTo(UserRole.MERCHANT);
    }

    @Test
    void createStore_limitReached_rejected() {
        when(userRepository.findByIdForUpdate(1)).thenReturn(Optional.of(user(UserRole.MERCHANT)));
        when(storeRepository.countByUser_IdAndDeletedAtIsNull(1)).thenReturn((long) StoreWriter.MAX_STORES_PER_USER);

        assertThatThrownBy(() -> storeWriter.createStore(1, createRequest(), COORD))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.STORE_LIMIT_EXCEEDED);
        verify(storeRepository, never()).save(any());
    }

    @Test
    void validateStoreCreatable_limitReached_rejected() {
        when(userRepository.findById(1)).thenReturn(Optional.of(user(UserRole.MERCHANT)));
        when(storeRepository.countByUser_IdAndDeletedAtIsNull(1)).thenReturn(5L);

        assertThatThrownBy(() -> storeWriter.validateStoreCreatable(1, "1234567890"))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.STORE_LIMIT_EXCEEDED);
    }

    @Test
    void createStore_duplicateBusinessNo_rejected() {
        when(userRepository.findByIdForUpdate(1)).thenReturn(Optional.of(user(UserRole.USER)));
        when(storeRepository.existsByBusinessNo("1234567890")).thenReturn(true);

        assertThatThrownBy(() -> storeWriter.createStore(1, createRequest(), COORD))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.BUSINESS_NO_DUPLICATION);
        verify(storeRepository, never()).save(any());
    }

    @Test
    void createStore_userNotFound() {
        when(userRepository.findByIdForUpdate(1)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> storeWriter.createStore(1, createRequest(), COORD))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.USER_NOT_FOUND);
    }

    @Test
    void validateStoreCreatable_user_passes() {
        when(userRepository.findById(1)).thenReturn(Optional.of(user(UserRole.USER)));

        storeWriter.validateStoreCreatable(1, "1234567890");
    }

    @Test
    void validateStoreCreatable_admin_rejected() {
        when(userRepository.findById(1)).thenReturn(Optional.of(user(UserRole.ADMIN)));

        assertThatThrownBy(() -> storeWriter.validateStoreCreatable(1, "1234567890"))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.STORE_CONVERSION_NOT_ALLOWED);
    }

    @Test
    void validateStoreCreatable_duplicateBusinessNo() {
        when(userRepository.findById(1)).thenReturn(Optional.of(user(UserRole.USER)));
        when(storeRepository.existsByBusinessNo("1234567890")).thenReturn(true);

        assertThatThrownBy(() -> storeWriter.validateStoreCreatable(1, "1234567890"))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.BUSINESS_NO_DUPLICATION);
    }

    @Test
    void validateStoreCreatable_userNotFound() {
        when(userRepository.findById(1)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> storeWriter.validateStoreCreatable(1, "1234567890"))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.USER_NOT_FOUND);
    }

    @Test
    void updateStore_appliesRequestAndLocation() {
        Store store = Store.builder().businessNo("1234567890").roadAddress("대전 유성구 봉명로 1").build();
        when(storeRepository.findOwnedByIdForUpdate(STORE_ID, 1)).thenReturn(Optional.of(store));
        when(regionRepository.existsById("3020011100")).thenReturn(true);

        storeWriter.updateStore(1, STORE_ID, new StoreUpdateRequest("새 헬스", "0421234567", null, "34111",
                "대전 유성구 대학로 99", null, "2층"), COORD);

        assertThat(store.getName()).isEqualTo("새 헬스");
        assertThat(store.getRoadAddress()).isEqualTo("대전 유성구 대학로 99");
        assertThat(store.getLatitude()).isEqualByComparingTo("36.35");
        assertThat(store.getRegionCode()).isEqualTo("3020011100");
        verify(storeRepository).findOwnedByIdForUpdate(STORE_ID, 1);
        verify(storeRepository, never()).findByIdAndUser_IdAndDeletedAtIsNull(STORE_ID, 1);
    }

    @Test
    void updateStore_unknownRegionCode_keepsCoordinateSavesNullRegion() {
        Store store = Store.builder().regionCode("3020011100").build();
        when(storeRepository.findOwnedByIdForUpdate(STORE_ID, 1)).thenReturn(Optional.of(store));
        when(regionRepository.existsById("3020011100")).thenReturn(false);

        storeWriter.updateStore(1, STORE_ID, new StoreUpdateRequest("새 헬스", "0421234567", null, "34111",
                "대전 유성구 대학로 99", null, "2층"), COORD);

        assertThat(store.getRegionCode()).isNull();
        assertThat(store.getLatitude()).isEqualByComparingTo("36.35");
    }

    @Test
    void updateStore_noStore_notFound() {
        when(storeRepository.findOwnedByIdForUpdate(STORE_ID, 1)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> storeWriter.updateStore(1, STORE_ID, new StoreUpdateRequest("새 헬스", "0421234567", null,
                "34111", "대전 유성구 대학로 99", null, null), null))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.STORE_NOT_FOUND);
    }

    private StoreCreateRequest createRequest() {
        return new StoreCreateRequest("봉명 헬스", "1234567890", "김사장", "0421234567", "09:00~18:00",
                "34111", "대전 유성구 봉명로 1", "봉명동 1", "2층");
    }

    private User user(UserRole role) {
        User user = User.builder().email("a@example.com").name("김사장").build();
        ReflectionTestUtils.setField(user, "id", 1);
        user.changeRole(role);
        return user;
    }
}
