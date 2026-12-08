package app.dongjeon.domain.store.service;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import app.dongjeon.common.geo.Coordinate;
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

    private final UserRepository userRepository;
    private final StoreRepository storeRepository;

    // 카카오 호출 전에 거절할 수 있는 경우를 먼저 걸러낸다. 동시 요청은 create 에서 다시 검사한다.
    @Transactional(readOnly = true)
    public void validateStoreCreatable(Integer userId, String businessNo) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(ErrorType.USER_NOT_FOUND));
        checkStoreCreatable(user, businessNo);
    }

    @Transactional
    public Integer createStore(Integer userId, StoreCreateRequest request, Coordinate coordinate) {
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
                .latitude(coordinate.latitude())
                .longitude(coordinate.longitude())
                .build());
        user.changeRole(UserRole.MERCHANT);
        return store.getId();
    }

    @Transactional
    public void updateStore(Integer userId, StoreUpdateRequest request, Coordinate coordinateOrNull) {
        Store store = storeRepository.findByUser_Id(userId)
                .orElseThrow(() -> new ApiException(ErrorType.STORE_NOT_FOUND));
        store.update(request.name(), request.phone(), request.businessHours(), request.zipCode(),
                request.roadAddress(), request.jibunAddress(), request.addressDetail(), coordinateOrNull);
    }

    private void checkStoreCreatable(User user, String businessNo) {
        if (user.getRole() != UserRole.USER) {
            throw new ApiException(ErrorType.STORE_CONVERSION_NOT_ALLOWED);
        }
        if (storeRepository.existsByBusinessNo(businessNo)) {
            throw new ApiException(ErrorType.BUSINESS_NO_DUPLICATION);
        }
    }
}
