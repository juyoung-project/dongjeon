package app.dongjeon.domain.admin.service;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import app.dongjeon.domain.admin.dto.ReviewQueueItemResponse;
import app.dongjeon.domain.admin.dto.ReviewRejectRequest;
import app.dongjeon.domain.admin.entity.AdminAction;
import app.dongjeon.domain.admin.entity.AdminTargetType;
import app.dongjeon.domain.category.entity.Category;
import app.dongjeon.domain.leaflet.entity.Leaflet;
import app.dongjeon.domain.leaflet.entity.LeafletAttachment;
import app.dongjeon.domain.leaflet.entity.LeafletRejectReason;
import app.dongjeon.domain.leaflet.entity.LeafletReview;
import app.dongjeon.domain.leaflet.entity.LeafletReviewStatus;
import app.dongjeon.domain.leaflet.entity.LeafletStatus;
import app.dongjeon.domain.leaflet.repository.LeafletAttachmentRepository;
import app.dongjeon.domain.leaflet.repository.LeafletIssueRepository;
import app.dongjeon.domain.leaflet.repository.LeafletRepository;
import app.dongjeon.domain.leaflet.entity.LeafletIssue;
import app.dongjeon.domain.leaflet.entity.LeafletIssueReason;
import app.dongjeon.domain.leaflet.entity.LeafletIssueStatus;
import app.dongjeon.domain.leaflet.repository.LeafletReviewRepository;
import app.dongjeon.domain.region.entity.Region;
import app.dongjeon.domain.region.repository.RegionRepository;
import app.dongjeon.domain.store.entity.Store;
import app.dongjeon.domain.store.entity.StoreStatus;
import app.dongjeon.domain.store.repository.StoreRepository;
import org.junit.jupiter.api.BeforeEach;
import org.assertj.core.groups.Tuple;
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

class AdminReviewServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 10, 10, 0);
    private static final int ADMIN_ID = 9;
    private static final int REVIEW_ID = 5;
    private static final int LEAFLET_ID = 3;
    private static final String IP = "10.0.0.1";

    private LeafletReviewRepository reviewRepository;
    private LeafletRepository leafletRepository;
    private LeafletAttachmentRepository attachmentRepository;
    private RegionRepository regionRepository;
    private StoreRepository storeRepository;
    private AdminAuditLogWriter auditLogWriter;
    private LeafletIssueRepository issueRepository;
    private AdminReviewService service;

    private Store store;
    private Leaflet leaflet;
    private LeafletReview review;

    @BeforeEach
    void setUp() {
        reviewRepository = mock(LeafletReviewRepository.class);
        leafletRepository = mock(LeafletRepository.class);
        attachmentRepository = mock(LeafletAttachmentRepository.class);
        regionRepository = mock(RegionRepository.class);
        storeRepository = mock(StoreRepository.class);
        auditLogWriter = mock(AdminAuditLogWriter.class);
        issueRepository = mock(LeafletIssueRepository.class);
        Clock clock = Clock.fixed(NOW.atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        service = new AdminReviewService(reviewRepository, leafletRepository, attachmentRepository, regionRepository,
                storeRepository, issueRepository, auditLogWriter, clock);

        store = Store.builder().name("둔산헬스").roadAddress("대전 서구 둔산로 1").addressDetail("2층").phone("0421234567").build();
        ReflectionTestUtils.setField(store, "id", 11);
        leaflet = newLeaflet(LEAFLET_ID, LeafletStatus.PENDING, NOW.plusDays(5));
        review = newReview(REVIEW_ID, leaflet, LeafletReviewStatus.PENDING);

        when(reviewRepository.findLeafletIdById(REVIEW_ID)).thenReturn(Optional.of(LEAFLET_ID));
        when(leafletRepository.findByIdForUpdate(LEAFLET_ID)).thenReturn(Optional.of(leaflet));
        when(reviewRepository.findByIdForUpdate(REVIEW_ID)).thenReturn(Optional.of(review));
        when(storeRepository.findByIdForUpdate(11)).thenReturn(Optional.of(store));
    }

    private Leaflet newLeaflet(int id, LeafletStatus status, LocalDateTime endAt) {
        Category category = Category.builder().code("fitness").name("운동").build();
        Leaflet result = Leaflet.builder().store(store).category(category).title("제목").summary("요약")
                .description("설명").linkUrl("https://example.com").startAt(NOW.minusDays(1)).endAt(endAt)
                .regionCodes(Set.of("3017010100", "3017010200")).build();
        ReflectionTestUtils.setField(result, "id", id);
        result.changeStatus(status);
        return result;
    }

    private LeafletReview newReview(int id, Leaflet target, LeafletReviewStatus status) {
        LeafletReview result = LeafletReview.builder().leaflet(target).requestedBy(1).build();
        ReflectionTestUtils.setField(result, "id", id);
        ReflectionTestUtils.setField(result, "requestedAt", NOW.minusHours(2));
        ReflectionTestUtils.setField(result, "status", status);
        return result;
    }

    private LeafletAttachment attachment(Leaflet target, String path, int sortOrder) {
        return LeafletAttachment.builder().leaflet(target).filePath(path).sortOrder(sortOrder).build();
    }

    private void stubQueue() {
        when(reviewRepository.findReviewQueue()).thenReturn(List.of(review));
        when(attachmentRepository.findAllByLeaflet_IdInAndDeletedAtIsNullOrderBySortOrderAsc(anyCollection()))
                .thenReturn(List.of(attachment(leaflet, "leaflets/1/a.jpg", 0), attachment(leaflet, "leaflets/1/b.jpg", 1)));
        when(regionRepository.findAllById(anyCollection())).thenReturn(List.of(
                Region.builder().code("3017010100").sigungu("서구").dong("둔산동").build(),
                Region.builder().code("3017010200").sigungu("서구").dong("탄방동").build()));
        when(leafletRepository.findStoreIdsWithApprovedLeaflet(anyCollection())).thenReturn(Set.of());
    }

    @Test
    void getReviewQueue_includesReceivedIssues() {
        stubQueue();
        LeafletIssue older = LeafletIssue.builder().leaflet(leaflet).deviceId("d").reasonCode(LeafletIssueReason.FALSE_INFO)
                .detail("가격이 달라요").userId(4).build();
        ReflectionTestUtils.setField(older, "id", 41);
        LeafletIssue newer = LeafletIssue.builder().leaflet(leaflet).deviceId("e").reasonCode(LeafletIssueReason.CLOSED).build();
        ReflectionTestUtils.setField(newer, "id", 42);
        when(issueRepository.findAllByLeaflet_IdInAndStatusOrderByCreatedAtAscIdAsc(List.of(LEAFLET_ID), LeafletIssueStatus.RECEIVED))
                .thenReturn(List.of(older, newer));

        ReviewQueueItemResponse item = service.getReviewQueue().get(0);

        assertThat(item.issues()).extracting("id", "reason", "detail", "loggedIn").containsExactly(
                Tuple.tuple(41, LeafletIssueReason.FALSE_INFO, "가격이 달라요", true),
                Tuple.tuple(42, LeafletIssueReason.CLOSED, null, false));
    }

    @Test
    void getReviewQueue_noIssues_emptyList() {
        stubQueue();

        assertThat(service.getReviewQueue().get(0).issues()).isEmpty();
    }

    @Test
    void approveReview_leavesIssuesUntouched() {
        service.approveReview(ADMIN_ID, REVIEW_ID, IP);

        verifyNoInteractions(issueRepository);
    }

    @Test
    void getReviewQueue_mapsItem() {
        stubQueue();

        List<ReviewQueueItemResponse> result = service.getReviewQueue();

        assertThat(result).hasSize(1);
        ReviewQueueItemResponse item = result.get(0);
        assertThat(item.reviewId()).isEqualTo(REVIEW_ID);
        assertThat(item.leafletId()).isEqualTo(LEAFLET_ID);
        assertThat(item.requestedAt()).isEqualTo(NOW.minusHours(2));
        assertThat(item.categoryCode()).isEqualTo("fitness");
        assertThat(item.title()).isEqualTo("제목");
        assertThat(item.imageUrls()).containsExactly("/files/leaflets/1/a.jpg", "/files/leaflets/1/b.jpg");
        assertThat(item.regions()).extracting("code", "name")
                .containsExactlyInAnyOrder(
                        Tuple.tuple("3017010100", "서구 둔산동"),
                        Tuple.tuple("3017010200", "서구 탄방동"));
        assertThat(item.storeId()).isEqualTo(11);
        assertThat(item.storeName()).isEqualTo("둔산헬스");
        assertThat(item.storeAddress()).isEqualTo("대전 서구 둔산로 1 2층");
        assertThat(item.storePhone()).isEqualTo("0421234567");
    }

    @Test
    void getReviewQueue_firstLeaflet_trueWhenStoreHasNoApproved() {
        stubQueue();
        assertThat(service.getReviewQueue().get(0).firstLeaflet()).isTrue();

        when(leafletRepository.findStoreIdsWithApprovedLeaflet(anyCollection())).thenReturn(Set.of(11));
        assertThat(service.getReviewQueue().get(0).firstLeaflet()).isFalse();
    }

    @Test
    void getReviewQueue_reReview_trueWhenApprovedAtSet() {
        stubQueue();
        assertThat(service.getReviewQueue().get(0).reReview()).isFalse();

        ReflectionTestUtils.setField(leaflet, "approvedAt", NOW.minusDays(3));
        assertThat(service.getReviewQueue().get(0).reReview()).isTrue();
    }

    @Test
    void getReviewQueue_empty_returnsEmpty() {
        when(reviewRepository.findReviewQueue()).thenReturn(List.of());

        assertThat(service.getReviewQueue()).isEmpty();
    }

    @Test
    @SuppressWarnings("unchecked")
    void approveReview_setsApprovedAndLogs() {
        service.approveReview(ADMIN_ID, REVIEW_ID, IP);

        assertThat(review.getStatus()).isEqualTo(LeafletReviewStatus.APPROVED);
        assertThat(review.getReviewedBy()).isEqualTo(ADMIN_ID);
        assertThat(review.getReviewedAt()).isEqualTo(NOW);
        assertThat(leaflet.getStatus()).isEqualTo(LeafletStatus.APPROVED);
        assertThat(leaflet.getApprovedAt()).isEqualTo(NOW);
        verify(auditLogWriter).writeLog(ADMIN_ID, AdminAction.LEAFLET_APPROVE, AdminTargetType.LEAFLET, LEAFLET_ID,
                Map.of("status", "PENDING"), Map.of("status", "APPROVED", "reviewId", REVIEW_ID), IP);
    }

    @Test
    void approveReview_reReview_keepsFirstApprovedAt() {
        LocalDateTime first = LocalDateTime.of(2026, 12, 1, 9, 0);
        ReflectionTestUtils.setField(leaflet, "approvedAt", first);

        service.approveReview(ADMIN_ID, REVIEW_ID, IP);

        assertThat(leaflet.getApprovedAt()).isEqualTo(first);
        assertThat(leaflet.getStatus()).isEqualTo(LeafletStatus.APPROVED);
    }

    @Test
    void approveReview_canceledReview_conflict() {
        ReflectionTestUtils.setField(review, "status", LeafletReviewStatus.CANCELED);

        assertThatThrownBy(() -> service.approveReview(ADMIN_ID, REVIEW_ID, IP))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getErrorType()).isEqualTo(ErrorType.REVIEW_ALREADY_HANDLED));
        assertThat(leaflet.getStatus()).isEqualTo(LeafletStatus.PENDING);
        verifyNoInteractions(auditLogWriter);
    }

    @Test
    void approveReview_leafletNotPending_conflict() {
        leaflet.changeStatus(LeafletStatus.DRAFT);

        assertThatThrownBy(() -> service.approveReview(ADMIN_ID, REVIEW_ID, IP))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getErrorType()).isEqualTo(ErrorType.REVIEW_ALREADY_HANDLED));
        verifyNoInteractions(auditLogWriter);
    }

    @Test
    void approveReview_suspendedStore_conflict() {
        ReflectionTestUtils.setField(store, "status", StoreStatus.INACTIVE);

        assertThatThrownBy(() -> service.approveReview(ADMIN_ID, REVIEW_ID, IP))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getErrorType()).isEqualTo(ErrorType.STORE_NOT_ACTIVE));
        assertThat(leaflet.getStatus()).isEqualTo(LeafletStatus.PENDING);
        verifyNoInteractions(auditLogWriter);
    }

    @Test
    void approveReview_endAtPassed_conflict() {
        ReflectionTestUtils.setField(leaflet, "endAt", LocalDateTime.of(2026, 12, 9, 23, 59, 59));

        assertThatThrownBy(() -> service.approveReview(ADMIN_ID, REVIEW_ID, IP))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getErrorType()).isEqualTo(ErrorType.REVIEW_PERIOD_EXPIRED));
        assertThat(leaflet.getStatus()).isEqualTo(LeafletStatus.PENDING);
        verifyNoInteractions(auditLogWriter);
    }

    @Test
    void approveReview_unknownReview_notFound() {
        when(reviewRepository.findLeafletIdById(404)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.approveReview(ADMIN_ID, 404, IP))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getErrorType()).isEqualTo(ErrorType.REVIEW_NOT_FOUND));
        verifyNoInteractions(auditLogWriter);
    }

    @Test
    void approveReview_leafletGone_notFound() {
        when(leafletRepository.findByIdForUpdate(LEAFLET_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.approveReview(ADMIN_ID, REVIEW_ID, IP))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getErrorType()).isEqualTo(ErrorType.REVIEW_NOT_FOUND));
    }

    @Test
    void rejectReview_setsReasonAndLogs() {
        service.rejectReview(ADMIN_ID, REVIEW_ID, new ReviewRejectRequest(LeafletRejectReason.BLURRY_IMAGE, "다시 찍어주세요"), IP);

        assertThat(review.getStatus()).isEqualTo(LeafletReviewStatus.REJECTED);
        assertThat(review.getRejectReasonCode()).isEqualTo(LeafletRejectReason.BLURRY_IMAGE);
        assertThat(review.getRejectMemo()).isEqualTo("다시 찍어주세요");
        assertThat(review.getReviewedBy()).isEqualTo(ADMIN_ID);
        assertThat(review.getReviewedAt()).isEqualTo(NOW);
        assertThat(leaflet.getStatus()).isEqualTo(LeafletStatus.REJECTED);
        verify(auditLogWriter).writeLog(ADMIN_ID, AdminAction.LEAFLET_REJECT, AdminTargetType.LEAFLET, LEAFLET_ID,
                Map.of("status", "PENDING"),
                Map.of("status", "REJECTED", "reviewId", REVIEW_ID, "reason", "BLURRY_IMAGE", "memo", "다시 찍어주세요"), IP);
    }

    @Test
    void rejectReview_noMemo_storesNullAndLogsNullMemo() {
        service.rejectReview(ADMIN_ID, REVIEW_ID, new ReviewRejectRequest(LeafletRejectReason.MISMATCH, null), IP);

        assertThat(review.getRejectMemo()).isNull();
        verify(auditLogWriter).writeLog(any(), any(), any(), any(), any(),
                argThat(after -> "MISMATCH".equals(after.get("reason")) && after.containsKey("memo") && after.get("memo") == null), any());
    }

    @Test
    void rejectReview_etcWithoutMemo_badRequest() {
        for (String memo : new String[]{null, "   "}) {
            assertThatThrownBy(() -> service.rejectReview(ADMIN_ID, REVIEW_ID, new ReviewRejectRequest(LeafletRejectReason.ETC, memo), IP))
                    .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getErrorType()).isEqualTo(ErrorType.REJECT_MEMO_REQUIRED));
        }
        assertThat(leaflet.getStatus()).isEqualTo(LeafletStatus.PENDING);
        verifyNoInteractions(auditLogWriter);
    }

    @Test
    void rejectReview_alreadyHandled_conflict() {
        ReflectionTestUtils.setField(review, "status", LeafletReviewStatus.APPROVED);

        assertThatThrownBy(() -> service.rejectReview(ADMIN_ID, REVIEW_ID, new ReviewRejectRequest(LeafletRejectReason.MISMATCH, null), IP))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getErrorType()).isEqualTo(ErrorType.REVIEW_ALREADY_HANDLED));
    }
}
