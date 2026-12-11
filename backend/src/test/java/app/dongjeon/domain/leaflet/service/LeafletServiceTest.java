package app.dongjeon.domain.leaflet.service;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import app.dongjeon.common.file.FileStorage;
import app.dongjeon.common.file.ImageProcessor;
import app.dongjeon.common.file.ProcessedImage;
import app.dongjeon.domain.category.entity.Category;
import app.dongjeon.domain.leaflet.dto.LeafletCreateRequest;
import app.dongjeon.domain.leaflet.dto.LeafletExtendRequest;
import app.dongjeon.domain.leaflet.dto.LeafletImageSlot;
import app.dongjeon.domain.leaflet.dto.LeafletUpdateRequest;
import app.dongjeon.domain.leaflet.dto.MyLeafletSummaryResponse;
import app.dongjeon.domain.leaflet.entity.Leaflet;
import app.dongjeon.domain.leaflet.entity.LeafletAttachment;
import app.dongjeon.domain.leaflet.entity.LeafletRejectReason;
import app.dongjeon.domain.leaflet.entity.LeafletReview;
import app.dongjeon.domain.leaflet.entity.LeafletReviewStatus;
import app.dongjeon.domain.leaflet.entity.LeafletStatus;
import app.dongjeon.domain.leaflet.repository.LeafletAttachmentRepository;
import app.dongjeon.domain.leaflet.repository.LeafletRepository;
import app.dongjeon.domain.leaflet.repository.LeafletIssueRepository;
import app.dongjeon.domain.leaflet.repository.LeafletReviewRepository;
import app.dongjeon.domain.leaflet.entity.LeafletIssue;
import app.dongjeon.domain.leaflet.entity.LeafletIssueReason;
import app.dongjeon.domain.leaflet.entity.LeafletIssueStatus;
import app.dongjeon.domain.store.entity.Store;
import app.dongjeon.domain.store.repository.StoreRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class LeafletServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 8);

    private LeafletWriter leafletWriter;
    private StoreRepository storeRepository;
    private LeafletRepository leafletRepository;
    private LeafletAttachmentRepository attachmentRepository;
    private LeafletReviewRepository reviewRepository;
    private LeafletIssueRepository issueRepository;
    private ImageProcessor imageProcessor;
    private FileStorage fileStorage;
    private LeafletService service;

    @BeforeEach
    void setUp() {
        leafletWriter = mock(LeafletWriter.class);
        storeRepository = mock(StoreRepository.class);
        when(storeRepository.findByIdAndUser_IdAndDeletedAtIsNull(12, 1)).thenReturn(Optional.of(Store.builder().build()));
        leafletRepository = mock(LeafletRepository.class);
        attachmentRepository = mock(LeafletAttachmentRepository.class);
        reviewRepository = mock(LeafletReviewRepository.class);
        issueRepository = mock(LeafletIssueRepository.class);
        imageProcessor = mock(ImageProcessor.class);
        fileStorage = mock(FileStorage.class);
        Clock clock = Clock.fixed(TODAY.atTime(10, 0).atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        service = new LeafletService(leafletWriter, storeRepository, leafletRepository, attachmentRepository, reviewRepository,
                issueRepository, imageProcessor, fileStorage, clock);
    }

    private static LeafletIssue handledIssue(Leaflet leaflet, LeafletIssueReason reason) {
        LeafletIssue issue = LeafletIssue.builder().leaflet(leaflet).deviceId("d").reasonCode(reason).build();
        issue.handle(LeafletIssueStatus.HANDLED, 9, LocalDateTime.of(2026, 12, 9, 9, 0), "내부 메모");
        return issue;
    }

    @Test
    void getMyLeafletList_hiddenReasonsFromHandled() {
        Leaflet leaflet = leaflet(3, LeafletStatus.HIDDEN);
        when(leafletRepository.findAllByStore_IdAndDeletedAtIsNullOrderByUpdatedAtDesc(12)).thenReturn(List.of(leaflet));
        when(issueRepository.findAllByLeaflet_IdInAndStatusOrderByCreatedAtAscIdAsc(List.of(3), LeafletIssueStatus.HANDLED))
                .thenReturn(List.of(handledIssue(leaflet, LeafletIssueReason.FALSE_INFO),
                        handledIssue(leaflet, LeafletIssueReason.CLOSED),
                        handledIssue(leaflet, LeafletIssueReason.FALSE_INFO)));

        MyLeafletSummaryResponse response = service.getMyLeafletList(1, 12).get(0);

        assertThat(response.hiddenReasons()).containsExactly(LeafletIssueReason.CLOSED, LeafletIssueReason.FALSE_INFO);
    }

    @Test
    void getMyLeafletList_hiddenReasonsOnlyFromHandled() {
        Leaflet ownerHidden = leaflet(3, LeafletStatus.HIDDEN);
        Leaflet draft = leaflet(4, LeafletStatus.DRAFT);
        when(leafletRepository.findAllByStore_IdAndDeletedAtIsNullOrderByUpdatedAtDesc(12))
                .thenReturn(List.of(ownerHidden, draft));
        when(issueRepository.findAllByLeaflet_IdInAndStatusOrderByCreatedAtAscIdAsc(List.of(3), LeafletIssueStatus.HANDLED))
                .thenReturn(List.of());

        List<MyLeafletSummaryResponse> responses = service.getMyLeafletList(1, 12);

        assertThat(responses).allSatisfy(r -> assertThat(r.hiddenReasons()).isEmpty());
        // 내림 단계 전단만, 처리(HANDLED)된 신고로만 찾는다. 문제없음(DISMISSED)은 사유가 되지 않는다.
        verify(issueRepository).findAllByLeaflet_IdInAndStatusOrderByCreatedAtAscIdAsc(List.of(3), LeafletIssueStatus.HANDLED);
    }

    @Test
    void getMyLeafletList_noHiddenLeaflet_skipsIssueQuery() {
        Leaflet draft = leaflet(4, LeafletStatus.DRAFT);
        when(leafletRepository.findAllByStore_IdAndDeletedAtIsNullOrderByUpdatedAtDesc(12)).thenReturn(List.of(draft));

        service.getMyLeafletList(1, 12);

        verifyNoInteractions(issueRepository);
    }

    @Test
    void createLeaflet_sixImages_rejectedBeforeProcessing() {
        List<MultipartFile> images = java.util.Collections.nCopies(6, file());

        assertThatThrownBy(() -> service.createLeaflet(1, 12, request(), images))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.LEAFLET_IMAGE_LIMIT_EXCEEDED);
        verifyNoInteractions(imageProcessor, fileStorage, leafletWriter);
    }

    @Test
    void createLeaflet_writerFails_deletesSavedFiles() {
        when(imageProcessor.processImage(any())).thenReturn(processed());
        doThrow(new ApiException(ErrorType.STORE_NOT_FOUND)).when(leafletWriter).createLeaflet(any(), any(), any(), any());

        assertThatThrownBy(() -> service.createLeaflet(1, 12, request(), List.of(file(), file())))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.STORE_NOT_FOUND);

        ArgumentCaptor<String> saved = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> deleted = ArgumentCaptor.forClass(String.class);
        verify(fileStorage, times(2)).save(saved.capture(), any());
        verify(fileStorage, times(2)).delete(deleted.capture());
        assertThat(deleted.getAllValues()).containsExactlyInAnyOrderElementsOf(saved.getAllValues());
    }

    @Test
    void createLeaflet_secondSaveFails_deletesFirstFile() {
        when(imageProcessor.processImage(any())).thenReturn(processed());
        doNothing().doThrow(new IllegalStateException("disk")).when(fileStorage).save(anyString(), any());

        assertThatThrownBy(() -> service.createLeaflet(1, 12, request(), List.of(file(), file())))
                .isInstanceOf(IllegalStateException.class);

        ArgumentCaptor<String> saved = ArgumentCaptor.forClass(String.class);
        verify(fileStorage, times(2)).save(saved.capture(), any());
        verify(fileStorage).delete(saved.getAllValues().get(0));
        verify(fileStorage, times(1)).delete(anyString());
        verifyNoInteractions(leafletWriter);
    }

    @Test
    void getMyLeafletList_noStore_storeNotFound() {
        when(storeRepository.findByIdAndUser_IdAndDeletedAtIsNull(12, 1)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getMyLeafletList(1, 12))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.STORE_NOT_FOUND);
    }

    @Test
    void getMyLeaflet_noStore_storeNotFound() {
        when(storeRepository.findByIdAndUser_IdAndDeletedAtIsNull(12, 1)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getMyLeaflet(1, 12, 3))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.STORE_NOT_FOUND);
    }

    @Test
    void createLeaflet_filePathFormat() {
        when(imageProcessor.processImage(any())).thenReturn(processed());
        when(leafletWriter.createLeaflet(any(), any(), any(), any())).thenReturn(5);

        Integer id = service.createLeaflet(1, 12, request(), List.of(file()));

        ArgumentCaptor<String> path = ArgumentCaptor.forClass(String.class);
        verify(fileStorage).save(path.capture(), any());
        assertThat(id).isEqualTo(5);
        assertThat(path.getValue()).matches("^leaflets/2026/12/[0-9a-f-]{36}\\.jpg$");
    }

    @Test
    void getMyLeaflet_otherOwner_notFound() {
        when(leafletRepository.findByIdAndStore_IdAndDeletedAtIsNull(3, 12)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getMyLeaflet(1, 12, 3))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.LEAFLET_NOT_FOUND);
    }

    @Test
    void getMyLeafletList_rejected_showsLatestRejectReason() {
        Leaflet leaflet = leaflet(3, LeafletStatus.REJECTED);
        when(leafletRepository.findAllByStore_IdAndDeletedAtIsNullOrderByUpdatedAtDesc(12)).thenReturn(List.of(leaflet));
        // 최근 순: 심사 취소 > 최근 반려 > 이전 반려
        when(reviewRepository.findAllByLeaflet_IdInOrderByIdDesc(List.of(3))).thenReturn(List.of(
                review(leaflet, LeafletReviewStatus.REJECTED, LeafletRejectReason.BLURRY_IMAGE, "최근", LocalDateTime.of(2026, 12, 6, 9, 0)),
                review(leaflet, LeafletReviewStatus.REJECTED, LeafletRejectReason.ETC, "이전", LocalDateTime.of(2026, 12, 1, 9, 0))));

        MyLeafletSummaryResponse response = service.getMyLeafletList(1, 12).get(0);

        assertThat(response.rejectReason()).isEqualTo(LeafletRejectReason.BLURRY_IMAGE);
        assertThat(response.rejectMemo()).isEqualTo("최근");
    }

    @Test
    void getMyLeafletList_canceledReviewIgnoredForRequestedAt() {
        Leaflet leaflet = leaflet(3, LeafletStatus.DRAFT);
        when(leafletRepository.findAllByStore_IdAndDeletedAtIsNullOrderByUpdatedAtDesc(12)).thenReturn(List.of(leaflet));
        when(reviewRepository.findAllByLeaflet_IdInOrderByIdDesc(List.of(3))).thenReturn(List.of(
                review(leaflet, LeafletReviewStatus.CANCELED, null, null, LocalDateTime.of(2026, 12, 7, 9, 0)),
                review(leaflet, LeafletReviewStatus.REJECTED, LeafletRejectReason.ETC, null, LocalDateTime.of(2026, 12, 1, 9, 0))));

        MyLeafletSummaryResponse response = service.getMyLeafletList(1, 12).get(0);

        assertThat(response.requestedAt()).isEqualTo(LocalDateTime.of(2026, 12, 1, 9, 0));
        assertThat(response.rejectReason()).isNull();
    }

    @Test
    void getMyLeafletList_coverImageIsSortOrderZero() {
        Leaflet leaflet = leaflet(3, LeafletStatus.DRAFT);
        when(leafletRepository.findAllByStore_IdAndDeletedAtIsNullOrderByUpdatedAtDesc(12)).thenReturn(List.of(leaflet));
        when(attachmentRepository.findAllByLeaflet_IdInAndDeletedAtIsNullOrderBySortOrderAsc(List.of(3))).thenReturn(List.of(
                attachment(leaflet, "leaflets/a.jpg", 0), attachment(leaflet, "leaflets/b.jpg", 1)));

        MyLeafletSummaryResponse response = service.getMyLeafletList(1, 12).get(0);

        assertThat(response.coverImageUrl()).isEqualTo("/files/leaflets/a.jpg");
        assertThat(response.categoryCode()).isEqualTo("fitness");
    }

    @Test
    void updateLeaflet_newImages_savedThenPassedToWriterWithSlots() {
        when(imageProcessor.processImage(any())).thenReturn(processed());
        LeafletUpdateRequest request = updateRequest(slot(11, null), slot(null, 0));

        service.updateLeaflet(1, 12, 5, request, List.of(file()));

        ArgumentCaptor<List<StoredImage>> stored = ArgumentCaptor.forClass(List.class);
        verify(leafletWriter).updateLeaflet(org.mockito.ArgumentMatchers.eq(1), org.mockito.ArgumentMatchers.eq(12), org.mockito.ArgumentMatchers.eq(5),
                org.mockito.ArgumentMatchers.eq(request), stored.capture());
        assertThat(stored.getValue()).hasSize(1);
        assertThat(stored.getValue().get(0).filePath()).startsWith("leaflets/2026/12/").endsWith(".jpg");
    }

    @Test
    void updateLeaflet_foreignAttachmentId_rejected() {
        when(imageProcessor.processImage(any())).thenReturn(processed());
        doThrow(new ApiException(ErrorType.INVALID_REQUEST)).when(leafletWriter).updateLeaflet(any(), any(), any(), any(), any());

        assertThatThrownBy(() -> service.updateLeaflet(1, 12, 5, updateRequest(slot(99, null), slot(null, 0)), List.of(file())))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.INVALID_REQUEST);

        ArgumentCaptor<String> saved = ArgumentCaptor.forClass(String.class);
        verify(fileStorage).save(saved.capture(), any());
        verify(fileStorage).delete(saved.getValue());
    }

    @Test
    void updateLeaflet_unreferencedNewFile_rejected() {
        assertUpdateInvalid(updateRequest(slot(11, null)), List.of(file()));
    }

    @Test
    void updateLeaflet_newFileIndexOutOfRange_rejected() {
        assertUpdateInvalid(updateRequest(slot(null, 1)), List.of(file()));
    }

    @Test
    void updateLeaflet_duplicateNewFileIndex_rejected() {
        assertUpdateInvalid(updateRequest(slot(null, 0), slot(null, 0)), List.of(file()));
    }

    @Test
    void updateLeaflet_slotWithBothValues_rejected() {
        assertUpdateInvalid(updateRequest(slot(11, 0)), List.of(file()));
    }

    @Test
    void updateLeaflet_slotWithNeitherValue_rejected() {
        assertUpdateInvalid(updateRequest(slot(null, null)), List.of());
    }

    @Test
    void updateLeaflet_sixSlots_rejected() {
        LeafletUpdateRequest request = updateRequest(slot(1, null), slot(2, null), slot(3, null), slot(4, null),
                slot(5, null), slot(6, null));

        assertThatThrownBy(() -> service.updateLeaflet(1, 12, 5, request, List.of()))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.LEAFLET_IMAGE_LIMIT_EXCEEDED);
        verifyNoInteractions(imageProcessor, fileStorage, leafletWriter);
    }

    @Test
    void updateLeaflet_nullImages_treatedAsEmpty() {
        service.updateLeaflet(1, 12, 5, updateRequest(slot(11, null)), null);

        verify(leafletWriter).updateLeaflet(any(), any(), any(), any(), org.mockito.ArgumentMatchers.eq(List.of()));
    }

    @Test
    void actions_delegateToWriter() {
        service.requestReview(1, 12, 5);
        service.cancelReview(1, 12, 5);
        service.hideLeaflet(1, 12, 5);
        service.deleteLeaflet(1, 12, 5);
        LeafletExtendRequest extend = new LeafletExtendRequest(TODAY);
        service.extendLeaflet(1, 12, 5, extend);
        when(leafletWriter.repostLeaflet(1, 12, 5)).thenReturn(8);

        assertThat(service.repostLeaflet(1, 12, 5)).isEqualTo(8);
        verify(leafletWriter).requestReview(1, 12, 5);
        verify(leafletWriter).cancelReview(1, 12, 5);
        verify(leafletWriter).hideLeaflet(1, 12, 5);
        verify(leafletWriter).deleteLeaflet(1, 12, 5);
        verify(leafletWriter).extendLeaflet(1, 12, 5, extend);
    }

    private void assertUpdateInvalid(LeafletUpdateRequest request, List<MultipartFile> files) {
        assertThatThrownBy(() -> service.updateLeaflet(1, 12, 5, request, files))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.INVALID_REQUEST);
        verifyNoInteractions(imageProcessor, fileStorage, leafletWriter);
    }

    private static LeafletImageSlot slot(Integer attachmentId, Integer newFileIndex) {
        return new LeafletImageSlot(attachmentId, newFileIndex);
    }

    private static LeafletUpdateRequest updateRequest(LeafletImageSlot... slots) {
        return new LeafletUpdateRequest(2, "제목", "한 줄", null, null, TODAY, TODAY.plusDays(5), List.of("A"),
                List.of(slots));
    }

    private static MultipartFile file() {
        return new MockMultipartFile("images", "a.png", "image/png", new byte[]{1});
    }

    private static ProcessedImage processed() {
        return new ProcessedImage(new byte[]{1, 2, 3}, 100, 80, "a.png");
    }

    private static LeafletCreateRequest request() {
        return new LeafletCreateRequest(2, "제목", "한 줄", null, null, TODAY, TODAY.plusDays(5), List.of("A"), false);
    }

    private static Leaflet leaflet(int id, LeafletStatus status) {
        Leaflet leaflet = Leaflet.builder()
                .category(Category.builder().code("fitness").build())
                .title("제목").summary("한 줄")
                .startAt(LocalDateTime.of(2026, 12, 10, 0, 0))
                .endAt(LocalDateTime.of(2026, 12, 20, 23, 59, 59))
                .build();
        ReflectionTestUtils.setField(leaflet, "id", id);
        leaflet.changeStatus(status);
        return leaflet;
    }

    private static LeafletReview review(Leaflet leaflet, LeafletReviewStatus status, LeafletRejectReason reason,
                                        String memo, LocalDateTime requestedAt) {
        LeafletReview review = LeafletReview.builder().leaflet(leaflet).requestedBy(1).build();
        ReflectionTestUtils.setField(review, "status", status);
        ReflectionTestUtils.setField(review, "rejectReasonCode", reason);
        ReflectionTestUtils.setField(review, "rejectMemo", memo);
        ReflectionTestUtils.setField(review, "requestedAt", requestedAt);
        return review;
    }

    private static LeafletAttachment attachment(Leaflet leaflet, String path, int sortOrder) {
        return LeafletAttachment.builder().leaflet(leaflet).filePath(path).sortOrder(sortOrder).build();
    }
}
