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
import app.dongjeon.domain.category.entity.Category;
import app.dongjeon.domain.leaflet.entity.Leaflet;
import app.dongjeon.domain.leaflet.entity.LeafletPhase;
import app.dongjeon.domain.leaflet.entity.LeafletStatus;
import app.dongjeon.domain.leaflet.repository.LeafletRepository;
import app.dongjeon.domain.store.dto.StoreSummaryResponse;
import app.dongjeon.domain.store.entity.Store;
import app.dongjeon.domain.store.entity.StoreStatus;
import app.dongjeon.domain.store.repository.StoreRepository;
import app.dongjeon.domain.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class AdminStoreServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 10, 10, 0);
    private static final int ADMIN_ID = 9;
    private static final int STORE_ID = 11;
    private static final String IP = "10.0.0.1";

    private StoreRepository storeRepository;
    private LeafletRepository leafletRepository;
    private AdminAuditLogRepository auditLogRepository;
    private AdminAuditLogWriter auditLogWriter;
    private AdminStoreService service;

    private Store store;

    @BeforeEach
    void setUp() {
        storeRepository = mock(StoreRepository.class);
        leafletRepository = mock(LeafletRepository.class);
        auditLogRepository = mock(AdminAuditLogRepository.class);
        auditLogWriter = mock(AdminAuditLogWriter.class);
        Clock clock = Clock.fixed(NOW.atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        service = new AdminStoreService(storeRepository, leafletRepository, auditLogRepository, auditLogWriter, clock);

        User owner = User.builder().name("김사장").email("owner@example.com").build();
        ReflectionTestUtils.setField(owner, "id", 3);
        ReflectionTestUtils.setField(owner, "phone", "01012345678");
        store = Store.builder().user(owner).name("둔산마트").businessNo("1234567890").ceoName("김사장")
                .roadAddress("대전 서구 둔산로 1").build();
        ReflectionTestUtils.setField(store, "id", STORE_ID);
        ReflectionTestUtils.setField(store, "createdAt", NOW.minusDays(30));
        when(storeRepository.findById(STORE_ID)).thenReturn(Optional.of(store));
        when(storeRepository.findByIdForUpdate(STORE_ID)).thenReturn(Optional.of(store));
    }

    private void stubSearch() {
        when(storeRepository.searchStores(any(), any(), any(), any())).thenReturn(new PageImpl<>(List.of(store)));
    }

    @Test
    void getStoreList_nameKeyword_passesNullBusinessNo() {
        stubSearch();

        PageResponse<AdminStoreSummaryResponse> result = service.getStoreList("마트", null, 0);

        verify(storeRepository).searchStores("마트", null, null, PageRequest.of(0, 20));
        AdminStoreSummaryResponse row = result.getContent().get(0);
        assertThat(row.id()).isEqualTo(STORE_ID);
        assertThat(row.name()).isEqualTo("둔산마트");
        assertThat(row.businessNo()).isEqualTo("1234567890");
        assertThat(row.createdAt()).isEqualTo(NOW.minusDays(30));
    }

    @Test
    void getStoreList_businessNoWithHyphen_normalized() {
        stubSearch();

        service.getStoreList("123-45-67890", StoreStatus.INACTIVE, 2);

        verify(storeRepository).searchStores("123-45-67890", "1234567890", StoreStatus.INACTIVE, PageRequest.of(2, 20));
    }

    @Test
    void getStoreList_blankKeyword_null() {
        stubSearch();

        service.getStoreList("  ", null, 0);

        verify(storeRepository).searchStores(null, null, null, PageRequest.of(0, 20));
    }

    private Leaflet leaflet(LeafletStatus status, LocalDateTime startAt, LocalDateTime endAt) {
        Category category = Category.builder().code("fitness").name("운동").build();
        Leaflet result = Leaflet.builder().store(store).category(category).title("제목").startAt(startAt).endAt(endAt)
                .regionCodes(Set.of()).build();
        result.changeStatus(status);
        return result;
    }

    @Test
    void getStore_countsByPhaseWithoutDraft() {
        when(leafletRepository.findAllByStore_IdAndDeletedAtIsNull(STORE_ID)).thenReturn(List.of(
                leaflet(LeafletStatus.DRAFT, NOW.minusDays(1), NOW.plusDays(1)),
                leaflet(LeafletStatus.APPROVED, NOW.minusDays(1), NOW.plusDays(1)),
                leaflet(LeafletStatus.APPROVED, NOW.minusDays(2), NOW.plusDays(2)),
                leaflet(LeafletStatus.PENDING, NOW.minusDays(1), NOW.plusDays(1))));

        AdminStoreDetailResponse result = service.getStore(STORE_ID);

        assertThat(result.leafletCounts()).containsExactlyInAnyOrderEntriesOf(
                Map.of(LeafletPhase.LIVE, 2L, LeafletPhase.PENDING, 1L));
        assertThat(result.ownerName()).isEqualTo("김사장");
        assertThat(result.ownerEmail()).isEqualTo("owner@example.com");
        assertThat(result.ownerPhone()).isEqualTo("01012345678");
        assertThat(result.store().id()).isEqualTo(STORE_ID);
    }

    @Test
    void getStore_inactive_includesLastSuspendReason() {
        store.suspend();
        AdminAuditLog log = AdminAuditLog.builder().adminId(7).action(AdminAction.STORE_SUSPEND).build();
        ReflectionTestUtils.setField(log, "createdAt", NOW.minusDays(1));
        when(auditLogRepository.findFirstByTargetTypeAndTargetIdAndActionOrderByIdDesc(
                AdminTargetType.STORE, STORE_ID, AdminAction.STORE_SUSPEND)).thenReturn(Optional.of(log));
        when(auditLogWriter.readReason(log)).thenReturn("허위 광고");

        AdminStoreDetailResponse result = service.getStore(STORE_ID);

        assertThat(result.suspendReason()).isEqualTo("허위 광고");
        assertThat(result.suspendedAt()).isEqualTo(NOW.minusDays(1));
        assertThat(result.suspendedBy()).isEqualTo(7);
    }

    @Test
    void getStore_active_noSuspendInfo() {
        AdminStoreDetailResponse result = service.getStore(STORE_ID);

        assertThat(result.suspendReason()).isNull();
        assertThat(result.suspendedAt()).isNull();
        assertThat(result.suspendedBy()).isNull();
        verifyNoInteractions(auditLogRepository);
    }

    @Test
    void getStore_unknown_notFound() {
        when(storeRepository.findById(99)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getStore(99))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getErrorType()).isEqualTo(ErrorType.STORE_NOT_FOUND));
    }

    @Test
    void suspendStore_setsInactiveAndLogs() {
        service.suspendStore(ADMIN_ID, STORE_ID, new StoreSuspendRequest("허위 광고"), IP);

        assertThat(store.getStatus()).isEqualTo(StoreStatus.INACTIVE);
        verify(auditLogWriter).writeLog(ADMIN_ID, AdminAction.STORE_SUSPEND, AdminTargetType.STORE, STORE_ID,
                Map.of("status", "ACTIVE"), Map.of("status", "INACTIVE", "reason", "허위 광고"), IP);
    }

    @Test
    void suspendStore_alreadyInactive_conflictWithoutLog() {
        store.suspend();

        assertThatThrownBy(() -> service.suspendStore(ADMIN_ID, STORE_ID, new StoreSuspendRequest("사유"), IP))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getErrorType()).isEqualTo(ErrorType.STORE_STATUS_UNCHANGED));
        verifyNoInteractions(auditLogWriter);
    }

    @Test
    void suspendStore_unknown_notFound() {
        when(storeRepository.findByIdForUpdate(99)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.suspendStore(ADMIN_ID, 99, new StoreSuspendRequest("사유"), IP))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getErrorType()).isEqualTo(ErrorType.STORE_NOT_FOUND));
    }

    @Test
    void resumeStore_setsActiveAndLogs() {
        store.suspend();

        service.resumeStore(ADMIN_ID, STORE_ID, IP);

        assertThat(store.getStatus()).isEqualTo(StoreStatus.ACTIVE);
        verify(auditLogWriter).writeLog(ADMIN_ID, AdminAction.STORE_RESUME, AdminTargetType.STORE, STORE_ID,
                Map.of("status", "INACTIVE"), Map.of("status", "ACTIVE"), IP);
    }

    @Test
    void resumeStore_alreadyActive_conflict() {
        assertThatThrownBy(() -> service.resumeStore(ADMIN_ID, STORE_ID, IP))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getErrorType()).isEqualTo(ErrorType.STORE_STATUS_UNCHANGED));
        verifyNoInteractions(auditLogWriter);
    }

    @Test
    void suspendStore_leafletStatusesUnchanged() {
        Leaflet live = leaflet(LeafletStatus.APPROVED, NOW.minusDays(1), NOW.plusDays(1));
        Leaflet pending = leaflet(LeafletStatus.PENDING, NOW.minusDays(1), NOW.plusDays(1));

        service.suspendStore(ADMIN_ID, STORE_ID, new StoreSuspendRequest("사유"), IP);

        assertThat(live.getStatus()).isEqualTo(LeafletStatus.APPROVED);
        assertThat(pending.getStatus()).isEqualTo(LeafletStatus.PENDING);
        verifyNoInteractions(leafletRepository);
    }

    @Test
    void getStore_listsOwnersOtherStoresExceptItself() {
        Store other = Store.builder().user(store.getUser()).name("탄방마트").build();
        ReflectionTestUtils.setField(other, "id", 15);
        when(storeRepository.findAllByUser_IdAndDeletedAtIsNullOrderByIdAsc(3)).thenReturn(List.of(store, other));

        AdminStoreDetailResponse result = service.getStore(STORE_ID);

        assertThat(result.otherStores()).extracting(StoreSummaryResponse::id).containsExactly(15);
        assertThat(result.otherStores().get(0).name()).isEqualTo("탄방마트");
    }
}
