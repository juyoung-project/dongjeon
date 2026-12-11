package app.dongjeon.domain.admin.service;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import app.dongjeon.common.response.PageResponse;
import app.dongjeon.domain.admin.dto.AdminStoreDetailResponse;
import app.dongjeon.domain.admin.dto.AdminStoreSummaryResponse;
import app.dongjeon.domain.admin.dto.StoreSuspendRequest;
import app.dongjeon.domain.admin.entity.AdminAction;
import app.dongjeon.domain.admin.entity.AdminAuditLog;
import app.dongjeon.domain.admin.entity.AdminTargetType;
import app.dongjeon.domain.admin.repository.AdminAuditLogRepository;
import app.dongjeon.domain.leaflet.entity.LeafletPhase;
import app.dongjeon.domain.leaflet.repository.LeafletRepository;
import app.dongjeon.domain.store.dto.StoreResponse;
import app.dongjeon.domain.store.dto.StoreSummaryResponse;
import app.dongjeon.domain.store.entity.Store;
import app.dongjeon.domain.store.entity.StoreStatus;
import app.dongjeon.domain.store.repository.StoreRepository;
import app.dongjeon.domain.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminStoreService {

    private static final int PAGE_SIZE = 20;
    private static final int BUSINESS_NO_LENGTH = 10;

    private final StoreRepository storeRepository;
    private final LeafletRepository leafletRepository;
    private final AdminAuditLogRepository auditLogRepository;
    private final AdminAuditLogWriter auditLogWriter;
    private final Clock clock;

    @Transactional(readOnly = true)
    public PageResponse<AdminStoreSummaryResponse> getStoreList(String keyword, StoreStatus status, int page) {
        String trimmed = StringUtils.hasText(keyword) ? keyword.trim() : null;
        return PageResponse.of(storeRepository
                .searchStores(trimmed, toBusinessNo(trimmed), status, PageRequest.of(page, PAGE_SIZE))
                .map(AdminStoreSummaryResponse::from));
    }

    @Transactional(readOnly = true)
    public AdminStoreDetailResponse getStore(Integer storeId) {
        Store store = storeRepository.findById(storeId)
                .filter(found -> found.getDeletedAt() == null)
                .orElseThrow(() -> new ApiException(ErrorType.STORE_NOT_FOUND));
        User owner = store.getUser();

        LocalDateTime now = LocalDateTime.now(clock);
        Map<LeafletPhase, Long> counts = leafletRepository.findAllByStore_IdAndDeletedAtIsNull(storeId).stream()
                .map(leaflet -> leaflet.getPhase(now))
                .filter(phase -> phase != LeafletPhase.DRAFT)
                .collect(Collectors.groupingBy(phase -> phase, () -> new EnumMap<>(LeafletPhase.class),
                        Collectors.counting()));

        Optional<AdminAuditLog> suspendLog = store.getStatus() == StoreStatus.INACTIVE
                ? auditLogRepository.findFirstByTargetTypeAndTargetIdAndActionOrderByIdDesc(
                        AdminTargetType.STORE, storeId, AdminAction.STORE_SUSPEND)
                : Optional.empty();

        return new AdminStoreDetailResponse(StoreResponse.from(store), owner.getName(), owner.getEmail(),
                owner.getPhone(), store.getCreatedAt(), counts,
                suspendLog.map(auditLogWriter::readReason).orElse(null),
                suspendLog.map(AdminAuditLog::getCreatedAt).orElse(null),
                suspendLog.map(AdminAuditLog::getAdminId).orElse(null),
                storeRepository.findAllByUser_IdAndDeletedAtIsNullOrderByIdAsc(owner.getId()).stream()
                        .filter(other -> !other.getId().equals(storeId))
                        .map(StoreSummaryResponse::from)
                        .toList());
    }

    @Transactional
    public void suspendStore(Integer adminId, Integer storeId, StoreSuspendRequest request, String ip) {
        Store store = lockStore(storeId);
        if (store.getStatus() == StoreStatus.INACTIVE) {
            throw new ApiException(ErrorType.STORE_STATUS_UNCHANGED);
        }
        store.suspend();
        auditLogWriter.writeLog(adminId, AdminAction.STORE_SUSPEND, AdminTargetType.STORE, storeId,
                Map.of("status", StoreStatus.ACTIVE.name()),
                Map.of("status", StoreStatus.INACTIVE.name(), "reason", request.reason()), ip);
    }

    @Transactional
    public void resumeStore(Integer adminId, Integer storeId, String ip) {
        Store store = lockStore(storeId);
        if (store.getStatus() == StoreStatus.ACTIVE) {
            throw new ApiException(ErrorType.STORE_STATUS_UNCHANGED);
        }
        store.resume();
        auditLogWriter.writeLog(adminId, AdminAction.STORE_RESUME, AdminTargetType.STORE, storeId,
                Map.of("status", StoreStatus.INACTIVE.name()), Map.of("status", StoreStatus.ACTIVE.name()), ip);
    }

    private Store lockStore(Integer storeId) {
        return storeRepository.findByIdForUpdate(storeId)
                .orElseThrow(() -> new ApiException(ErrorType.STORE_NOT_FOUND));
    }

    // 사업자번호는 숫자만 10자리로 저장하므로, 검색어에서 숫자만 뽑아 10자리일 때만 번호 검색을 겸한다.
    private String toBusinessNo(String keyword) {
        if (keyword == null) {
            return null;
        }
        String digits = keyword.replaceAll("\\D", "");
        return digits.length() == BUSINESS_NO_LENGTH ? digits : null;
    }
}
