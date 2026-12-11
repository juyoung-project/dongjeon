package app.dongjeon.domain.admin.service;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import app.dongjeon.domain.admin.dto.IssueHandleRequest;
import app.dongjeon.domain.admin.dto.IssueQueueItemResponse;
import app.dongjeon.domain.admin.entity.AdminAction;
import app.dongjeon.domain.admin.entity.AdminTargetType;
import app.dongjeon.domain.category.entity.Category;
import app.dongjeon.domain.leaflet.entity.Leaflet;
import app.dongjeon.domain.leaflet.entity.LeafletAttachment;
import app.dongjeon.domain.leaflet.entity.LeafletIssue;
import app.dongjeon.domain.leaflet.entity.LeafletIssueReason;
import app.dongjeon.domain.leaflet.entity.LeafletIssueStatus;
import app.dongjeon.domain.leaflet.entity.LeafletPhase;
import app.dongjeon.domain.leaflet.entity.LeafletStatus;
import app.dongjeon.domain.leaflet.repository.LeafletAttachmentRepository;
import app.dongjeon.domain.leaflet.repository.LeafletIssueRepository;
import app.dongjeon.domain.leaflet.repository.LeafletRepository;
import app.dongjeon.domain.store.entity.Store;
import app.dongjeon.domain.store.entity.StoreStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AdminIssueServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 10, 10, 0);
    private static final int ADMIN_ID = 9;
    private static final int LEAFLET_ID = 3;
    private static final String IP = "10.0.0.1";

    private LeafletIssueRepository issueRepository;
    private LeafletRepository leafletRepository;
    private LeafletAttachmentRepository attachmentRepository;
    private AdminAuditLogWriter auditLogWriter;
    private AdminIssueService service;

    private Store store;
    private Leaflet leaflet;
    private LeafletIssue first;
    private LeafletIssue second;

    @BeforeEach
    void setUp() {
        issueRepository = mock(LeafletIssueRepository.class);
        leafletRepository = mock(LeafletRepository.class);
        attachmentRepository = mock(LeafletAttachmentRepository.class);
        auditLogWriter = mock(AdminAuditLogWriter.class);
        Clock clock = Clock.fixed(NOW.atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        service = new AdminIssueService(issueRepository, leafletRepository, attachmentRepository, auditLogWriter, clock);

        store = Store.builder().name("둔산헬스").phone("0421234567").build();
        ReflectionTestUtils.setField(store, "id", 11);
        ReflectionTestUtils.setField(store, "status", StoreStatus.ACTIVE);
        leaflet = newLeaflet(LEAFLET_ID, LeafletStatus.APPROVED, NOW.minusDays(1));
        first = newIssue(21, leaflet, LeafletIssueReason.FALSE_INFO, NOW.minusHours(1), 7);
        second = newIssue(22, leaflet, LeafletIssueReason.CLOSED, NOW.minusMinutes(30), null);

        when(leafletRepository.findByIdForUpdate(LEAFLET_ID)).thenReturn(Optional.of(leaflet));
        when(issueRepository.findAllByLeaflet_IdAndStatus(LEAFLET_ID, LeafletIssueStatus.RECEIVED))
                .thenReturn(List.of(first, second));
    }

    private Leaflet newLeaflet(int id, LeafletStatus status, LocalDateTime startAt) {
        Category category = Category.builder().code("fitness").name("운동").build();
        Leaflet result = Leaflet.builder().store(store).category(category).title("제목" + id).summary("요약")
                .description("설명").linkUrl("https://example.com").startAt(startAt).endAt(NOW.plusDays(5))
                .regionCodes(Set.of("3017010100")).build();
        ReflectionTestUtils.setField(result, "id", id);
        result.changeStatus(status);
        return result;
    }

    private LeafletIssue newIssue(int id, Leaflet target, LeafletIssueReason reason, LocalDateTime createdAt,
                                  Integer userId) {
        LeafletIssue result = LeafletIssue.builder().leaflet(target).userId(userId)
                .deviceId("6f1d2c3e-1a2b-4c5d-8e9f-0a1b2c3d4e5f").reasonCode(reason).detail("설명" + id).build();
        ReflectionTestUtils.setField(result, "id", id);
        ReflectionTestUtils.setField(result, "createdAt", createdAt);
        return result;
    }

    @Test
    void getIssueQueue_groupsByLeafletInOldestOrder() {
        Leaflet other = newLeaflet(4, LeafletStatus.APPROVED, NOW.minusDays(1));
        LeafletIssue oldest = newIssue(23, other, LeafletIssueReason.INAPPROPRIATE, NOW.minusHours(2), null);
        when(issueRepository.findIssueQueue()).thenReturn(List.of(oldest, first, second));
        when(attachmentRepository.findAllByLeaflet_IdInAndDeletedAtIsNullOrderBySortOrderAsc(anyCollection()))
                .thenReturn(List.of(LeafletAttachment.builder().leaflet(leaflet).filePath("leaflets/3/a.jpg").sortOrder(0).build()));

        List<IssueQueueItemResponse> result = service.getIssueQueue();

        assertThat(result).extracting(IssueQueueItemResponse::leafletId).containsExactly(4, LEAFLET_ID);
        IssueQueueItemResponse item = result.get(1);
        assertThat(item.issues()).extracting("id", "reason", "detail", "loggedIn")
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(21, LeafletIssueReason.FALSE_INFO, "설명21", true),
                        org.assertj.core.groups.Tuple.tuple(22, LeafletIssueReason.CLOSED, "설명22", false));
        assertThat(item.imageUrls()).containsExactly("/files/leaflets/3/a.jpg");
        assertThat(item.title()).isEqualTo("제목3");
        assertThat(item.categoryCode()).isEqualTo("fitness");
        assertThat(item.storeName()).isEqualTo("둔산헬스");
        assertThat(item.storePhone()).isEqualTo("0421234567");
        assertThat(item.phase()).isEqualTo(LeafletPhase.LIVE);
    }

    @Test
    void getIssueQueue_hideableOnlyForLiveOrScheduled() {
        Leaflet scheduled = newLeaflet(5, LeafletStatus.APPROVED, NOW.plusDays(1));
        Leaflet pending = newLeaflet(6, LeafletStatus.PENDING, NOW.minusDays(1));
        Leaflet hidden = newLeaflet(7, LeafletStatus.HIDDEN, NOW.minusDays(1));
        Leaflet expired = newLeaflet(8, LeafletStatus.APPROVED, NOW.minusDays(10));
        ReflectionTestUtils.setField(expired, "endAt", NOW.minusDays(1));
        when(issueRepository.findIssueQueue()).thenReturn(List.of(
                first,
                newIssue(31, scheduled, LeafletIssueReason.CLOSED, NOW.minusMinutes(5), null),
                newIssue(32, pending, LeafletIssueReason.CLOSED, NOW.minusMinutes(4), null),
                newIssue(33, hidden, LeafletIssueReason.CLOSED, NOW.minusMinutes(3), null),
                newIssue(34, expired, LeafletIssueReason.CLOSED, NOW.minusMinutes(2), null)));

        List<IssueQueueItemResponse> result = service.getIssueQueue();

        assertThat(result).extracting(IssueQueueItemResponse::leafletId, IssueQueueItemResponse::hideable)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(LEAFLET_ID, true),
                        org.assertj.core.groups.Tuple.tuple(5, true),
                        org.assertj.core.groups.Tuple.tuple(6, false),
                        org.assertj.core.groups.Tuple.tuple(7, false),
                        org.assertj.core.groups.Tuple.tuple(8, false));
    }

    @Test
    void getIssueQueue_includesSuspendedStore() {
        ReflectionTestUtils.setField(store, "status", StoreStatus.INACTIVE);
        when(issueRepository.findIssueQueue()).thenReturn(List.of(first));

        List<IssueQueueItemResponse> result = service.getIssueQueue();

        assertThat(result).singleElement().extracting(IssueQueueItemResponse::storeStatus)
                .isEqualTo(StoreStatus.INACTIVE);
    }

    @Test
    void getIssueQueue_empty() {
        when(issueRepository.findIssueQueue()).thenReturn(List.of());

        assertThat(service.getIssueQueue()).isEmpty();
        verifyNoInteractions(attachmentRepository);
    }

    @Test
    void hideReportedLeaflet_hidesAndHandlesAll() {
        service.hideReportedLeaflet(ADMIN_ID, LEAFLET_ID, new IssueHandleRequest("확인함"), IP);

        assertThat(leaflet.getStatus()).isEqualTo(LeafletStatus.HIDDEN);
        assertThat(leaflet.getHiddenAt()).isEqualTo(NOW);
        for (LeafletIssue issue : List.of(first, second)) {
            assertThat(issue.getStatus()).isEqualTo(LeafletIssueStatus.HANDLED);
            assertThat(issue.getHandledBy()).isEqualTo(ADMIN_ID);
            assertThat(issue.getHandledAt()).isEqualTo(NOW);
            assertThat(issue.getHandleMemo()).isEqualTo("확인함");
        }
        verify(auditLogWriter).writeLog(ADMIN_ID, AdminAction.LEAFLET_HIDE, AdminTargetType.LEAFLET, LEAFLET_ID,
                Map.of("status", "APPROVED"),
                Map.of("status", "HIDDEN", "issueIds", List.of(21, 22), "memo", "확인함"), IP);
    }

    @Test
    void hideReportedLeaflet_rejectsPendingPhase() {
        leaflet.changeStatus(LeafletStatus.PENDING);

        assertThatThrownBy(() -> service.hideReportedLeaflet(ADMIN_ID, LEAFLET_ID, new IssueHandleRequest(null), IP))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.LEAFLET_ACTION_NOT_ALLOWED);
        assertThat(leaflet.getStatus()).isEqualTo(LeafletStatus.PENDING);
        assertThat(first.getStatus()).isEqualTo(LeafletIssueStatus.RECEIVED);
        verifyNoInteractions(auditLogWriter);
    }

    @Test
    void hideReportedLeaflet_rejectsWhenNoReceived() {
        when(issueRepository.findAllByLeaflet_IdAndStatus(LEAFLET_ID, LeafletIssueStatus.RECEIVED)).thenReturn(List.of());

        assertThatThrownBy(() -> service.hideReportedLeaflet(ADMIN_ID, LEAFLET_ID, new IssueHandleRequest(null), IP))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.ISSUE_ALREADY_HANDLED);
        assertThat(leaflet.getStatus()).isEqualTo(LeafletStatus.APPROVED);
        verifyNoInteractions(auditLogWriter);
    }

    @Test
    void hideReportedLeaflet_rejectsMissingLeaflet() {
        when(leafletRepository.findByIdForUpdate(LEAFLET_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.hideReportedLeaflet(ADMIN_ID, LEAFLET_ID, new IssueHandleRequest(null), IP))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.LEAFLET_NOT_FOUND);
    }

    @Test
    void dismissIssues_dismissesAll() {
        service.dismissIssues(ADMIN_ID, LEAFLET_ID, new IssueHandleRequest("문제없음"), IP);

        assertThat(leaflet.getStatus()).isEqualTo(LeafletStatus.APPROVED);
        assertThat(List.of(first, second)).allSatisfy(issue -> {
            assertThat(issue.getStatus()).isEqualTo(LeafletIssueStatus.DISMISSED);
            assertThat(issue.getHandledBy()).isEqualTo(ADMIN_ID);
            assertThat(issue.getHandledAt()).isEqualTo(NOW);
        });
        verify(auditLogWriter).writeLog(ADMIN_ID, AdminAction.ISSUE_DISMISS, AdminTargetType.LEAFLET, LEAFLET_ID,
                Map.of("status", "APPROVED"),
                Map.of("status", "APPROVED", "issueIds", List.of(21, 22), "memo", "문제없음"), IP);
    }

    @Test
    void dismissIssues_allowsAnyPhase() {
        leaflet.changeStatus(LeafletStatus.PENDING);

        service.dismissIssues(ADMIN_ID, LEAFLET_ID, new IssueHandleRequest(null), IP);

        assertThat(first.getStatus()).isEqualTo(LeafletIssueStatus.DISMISSED);
        assertThat(leaflet.getStatus()).isEqualTo(LeafletStatus.PENDING);
    }

    @Test
    void dismissIssues_blankMemoStoredAsNull() {
        service.dismissIssues(ADMIN_ID, LEAFLET_ID, new IssueHandleRequest("  "), IP);

        assertThat(first.getHandleMemo()).isNull();
        verify(auditLogWriter).writeLog(any(), any(), any(), any(), any(),
                argThat(after -> after.containsKey("memo") && after.get("memo") == null), any());
    }
}
