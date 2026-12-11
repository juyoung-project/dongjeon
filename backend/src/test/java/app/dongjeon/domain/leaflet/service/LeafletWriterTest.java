package app.dongjeon.domain.leaflet.service;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import app.dongjeon.domain.category.entity.Category;
import app.dongjeon.domain.category.repository.CategoryRepository;
import app.dongjeon.domain.leaflet.dto.LeafletCreateRequest;
import app.dongjeon.domain.leaflet.dto.LeafletExtendRequest;
import app.dongjeon.domain.leaflet.dto.LeafletImageSlot;
import app.dongjeon.domain.leaflet.dto.LeafletUpdateRequest;
import app.dongjeon.domain.leaflet.entity.Leaflet;
import app.dongjeon.domain.leaflet.entity.LeafletAttachment;
import app.dongjeon.domain.leaflet.entity.LeafletFileType;
import app.dongjeon.domain.leaflet.entity.LeafletPhase;
import app.dongjeon.domain.leaflet.entity.LeafletReview;
import app.dongjeon.domain.leaflet.entity.LeafletReviewStatus;
import app.dongjeon.domain.leaflet.entity.LeafletStatus;
import app.dongjeon.domain.leaflet.repository.LeafletAttachmentRepository;
import app.dongjeon.domain.leaflet.repository.LeafletRepository;
import app.dongjeon.domain.leaflet.repository.LeafletReviewRepository;
import app.dongjeon.domain.region.entity.Region;
import app.dongjeon.domain.region.repository.RegionRepository;
import app.dongjeon.domain.store.entity.Store;
import app.dongjeon.domain.store.entity.StoreStatus;
import app.dongjeon.domain.store.repository.StoreRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LeafletWriterTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 8);

    private StoreRepository storeRepository;
    private CategoryRepository categoryRepository;
    private RegionRepository regionRepository;
    private LeafletRepository leafletRepository;
    private LeafletAttachmentRepository attachmentRepository;
    private LeafletReviewRepository reviewRepository;
    private LeafletWriter writer;
    private Store store;

    @BeforeEach
    void setUp() {
        storeRepository = mock(StoreRepository.class);
        categoryRepository = mock(CategoryRepository.class);
        regionRepository = mock(RegionRepository.class);
        leafletRepository = mock(LeafletRepository.class);
        attachmentRepository = mock(LeafletAttachmentRepository.class);
        reviewRepository = mock(LeafletReviewRepository.class);
        Clock clock = Clock.fixed(TODAY.atTime(10, 0).atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        writer = new LeafletWriter(storeRepository, categoryRepository, regionRepository, leafletRepository,
                attachmentRepository, reviewRepository, clock);

        store = Store.builder().name("봉명 헬스").build();
        when(storeRepository.findByIdAndUser_IdAndDeletedAtIsNull(12, 1)).thenReturn(Optional.of(store));
        when(categoryRepository.findByIdAndActiveTrueAndDeletedAtIsNull(2))
                .thenReturn(Optional.of(Category.builder().code("fitness").build()));
        when(regionRepository.countByCodeInAndOpenTrueAndActiveTrueAndDeletedAtIsNull(any())).thenAnswer(
                invocation -> (long) ((java.util.Collection<?>) invocation.getArgument(0)).size());
        when(regionRepository.findAllByCodeInAndOpenTrueAndActiveTrueAndDeletedAtIsNull(any())).thenAnswer(
                invocation -> ((java.util.Collection<String>) invocation.<java.util.Collection<String>>getArgument(0))
                        .stream().map(code -> Region.builder().code(code).build()).toList());
        when(leafletRepository.save(any(Leaflet.class))).thenAnswer(invocation -> {
            Leaflet saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 9);
            return saved;
        });
    }

    @Test
    void createLeaflet_draft_savesWithoutReview() {
        Integer id = writer.createLeaflet(1, 12, request(false, "2026-12-10", "2026-12-20", List.of("A")), List.of());

        Leaflet saved = savedLeaflet();
        assertThat(id).isEqualTo(9);
        assertThat(saved.getStatus()).isEqualTo(LeafletStatus.DRAFT);
        assertThat(saved.getStartAt()).isEqualTo(LocalDateTime.of(2026, 12, 10, 0, 0, 0));
        assertThat(saved.getEndAt()).isEqualTo(LocalDateTime.of(2026, 12, 20, 23, 59, 59));
        assertThat(saved.getRegionCodes()).containsExactly("A");
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void createLeaflet_requestReview_pendingWithReviewRow() {
        writer.createLeaflet(1, 12, request(true, "2026-12-10", "2026-12-20", List.of("A")), List.of(image("a")));

        ArgumentCaptor<LeafletReview> review = ArgumentCaptor.forClass(LeafletReview.class);
        verify(reviewRepository).save(review.capture());
        assertThat(savedLeaflet().getStatus()).isEqualTo(LeafletStatus.PENDING);
        assertThat(review.getValue().getStatus()).isEqualTo(LeafletReviewStatus.PENDING);
        assertThat(review.getValue().getRequestedBy()).isEqualTo(1);
    }

    @Test
    void createLeaflet_requestReviewWithoutImage_rejected() {
        assertError(request(true, "2026-12-10", "2026-12-20", List.of("A")), List.of(), ErrorType.LEAFLET_IMAGE_REQUIRED);
    }

    @Test
    void createLeaflet_requestReviewWithoutRegion_rejected() {
        assertError(request(true, "2026-12-10", "2026-12-20", List.of()), List.of(image("a")),
                ErrorType.LEAFLET_REGION_REQUIRED);
    }

    @Test
    void createLeaflet_requestReviewEndDatePassed_rejected() {
        assertError(request(true, "2026-12-01", "2026-12-07", List.of("A")), List.of(image("a")),
                ErrorType.LEAFLET_PERIOD_EXPIRED);
    }

    @Test
    void createLeaflet_period91Days_rejected() {
        assertError(request(false, "2026-12-08", "2027-03-08", List.of("A")), List.of(), ErrorType.LEAFLET_PERIOD_INVALID);
    }

    @Test
    void createLeaflet_period90Days_ok() {
        writer.createLeaflet(1, 12, request(false, "2026-12-08", "2027-03-07", List.of("A")), List.of());

        verify(leafletRepository).save(any(Leaflet.class));
    }

    @Test
    void createLeaflet_startAfterEnd_rejected() {
        assertError(request(false, "2026-12-21", "2026-12-20", List.of("A")), List.of(), ErrorType.LEAFLET_PERIOD_INVALID);
    }

    @Test
    void createLeaflet_fiveRegions_rejected() {
        assertError(request(false, "2026-12-10", "2026-12-20", List.of("A", "B", "C", "D", "E")), List.of(),
                ErrorType.LEAFLET_REGION_INVALID);
    }

    @Test
    void createLeaflet_duplicateRegion_rejected() {
        assertError(request(false, "2026-12-10", "2026-12-20", List.of("A", "A")), List.of(),
                ErrorType.LEAFLET_REGION_INVALID);
    }

    @Test
    void createLeaflet_inactiveRegion_rejected() {
        doReturn(1L).when(regionRepository).countByCodeInAndOpenTrueAndActiveTrueAndDeletedAtIsNull(any());

        assertError(request(false, "2026-12-10", "2026-12-20", List.of("A", "B")), List.of(),
                ErrorType.LEAFLET_REGION_INVALID);
    }

    @Test
    void createLeaflet_inactiveCategory_rejected() {
        when(categoryRepository.findByIdAndActiveTrueAndDeletedAtIsNull(2)).thenReturn(Optional.empty());

        assertError(request(false, "2026-12-10", "2026-12-20", List.of("A")), List.of(), ErrorType.CATEGORY_INVALID);
    }

    @Test
    void createLeaflet_inactiveStore_rejected() {
        ReflectionTestUtils.setField(store, "status", StoreStatus.INACTIVE);

        assertError(request(false, "2026-12-10", "2026-12-20", List.of("A")), List.of(), ErrorType.STORE_NOT_ACTIVE);
    }

    @Test
    void createLeaflet_noStore_rejected() {
        when(storeRepository.findByIdAndUser_IdAndDeletedAtIsNull(12, 1)).thenReturn(Optional.empty());

        assertError(request(false, "2026-12-10", "2026-12-20", List.of("A")), List.of(), ErrorType.STORE_NOT_FOUND);
    }

    @Test
    void createLeaflet_imagesSavedInOrder() {
        writer.createLeaflet(1, 12, request(false, "2026-12-10", "2026-12-20", List.of("A")),
                List.of(image("a"), image("b")));

        ArgumentCaptor<LeafletAttachment> captor = ArgumentCaptor.forClass(LeafletAttachment.class);
        verify(attachmentRepository, times(2)).save(captor.capture());
        List<LeafletAttachment> saved = captor.getAllValues();
        assertThat(saved).extracting(LeafletAttachment::getSortOrder).containsExactly(0, 1);
        assertThat(saved).extracting(LeafletAttachment::getFilePath).containsExactly("a", "b");
        assertThat(saved).allSatisfy(attachment -> {
            assertThat(attachment.getFileType()).isEqualTo(LeafletFileType.ORIGINAL);
            assertThat(attachment.getMimeType()).isEqualTo("image/jpeg");
            assertThat(attachment.getFileExt()).isEqualTo("jpg");
        });
    }

    // ---- 수정과 상태 동작 ----

    private static final List<String> ACTIONS = List.of("update", "requestReview", "cancelReview", "extend", "hide",
            "repost", "delete");

    static Stream<Arguments> actionByPhase() {
        Set<String> draft = Set.of("update", "requestReview", "delete");
        Set<String> pending = Set.of("cancelReview");
        Set<String> live = Set.of("update", "extend", "hide");
        Set<String> closed = Set.of("repost");
        return Stream.of(
                        Map.entry(LeafletPhase.DRAFT, draft),
                        Map.entry(LeafletPhase.PENDING, pending),
                        Map.entry(LeafletPhase.REJECTED, Set.of("update", "requestReview")),
                        Map.entry(LeafletPhase.SCHEDULED, live),
                        Map.entry(LeafletPhase.LIVE, live),
                        Map.entry(LeafletPhase.EXPIRED, closed),
                        Map.entry(LeafletPhase.HIDDEN, closed))
                .flatMap(entry -> ACTIONS.stream()
                        .map(action -> Arguments.of(entry.getKey(), action, entry.getValue().contains(action))));
    }

    @ParameterizedTest
    @MethodSource("actionByPhase")
    void actionByPhase(LeafletPhase phase, String action, boolean allowed) {
        givenLeaflet(leafletOf(phase));

        if (allowed) {
            assertThatCode(() -> perform(action)).doesNotThrowAnyException();
        } else {
            assertThatThrownBy(() -> perform(action))
                    .isInstanceOf(ApiException.class)
                    .extracting("errorType").isEqualTo(ErrorType.LEAFLET_ACTION_NOT_ALLOWED);
        }
    }

    @Test
    void updateLeaflet_live_becomesPendingWithReviewRow_keepsApprovedAt() {
        Leaflet leaflet = leafletOf(LeafletPhase.LIVE);
        LocalDateTime approvedAt = LocalDateTime.of(2026, 12, 2, 9, 0);
        ReflectionTestUtils.setField(leaflet, "approvedAt", approvedAt);
        givenLeaflet(leaflet);

        writer.updateLeaflet(1, 12, 5, updateRequest(slot(11, null)), List.of());

        ArgumentCaptor<LeafletReview> review = ArgumentCaptor.forClass(LeafletReview.class);
        verify(reviewRepository).save(review.capture());
        assertThat(leaflet.getStatus()).isEqualTo(LeafletStatus.PENDING);
        assertThat(leaflet.getApprovedAt()).isEqualTo(approvedAt);
        assertThat(review.getValue().getRequestedBy()).isEqualTo(1);
        assertThat(leaflet.getTitle()).isEqualTo("수정 제목");
    }

    @Test
    void updateLeaflet_live_withoutImages_rejected() {
        givenLeaflet(leafletOf(LeafletPhase.LIVE));

        assertThatThrownBy(() -> writer.updateLeaflet(1, 12, 5, updateRequest(), List.of()))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.LEAFLET_IMAGE_REQUIRED);
    }

    @Test
    void updateLeaflet_draft_staysDraft() {
        Leaflet leaflet = leafletOf(LeafletPhase.DRAFT);
        givenLeaflet(leaflet);

        writer.updateLeaflet(1, 12, 5, updateRequest(), List.of());

        assertThat(leaflet.getStatus()).isEqualTo(LeafletStatus.DRAFT);
        assertThat(leaflet.getTitle()).isEqualTo("수정 제목");
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void updateLeaflet_invalidPeriod_rejected() {
        givenLeaflet(leafletOf(LeafletPhase.DRAFT));
        LeafletUpdateRequest request = new LeafletUpdateRequest(2, "수정 제목", "한 줄", null, null,
                LocalDate.parse("2026-12-21"), LocalDate.parse("2026-12-20"), List.of("A"), List.of());

        assertThatThrownBy(() -> writer.updateLeaflet(1, 12, 5, request, List.of()))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.LEAFLET_PERIOD_INVALID);
    }

    @Test
    void updateLeaflet_reordersAndRemovesImages() {
        Leaflet leaflet = leafletOf(LeafletPhase.DRAFT);
        LeafletAttachment a = attachment(leaflet, 11, "a", 0);
        LeafletAttachment b = attachment(leaflet, 12, "b", 1);
        givenLeaflet(leaflet, a, b);

        writer.updateLeaflet(1, 12, 5, updateRequest(slot(null, 0), slot(11, null)), List.of(image("n")));

        ArgumentCaptor<LeafletAttachment> saved = ArgumentCaptor.forClass(LeafletAttachment.class);
        verify(attachmentRepository).save(saved.capture());
        assertThat(saved.getValue().getFilePath()).isEqualTo("n");
        assertThat(saved.getValue().getSortOrder()).isEqualTo(0);
        assertThat(a.getSortOrder()).isEqualTo(1);
        assertThat(a.getDeletedAt()).isNull();
        assertThat(b.getDeletedAt()).isNotNull();
    }

    @Test
    void updateLeaflet_foreignAttachmentId_rejected() {
        Leaflet leaflet = leafletOf(LeafletPhase.DRAFT);
        givenLeaflet(leaflet);

        assertThatThrownBy(() -> writer.updateLeaflet(1, 12, 5, updateRequest(slot(99, null)), List.of()))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.INVALID_REQUEST);
    }

    @Test
    void updateLeaflet_duplicateAttachmentId_rejected() {
        givenLeaflet(leafletOf(LeafletPhase.DRAFT));

        assertThatThrownBy(() -> writer.updateLeaflet(1, 12, 5, updateRequest(slot(11, null), slot(11, null)), List.of()))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.INVALID_REQUEST);
    }

    @Test
    void updateLeaflet_inactiveStore_rejected() {
        givenLeaflet(leafletOf(LeafletPhase.DRAFT));
        ReflectionTestUtils.setField(store, "status", StoreStatus.INACTIVE);

        assertThatThrownBy(() -> writer.updateLeaflet(1, 12, 5, updateRequest(), List.of()))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.STORE_NOT_ACTIVE);
    }

    @Test
    void hideLeaflet_inactiveStore_allowed() {
        Leaflet leaflet = leafletOf(LeafletPhase.LIVE);
        givenLeaflet(leaflet);
        ReflectionTestUtils.setField(store, "status", StoreStatus.INACTIVE);

        writer.hideLeaflet(1, 12, 5);

        assertThat(leaflet.getStatus()).isEqualTo(LeafletStatus.HIDDEN);
    }

    @Test
    void hideLeaflet_live_hiddenWithHiddenAt() {
        Leaflet leaflet = leafletOf(LeafletPhase.LIVE);
        givenLeaflet(leaflet);

        writer.hideLeaflet(1, 12, 5);

        assertThat(leaflet.getStatus()).isEqualTo(LeafletStatus.HIDDEN);
        assertThat(leaflet.getHiddenAt()).isEqualTo(TODAY.atTime(10, 0));
    }

    @Test
    void requestReview_draft_pendingWithReviewRow() {
        Leaflet leaflet = leafletOf(LeafletPhase.DRAFT);
        givenLeaflet(leaflet);

        writer.requestReview(1, 12, 5);

        assertThat(leaflet.getStatus()).isEqualTo(LeafletStatus.PENDING);
        verify(reviewRepository).save(any(LeafletReview.class));
    }

    @Test
    void requestReview_inactiveRegion_rejected() {
        givenLeaflet(leafletOf(LeafletPhase.DRAFT));
        doReturn(0L).when(regionRepository).countByCodeInAndOpenTrueAndActiveTrueAndDeletedAtIsNull(any());

        assertThatThrownBy(() -> writer.requestReview(1, 12, 5))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.LEAFLET_REGION_INVALID);
    }

    @Test
    void requestReview_noImage_rejected() {
        givenLeaflet(leafletOf(LeafletPhase.DRAFT), List.of());

        assertThatThrownBy(() -> writer.requestReview(1, 12, 5))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.LEAFLET_IMAGE_REQUIRED);
    }

    @Test
    void cancelReview_marksLatestPendingCanceled_leafletDraft() {
        Leaflet leaflet = leafletOf(LeafletPhase.PENDING);
        givenLeaflet(leaflet);
        LeafletReview review = LeafletReview.builder().leaflet(leaflet).requestedBy(1).build();
        when(reviewRepository.findFirstByLeaflet_IdAndStatusOrderByIdDesc(5, LeafletReviewStatus.PENDING))
                .thenReturn(Optional.of(review));

        writer.cancelReview(1, 12, 5);

        assertThat(review.getStatus()).isEqualTo(LeafletReviewStatus.CANCELED);
        assertThat(leaflet.getStatus()).isEqualTo(LeafletStatus.DRAFT);
    }

    @Test
    void extendLeaflet_ok() {
        Leaflet leaflet = leafletOf(LeafletPhase.LIVE);
        givenLeaflet(leaflet);

        writer.extendLeaflet(1, 12, 5, new LeafletExtendRequest(LocalDate.parse("2026-12-25")));

        assertThat(leaflet.getEndAt()).isEqualTo(LocalDateTime.of(2026, 12, 25, 23, 59, 59));
        assertThat(leaflet.getStatus()).isEqualTo(LeafletStatus.APPROVED);
    }

    @Test
    void extendLeaflet_notLater_rejected() {
        givenLeaflet(leafletOf(LeafletPhase.LIVE));

        assertExtendRejected("2026-12-20");
    }

    @Test
    void extendLeaflet_beyond90Days_rejected() {
        givenLeaflet(leafletOf(LeafletPhase.LIVE));

        assertExtendRejected("2027-03-01");
    }

    @Test
    void repostLeaflet_expired_copiesContentRegionsAndImagePaths() {
        Leaflet original = leafletOf(LeafletPhase.EXPIRED);
        LeafletAttachment a = attachment(original, 11, "a", 0);
        LeafletAttachment b = attachment(original, 12, "b", 1);
        givenLeaflet(original, a, b);

        Integer id = writer.repostLeaflet(1, 12, 5);

        Leaflet copy = savedLeaflet();
        ArgumentCaptor<LeafletAttachment> saved = ArgumentCaptor.forClass(LeafletAttachment.class);
        verify(attachmentRepository, times(2)).save(saved.capture());
        assertThat(id).isEqualTo(9);
        assertThat(copy).isNotSameAs(original);
        assertThat(copy.getStatus()).isEqualTo(LeafletStatus.DRAFT);
        assertThat(copy.getTitle()).isEqualTo(original.getTitle());
        assertThat(copy.getRegionCodes()).containsExactly("A");
        assertThat(copy.getStartAt()).isEqualTo(original.getStartAt());
        assertThat(copy.getEndAt()).isEqualTo(original.getEndAt());
        assertThat(saved.getAllValues()).extracting(LeafletAttachment::getFilePath).containsExactly("a", "b");
        assertThat(saved.getAllValues()).extracting(LeafletAttachment::getSortOrder).containsExactly(0, 1);
        assertThat(saved.getAllValues()).allSatisfy(attachment -> assertThat(attachment.getLeaflet()).isSameAs(copy));
        assertThat(original.getStatus()).isEqualTo(LeafletStatus.APPROVED);
    }

    @Test
    void repostLeaflet_closedRegion_droppedFromCopy() {
        givenLeaflet(leafletOf(LeafletPhase.EXPIRED));
        doReturn(List.of()).when(regionRepository).findAllByCodeInAndOpenTrueAndActiveTrueAndDeletedAtIsNull(any());

        writer.repostLeaflet(1, 12, 5);

        assertThat(savedLeaflet().getRegionCodes()).isEmpty();
    }

    @Test
    void repostLeaflet_inactiveStore_rejected() {
        givenLeaflet(leafletOf(LeafletPhase.HIDDEN));
        ReflectionTestUtils.setField(store, "status", StoreStatus.INACTIVE);

        assertThatThrownBy(() -> writer.repostLeaflet(1, 12, 5))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.STORE_NOT_ACTIVE);
    }

    @Test
    void deleteLeaflet_draft_softDeleted() {
        Leaflet leaflet = leafletOf(LeafletPhase.DRAFT);
        givenLeaflet(leaflet);

        writer.deleteLeaflet(1, 12, 5);

        assertThat(leaflet.getDeletedAt()).isNotNull();
    }

    @Test
    void actions_noStore_storeNotFound() {
        when(storeRepository.findByIdAndUser_IdAndDeletedAtIsNull(12, 1)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> writer.hideLeaflet(1, 12, 5))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.STORE_NOT_FOUND);
    }

    @Test
    void actions_foreignLeaflet_notFound() {
        assertThatThrownBy(() -> writer.hideLeaflet(1, 12, 77))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.LEAFLET_NOT_FOUND);
        verifyNoInteractions(reviewRepository);
    }

    private void perform(String action) {
        switch (action) {
            case "update" -> writer.updateLeaflet(1, 12, 5, updateRequest(slot(11, null)), List.of());
            case "requestReview" -> writer.requestReview(1, 12, 5);
            case "cancelReview" -> writer.cancelReview(1, 12, 5);
            case "extend" -> writer.extendLeaflet(1, 12, 5, new LeafletExtendRequest(LocalDate.parse("2026-12-25")));
            case "hide" -> writer.hideLeaflet(1, 12, 5);
            case "repost" -> writer.repostLeaflet(1, 12, 5);
            case "delete" -> writer.deleteLeaflet(1, 12, 5);
            default -> throw new IllegalArgumentException(action);
        }
    }

    private void assertExtendRejected(String endDate) {
        assertThatThrownBy(() -> writer.extendLeaflet(1, 12, 5, new LeafletExtendRequest(LocalDate.parse(endDate))))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.LEAFLET_EXTEND_INVALID);
    }

    private void givenLeaflet(Leaflet leaflet) {
        givenLeaflet(leaflet, attachment(leaflet, 11, "a", 0));
    }

    private void givenLeaflet(Leaflet leaflet, LeafletAttachment... attachments) {
        givenLeaflet(leaflet, List.of(attachments));
    }

    private void givenLeaflet(Leaflet leaflet, List<LeafletAttachment> attachments) {
        when(leafletRepository.findByIdAndStoreForUpdate(5, 12)).thenReturn(Optional.of(leaflet));
        when(attachmentRepository.findAllByLeaflet_IdInAndDeletedAtIsNullOrderBySortOrderAsc(List.of(5)))
                .thenReturn(attachments);
    }

    // 2026-12-08 기준. SCHEDULED 는 12-10 시작, LIVE 는 진행 중, EXPIRED 는 12-05 종료.
    private Leaflet leafletOf(LeafletPhase phase) {
        boolean approved = phase == LeafletPhase.SCHEDULED || phase == LeafletPhase.LIVE || phase == LeafletPhase.EXPIRED;
        LocalDate start = phase == LeafletPhase.SCHEDULED ? LocalDate.of(2026, 12, 10) : LocalDate.of(2026, 12, 1);
        LocalDate end = phase == LeafletPhase.EXPIRED ? LocalDate.of(2026, 12, 5) : LocalDate.of(2026, 12, 20);
        Leaflet leaflet = Leaflet.builder()
                .store(store)
                .category(Category.builder().code("fitness").build())
                .title("제목").summary("한 줄")
                .startAt(start.atStartOfDay()).endAt(end.atTime(23, 59, 59))
                .regionCodes(Set.of("A"))
                .build();
        ReflectionTestUtils.setField(leaflet, "id", 5);
        ReflectionTestUtils.setField(leaflet, "status", approved ? LeafletStatus.APPROVED : LeafletStatus.valueOf(phase.name()));
        return leaflet;
    }

    private static LeafletAttachment attachment(Leaflet leaflet, int id, String path, int sortOrder) {
        LeafletAttachment attachment = LeafletAttachment.builder().leaflet(leaflet).filePath(path)
                .fileName("원본.png").fileSize(1000).width(800).height(600).sortOrder(sortOrder).build();
        ReflectionTestUtils.setField(attachment, "id", id);
        return attachment;
    }

    private static LeafletImageSlot slot(Integer attachmentId, Integer newFileIndex) {
        return new LeafletImageSlot(attachmentId, newFileIndex);
    }

    private static LeafletUpdateRequest updateRequest(LeafletImageSlot... slots) {
        return new LeafletUpdateRequest(2, "수정 제목", "한 줄", null, null, LocalDate.parse("2026-12-10"),
                LocalDate.parse("2026-12-20"), List.of("A"), List.of(slots));
    }

    private void assertError(LeafletCreateRequest request, List<StoredImage> images, ErrorType type) {
        assertThatThrownBy(() -> writer.createLeaflet(1, 12, request, images))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(type);
    }

    private Leaflet savedLeaflet() {
        ArgumentCaptor<Leaflet> captor = ArgumentCaptor.forClass(Leaflet.class);
        verify(leafletRepository).save(captor.capture());
        return captor.getValue();
    }

    private static StoredImage image(String path) {
        return new StoredImage(path, "원본.png", 1000, 800, 600);
    }

    private static LeafletCreateRequest request(boolean requestReview, String start, String end, List<String> regions) {
        return new LeafletCreateRequest(2, "제목", "한 줄", null, null, LocalDate.parse(start), LocalDate.parse(end),
                regions, requestReview);
    }
}
