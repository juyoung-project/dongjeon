package app.dongjeon.domain.store.service;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import app.dongjeon.common.geo.GeocodedAddress;
import app.dongjeon.domain.region.repository.RegionRepository;
import app.dongjeon.domain.store.dto.StoreCreateRequest;
import app.dongjeon.domain.store.dto.StoreUpdateRequest;
import app.dongjeon.domain.store.entity.Store;
import app.dongjeon.domain.store.repository.StoreRepository;
import app.dongjeon.domain.user.entity.User;
import app.dongjeon.domain.user.entity.UserRole;
import app.dongjeon.domain.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

// 카카오 호출을 트랜잭션 밖에 두려고 StoreService 와 나눴다. 쓰기 트랜잭션은 이 클래스의 메서드만 연다.
@Component
@RequiredArgsConstructor
public class StoreWriter {

    // 결제가 없는 동안 회원당 가게 수 상한. 지운 가게는 세지 않는다.
    public static final int MAX_STORES_PER_USER = 5;

    private final UserRepository userRepository;
    private final StoreRepository storeRepository;
    private final RegionRepository regionRepository;

    // 카카오 호출 전에 거절할 수 있는 경우를 먼저 걸러낸다. 동시 요청은 create 에서 다시 검사한다.
    @Transactional(readOnly = true)
    public void validateStoreCreatable(Integer userId, String businessNo) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(ErrorType.USER_NOT_FOUND));
        checkStoreCreatable(user, businessNo);
    }

    @Transactional
    public Integer createStore(Integer userId, StoreCreateRequest request, GeocodedAddress location) {
        User user = userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new ApiException(ErrorType.USER_NOT_FOUND));
        checkStoreCreatable(user, request.businessNo());

        Store store = storeRepository.save(Store.builder()
                .user(user)
                .name(request.name())
                .businessNo(request.businessNo())
                .ceoName(request.ceoName())
                .phone(request.phone())
                .businessHours(request.businessHours())
                .zipCode(request.zipCode())
                .roadAddress(request.roadAddress())
                .jibunAddress(request.jibunAddress())
                .addressDetail(request.addressDetail())
                .regionCode(knownRegionCode(location))
                .latitude(location.coordinate().latitude())
                .longitude(location.coordinate().longitude())
                .build());
        if (user.getRole() == UserRole.USER) {
            user.changeRole(UserRole.MERCHANT);
        }
        return store.getId();
    }

    @Transactional
    public void updateStore(Integer userId, Integer storeId, StoreUpdateRequest request,
                            GeocodedAddress locationOrNull) {
        Store store = storeRepository.findOwnedByIdForUpdate(storeId, userId)
                .orElseThrow(() -> new ApiException(ErrorType.STORE_NOT_FOUND));
        store.update(request.name(), request.phone(), request.businessHours(), request.zipCode(),
                request.roadAddress(), request.jibunAddress(), request.addressDetail(),
                locationOrNull == null ? null
                        : new GeocodedAddress(locationOrNull.coordinate(), knownRegionCode(locationOrNull)));
    }

    // regions 에 없는 법정동코드는 FK 위반이 되므로 null 로 저장한다.
    private String knownRegionCode(GeocodedAddress location) {
        String code = location.regionCode();
        return code != null && regionRepository.existsById(code) ? code : null;
    }

    private void checkStoreCreatable(User user, String businessNo) {
        if (user.getRole() == UserRole.ADMIN) {
            throw new ApiException(ErrorType.STORE_CONVERSION_NOT_ALLOWED);
        }
        // createStore 는 회원 행을 잠근 뒤 세므로 같은 회원의 동시 등록도 상한을 넘지 않는다.
        if (storeRepository.countByUser_IdAndDeletedAtIsNull(user.getId()) >= MAX_STORES_PER_USER) {
            throw new ApiException(ErrorType.STORE_LIMIT_EXCEEDED);
        }
        if (storeRepository.existsByBusinessNo(businessNo)) {
            throw new ApiException(ErrorType.BUSINESS_NO_DUPLICATION);
        }
    }
}
