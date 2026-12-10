package app.dongjeon.domain.leaflet.service;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import app.dongjeon.common.file.FileStorage;
import app.dongjeon.common.file.ImageProcessor;
import app.dongjeon.common.file.ProcessedImage;
import app.dongjeon.domain.leaflet.dto.LeafletCreateRequest;
import app.dongjeon.domain.leaflet.dto.LeafletExtendRequest;
import app.dongjeon.domain.leaflet.dto.LeafletImageSlot;
import app.dongjeon.domain.leaflet.dto.LeafletUpdateRequest;
import app.dongjeon.domain.leaflet.dto.LeafletImageResponse;
import app.dongjeon.domain.leaflet.dto.MyLeafletDetailResponse;
import app.dongjeon.domain.leaflet.dto.MyLeafletSummaryResponse;
import app.dongjeon.domain.leaflet.entity.Leaflet;
import app.dongjeon.domain.leaflet.entity.LeafletAttachment;
import app.dongjeon.domain.leaflet.entity.LeafletPhase;
import app.dongjeon.domain.leaflet.entity.LeafletReview;
import app.dongjeon.domain.leaflet.entity.LeafletReviewStatus;
import app.dongjeon.domain.leaflet.repository.LeafletAttachmentRepository;
import app.dongjeon.domain.leaflet.repository.LeafletRepository;
import app.dongjeon.domain.leaflet.repository.LeafletReviewRepository;
import app.dongjeon.domain.store.repository.StoreRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class LeafletService {

    static final int MAX_IMAGES = 5;

    private final LeafletWriter leafletWriter;
    private final StoreRepository storeRepository;
    private final LeafletRepository leafletRepository;
    private final LeafletAttachmentRepository leafletAttachmentRepository;
    private final LeafletReviewRepository leafletReviewRepository;
    private final ImageProcessor imageProcessor;
    private final FileStorage fileStorage;
    private final Clock clock;

    // 파일 저장은 트랜잭션 밖에서 하고, DB 저장이 실패하면 저장한 파일을 지운다.
    public Integer createLeaflet(Integer userId, LeafletCreateRequest request, List<MultipartFile> images) {
        return withStoredImages(images, stored -> leafletWriter.createLeaflet(userId, request, stored));
    }

    public void updateLeaflet(Integer userId, Integer leafletId, LeafletUpdateRequest request,
                              List<MultipartFile> newImages) {
        List<MultipartFile> files = newImages == null ? List.of() : newImages;
        validateSlots(request.images(), files.size());
        withStoredImages(files, stored -> {
            leafletWriter.updateLeaflet(userId, leafletId, request, stored);
            return null;
        });
    }

    public void requestReview(Integer userId, Integer leafletId) {
        leafletWriter.requestReview(userId, leafletId);
    }

    public void cancelReview(Integer userId, Integer leafletId) {
        leafletWriter.cancelReview(userId, leafletId);
    }

    public void extendLeaflet(Integer userId, Integer leafletId, LeafletExtendRequest request) {
        leafletWriter.extendLeaflet(userId, leafletId, request);
    }

    public void hideLeaflet(Integer userId, Integer leafletId) {
        leafletWriter.hideLeaflet(userId, leafletId);
    }

    public Integer repostLeaflet(Integer userId, Integer leafletId) {
        return leafletWriter.repostLeaflet(userId, leafletId);
    }

    public void deleteLeaflet(Integer userId, Integer leafletId) {
        leafletWriter.deleteLeaflet(userId, leafletId);
    }

    @Transactional(readOnly = true)
    public List<MyLeafletSummaryResponse> getMyLeafletList(Integer userId) {
        checkStoreExists(userId);
        List<Leaflet> leaflets = leafletRepository.findAllByStore_User_IdAndDeletedAtIsNullOrderByUpdatedAtDesc(userId);
        if (leaflets.isEmpty()) {
            return List.of();
        }
        List<Integer> ids = leaflets.stream().map(Leaflet::getId).toList();
        Map<Integer, List<LeafletAttachment>> attachments = leafletAttachmentRepository
                .findAllByLeaflet_IdInAndDeletedAtIsNullOrderBySortOrderAsc(ids).stream()
                .collect(Collectors.groupingBy(a -> a.getLeaflet().getId()));
        Map<Integer, List<LeafletReview>> reviews = leafletReviewRepository
                .findAllByLeaflet_IdInOrderByIdDesc(ids).stream()
                .collect(Collectors.groupingBy(r -> r.getLeaflet().getId()));
        LocalDateTime now = LocalDateTime.now(clock);

        return leaflets.stream()
                .map(leaflet -> toSummary(leaflet, now,
                        attachments.getOrDefault(leaflet.getId(), List.of()),
                        reviews.getOrDefault(leaflet.getId(), List.of())))
                .toList();
    }

    @Transactional(readOnly = true)
    public MyLeafletDetailResponse getMyLeaflet(Integer userId, Integer leafletId) {
        checkStoreExists(userId);
        Leaflet leaflet = leafletRepository.findByIdAndStore_User_IdAndDeletedAtIsNull(leafletId, userId)
                .orElseThrow(() -> new ApiException(ErrorType.LEAFLET_NOT_FOUND));
        List<LeafletImageResponse> images = leafletAttachmentRepository
                .findAllByLeaflet_IdInAndDeletedAtIsNullOrderBySortOrderAsc(List.of(leafletId)).stream()
                .map(LeafletImageResponse::from)
                .toList();
        List<LeafletReview> reviews = leafletReviewRepository.findAllByLeaflet_IdInOrderByIdDesc(List.of(leafletId));
        LeafletPhase phase = leaflet.getPhase(LocalDateTime.now(clock));
        Optional<LeafletReview> rejected = latestRejected(phase, reviews);

        return new MyLeafletDetailResponse(leaflet.getId(), leaflet.getCategory().getId(), leaflet.getTitle(),
                leaflet.getSummary(), leaflet.getDescription(), leaflet.getLinkUrl(),
                leaflet.getStartAt().toLocalDate(), leaflet.getEndAt().toLocalDate(),
                leaflet.getRegionCodes().stream().sorted().toList(), images, phase,
                rejected.map(LeafletReview::getRejectReasonCode).orElse(null),
                rejected.map(LeafletReview::getRejectMemo).orElse(null));
    }

    // 사진을 처리해 저장한 뒤 action 에 넘긴다. action 이 실패하면 이번 호출에서 저장한 파일을 지운다.
    private <T> T withStoredImages(List<MultipartFile> images, Function<List<StoredImage>, T> action) {
        List<MultipartFile> files = images == null ? List.of() : images;
        if (files.size() > MAX_IMAGES) {
            throw new ApiException(ErrorType.LEAFLET_IMAGE_LIMIT_EXCEEDED);
        }
        List<ProcessedImage> processed = files.stream().map(imageProcessor::processImage).toList();

        List<String> savedPaths = new ArrayList<>();
        try {
            List<StoredImage> stored = new ArrayList<>();
            LocalDate today = LocalDate.now(clock);
            for (ProcessedImage image : processed) {
                String path = "leaflets/%04d/%02d/%s.jpg".formatted(today.getYear(), today.getMonthValue(), UUID.randomUUID());
                fileStorage.save(path, image.content());
                savedPaths.add(path);
                stored.add(new StoredImage(path, image.originalFileName(), image.content().length,
                        image.width(), image.height()));
            }
            return action.apply(stored);
        } catch (RuntimeException e) {
            savedPaths.forEach(this::deleteQuietly);
            throw e;
        }
    }

    // 슬롯은 기존 사진이나 새 파일 중 하나만 가리키고, 모든 새 파일은 정확히 한 번 쓰여야 한다.
    private void validateSlots(List<LeafletImageSlot> slots, int fileCount) {
        if (slots.size() > MAX_IMAGES) {
            throw new ApiException(ErrorType.LEAFLET_IMAGE_LIMIT_EXCEEDED);
        }
        Set<Integer> usedIndexes = new HashSet<>();
        for (LeafletImageSlot slot : slots) {
            if ((slot.attachmentId() == null) == (slot.newFileIndex() == null)) {
                throw new ApiException(ErrorType.INVALID_REQUEST);
            }
            if (slot.newFileIndex() != null
                    && (slot.newFileIndex() < 0 || slot.newFileIndex() >= fileCount || !usedIndexes.add(slot.newFileIndex()))) {
                throw new ApiException(ErrorType.INVALID_REQUEST);
            }
        }
        if (usedIndexes.size() != fileCount) {
            throw new ApiException(ErrorType.INVALID_REQUEST);
        }
    }

    private void checkStoreExists(Integer userId) {
        if (storeRepository.findByUser_Id(userId).isEmpty()) {
            throw new ApiException(ErrorType.STORE_NOT_FOUND);
        }
    }

    private MyLeafletSummaryResponse toSummary(Leaflet leaflet, LocalDateTime now, List<LeafletAttachment> attachments,
                                               List<LeafletReview> reviews) {
        LeafletPhase phase = leaflet.getPhase(now);
        Optional<LeafletReview> rejected = latestRejected(phase, reviews);
        // 심사 요청 시각은 취소되지 않은 가장 최근 요청의 시각이다.
        LocalDateTime requestedAt = reviews.stream()
                .filter(review -> review.getStatus() != LeafletReviewStatus.CANCELED)
                .findFirst()
                .map(LeafletReview::getRequestedAt)
                .orElse(null);
        String coverImageUrl = attachments.stream().findFirst()
                .map(a -> LeafletImageResponse.urlOf(a.getFilePath()))
                .orElse(null);

        return new MyLeafletSummaryResponse(leaflet.getId(), leaflet.getCategory().getCode(), leaflet.getTitle(),
                leaflet.getSummary(), phase, leaflet.getStartAt(), leaflet.getEndAt(), leaflet.getViewCount(),
                leaflet.getSaveCount(), coverImageUrl, requestedAt,
                rejected.map(LeafletReview::getRejectReasonCode).orElse(null),
                rejected.map(LeafletReview::getRejectMemo).orElse(null));
    }

    // reviews 는 최근 순이다.
    private Optional<LeafletReview> latestRejected(LeafletPhase phase, List<LeafletReview> reviews) {
        if (phase != LeafletPhase.REJECTED) {
            return Optional.empty();
        }
        return reviews.stream().filter(review -> review.getStatus() == LeafletReviewStatus.REJECTED).findFirst();
    }

    // 정리 중 실패가 원래 예외를 가리지 않게 한다.
    private void deleteQuietly(String path) {
        try {
            fileStorage.delete(path);
        } catch (RuntimeException e) {
            // 남은 파일은 DB 에 연결되지 않아 노출되지 않는다.
            log.warn("Failed to delete leaflet file: {}", path, e);
        }
    }
}
