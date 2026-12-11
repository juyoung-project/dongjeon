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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

// 파일 저장을 트랜잭션 밖에 두려고 LeafletService 와 나눴다. 쓰기 트랜잭션은 이 클래스의 메서드만 연다.
@Slf4j
@Component
@RequiredArgsConstructor
public class LeafletWriter {

    static final int MAX_REGIONS = 4;
    // 시작일을 포함해 90일이므로 끝일은 시작일 + 89일까지다.
    static final int MAX_PERIOD_DAYS_AFTER_START = 89;

    private final StoreRepository storeRepository;
    private final CategoryRepository categoryRepository;
    private final RegionRepository regionRepository;
    private final LeafletRepository leafletRepository;
    private final LeafletAttachmentRepository leafletAttachmentRepository;
    private final LeafletReviewRepository leafletReviewRepository;
    private final Clock clock;

    @Transactional
    public Integer createLeaflet(Integer userId, Integer storeId, LeafletCreateRequest request, List<StoredImage> images) {
        Store store = findStore(userId, storeId);
        requireActive(store);
        Category category = findCategory(request.categoryId());
        validatePeriod(request.startDate(), request.endDate());
        validateRegions(request.regionCodes());

        Leaflet leaflet = leafletRepository.save(Leaflet.builder()
                .store(store)
                .category(category)
                .title(request.title())
                .summary(request.summary())
                .description(request.description())
                .linkUrl(request.linkUrl())
                .startAt(request.startDate().atStartOfDay())
                .endAt(endOfDay(request.endDate()))
                .regionCodes(new HashSet<>(request.regionCodes()))
                .build());

        for (int i = 0; i < images.size(); i++) {
            leafletAttachmentRepository.save(toAttachment(leaflet, images.get(i), i));
        }

        if (request.requestReview()) {
            validateReviewable(leaflet, images.size(), LocalDate.now(clock));
            leaflet.changeStatus(LeafletStatus.PENDING);
            leafletReviewRepository.save(LeafletReview.builder().leaflet(leaflet).requestedBy(userId).build());
        }
        return leaflet.getId();
    }

    // images 의 newFileIndex 는 newImages 의 위치다.
    @Transactional
    public void updateLeaflet(Integer userId, Integer storeId, Integer leafletId, LeafletUpdateRequest request,
                              List<StoredImage> newImages) {
        Store store = findStore(userId, storeId);
        Leaflet leaflet = findLeaflet(storeId, leafletId);
        LeafletPhase phase = requirePhase(leaflet, LeafletPhase.DRAFT, LeafletPhase.REJECTED, LeafletPhase.SCHEDULED,
                LeafletPhase.LIVE);
        requireActive(store);
        Category category = findCategory(request.categoryId());
        validatePeriod(request.startDate(), request.endDate());
        validateRegions(request.regionCodes());

        Map<Integer, LeafletAttachment> existing = new LinkedHashMap<>();
        findAttachments(leafletId).forEach(attachment -> existing.put(attachment.getId(), attachment));
        Set<Integer> kept = new HashSet<>();
        for (LeafletImageSlot slot : request.images()) {
            if (slot.attachmentId() != null
                    && (!existing.containsKey(slot.attachmentId()) || !kept.add(slot.attachmentId()))) {
                throw new ApiException(ErrorType.INVALID_REQUEST);
            }
        }
        leaflet.updateContent(category, request.title(), request.summary(), request.description(),
                request.linkUrl(), request.startDate().atStartOfDay(), endOfDay(request.endDate()),
                new HashSet<>(request.regionCodes()));
        if (phase == LeafletPhase.SCHEDULED || phase == LeafletPhase.LIVE) {
            // 게시 중 수정은 저장과 동시에 다시 심사에 들어간다. approvedAt 은 남긴다.
            validateReviewable(leaflet, request.images().size(), LocalDate.now(clock));
            leaflet.changeStatus(LeafletStatus.PENDING);
            leafletReviewRepository.save(LeafletReview.builder().leaflet(leaflet).requestedBy(userId).build());
        }

        existing.values().stream().filter(attachment -> !kept.contains(attachment.getId()))
                .forEach(LeafletAttachment::delete);
        for (int i = 0; i < request.images().size(); i++) {
            LeafletImageSlot slot = request.images().get(i);
            if (slot.attachmentId() != null) {
                existing.get(slot.attachmentId()).changeSortOrder(i);
            } else {
                leafletAttachmentRepository.save(toAttachment(leaflet, newImages.get(slot.newFileIndex()), i));
            }
        }
    }

    @Transactional
    public void requestReview(Integer userId, Integer storeId, Integer leafletId) {
        Store store = findStore(userId, storeId);
        Leaflet leaflet = findLeaflet(storeId, leafletId);
        requirePhase(leaflet, LeafletPhase.DRAFT, LeafletPhase.REJECTED);
        requireActive(store);
        validateRegions(List.copyOf(leaflet.getRegionCodes()));
        validateReviewable(leaflet, findAttachments(leafletId).size(), LocalDate.now(clock));
        leaflet.changeStatus(LeafletStatus.PENDING);
        leafletReviewRepository.save(LeafletReview.builder().leaflet(leaflet).requestedBy(userId).build());
    }

    @Transactional
    public void cancelReview(Integer userId, Integer storeId, Integer leafletId) {
        findStore(userId, storeId);
        Leaflet leaflet = findLeaflet(storeId, leafletId);
        requirePhase(leaflet, LeafletPhase.PENDING);
        leafletReviewRepository.findFirstByLeaflet_IdAndStatusOrderByIdDesc(leafletId, LeafletReviewStatus.PENDING)
                .ifPresentOrElse(LeafletReview::cancel,
                        () -> log.warn("No pending review row for pending leaflet: {}", leafletId));
        leaflet.changeStatus(LeafletStatus.DRAFT);
    }

    @Transactional
    public void extendLeaflet(Integer userId, Integer storeId, Integer leafletId, LeafletExtendRequest request) {
        findStore(userId, storeId);
        Leaflet leaflet = findLeaflet(storeId, leafletId);
        requirePhase(leaflet, LeafletPhase.SCHEDULED, LeafletPhase.LIVE);
        LocalDate endDate = request.endDate();
        if (!endDate.isAfter(leaflet.getEndAt().toLocalDate())
                || endDate.isAfter(leaflet.getStartAt().toLocalDate().plusDays(MAX_PERIOD_DAYS_AFTER_START))) {
            throw new ApiException(ErrorType.LEAFLET_EXTEND_INVALID);
        }
        leaflet.extendEndAt(endOfDay(endDate));
    }

    @Transactional
    public void hideLeaflet(Integer userId, Integer storeId, Integer leafletId) {
        findStore(userId, storeId);
        Leaflet leaflet = findLeaflet(storeId, leafletId);
        requirePhase(leaflet, LeafletPhase.SCHEDULED, LeafletPhase.LIVE);
        leaflet.hide(LocalDateTime.now(clock));
    }

    // 원래 전단은 그대로 두고 내용·동네·사진 행(같은 file_path)을 복사한 새 DRAFT 를 만든다.
    @Transactional
    public Integer repostLeaflet(Integer userId, Integer storeId, Integer leafletId) {
        Store store = findStore(userId, storeId);
        Leaflet original = findLeaflet(storeId, leafletId);
        requirePhase(original, LeafletPhase.EXPIRED, LeafletPhase.HIDDEN);
        requireActive(store);
        // 오픈 동네에서 빠진 동은 복사본에서 뺀다.
        Set<String> activeRegionCodes = findOpenRegionCodes(original.getRegionCodes());

        Leaflet copy = leafletRepository.save(Leaflet.builder()
                .store(store)
                .category(original.getCategory())
                .title(original.getTitle())
                .summary(original.getSummary())
                .description(original.getDescription())
                .linkUrl(original.getLinkUrl())
                .startAt(original.getStartAt())
                .endAt(original.getEndAt())
                .regionCodes(activeRegionCodes)
                .build());
        for (LeafletAttachment attachment : findAttachments(leafletId)) {
            leafletAttachmentRepository.save(LeafletAttachment.builder()
                    .leaflet(copy)
                    .fileType(attachment.getFileType())
                    .fileName(attachment.getFileName())
                    .filePath(attachment.getFilePath())
                    .fileExt(attachment.getFileExt())
                    .mimeType(attachment.getMimeType())
                    .fileSize(attachment.getFileSize())
                    .width(attachment.getWidth())
                    .height(attachment.getHeight())
                    .sortOrder(attachment.getSortOrder())
                    .build());
        }
        return copy.getId();
    }

    @Transactional
    public void deleteLeaflet(Integer userId, Integer storeId, Integer leafletId) {
        findStore(userId, storeId);
        Leaflet leaflet = findLeaflet(storeId, leafletId);
        requirePhase(leaflet, LeafletPhase.DRAFT);
        leaflet.delete();
    }

    private Store findStore(Integer userId, Integer storeId) {
        return storeRepository.findByIdAndUser_IdAndDeletedAtIsNull(storeId, userId)
                .orElseThrow(() -> new ApiException(ErrorType.STORE_NOT_FOUND));
    }

    private void requireActive(Store store) {
        if (store.getStatus() != StoreStatus.ACTIVE) {
            throw new ApiException(ErrorType.STORE_NOT_ACTIVE);
        }
    }

    private Category findCategory(Integer categoryId) {
        return categoryRepository.findByIdAndActiveTrueAndDeletedAtIsNull(categoryId)
                .orElseThrow(() -> new ApiException(ErrorType.CATEGORY_INVALID));
    }

    // 가게 소유는 findStore 가 먼저 확인한다. 고른 가게의 전단이 아니면 다른 가게 것이어도 없는 전단으로 본다.
    private Leaflet findLeaflet(Integer storeId, Integer leafletId) {
        return leafletRepository.findByIdAndStoreForUpdate(leafletId, storeId)
                .orElseThrow(() -> new ApiException(ErrorType.LEAFLET_NOT_FOUND));
    }

    private LeafletPhase requirePhase(Leaflet leaflet, LeafletPhase... allowed) {
        LeafletPhase phase = leaflet.getPhase(LocalDateTime.now(clock));
        if (!List.of(allowed).contains(phase)) {
            throw new ApiException(ErrorType.LEAFLET_ACTION_NOT_ALLOWED);
        }
        return phase;
    }

    private List<LeafletAttachment> findAttachments(Integer leafletId) {
        return leafletAttachmentRepository.findAllByLeaflet_IdInAndDeletedAtIsNullOrderBySortOrderAsc(List.of(leafletId));
    }

    private static LocalDateTime endOfDay(LocalDate date) {
        return date.atTime(LocalTime.of(23, 59, 59));
    }

    // 심사 요청 조건. 수정 후 심사 요청에서도 같은 규칙을 쓴다.
    void validateReviewable(Leaflet leaflet, int imageCount, LocalDate today) {
        if (imageCount < 1) {
            throw new ApiException(ErrorType.LEAFLET_IMAGE_REQUIRED);
        }
        if (leaflet.getRegionCodes().isEmpty()) {
            throw new ApiException(ErrorType.LEAFLET_REGION_REQUIRED);
        }
        if (leaflet.getEndAt().toLocalDate().isBefore(today)) {
            throw new ApiException(ErrorType.LEAFLET_PERIOD_EXPIRED);
        }
    }

    private void validatePeriod(LocalDate startDate, LocalDate endDate) {
        if (startDate.isAfter(endDate) || endDate.isAfter(startDate.plusDays(MAX_PERIOD_DAYS_AFTER_START))) {
            throw new ApiException(ErrorType.LEAFLET_PERIOD_INVALID);
        }
    }

    private void validateRegions(List<String> regionCodes) {
        Set<String> distinct = new HashSet<>(regionCodes);
        if (regionCodes.size() > MAX_REGIONS || distinct.size() != regionCodes.size()) {
            throw new ApiException(ErrorType.LEAFLET_REGION_INVALID);
        }
        if (!distinct.isEmpty()
                && regionRepository.countByCodeInAndOpenTrueAndActiveTrueAndDeletedAtIsNull(distinct) != distinct.size()) {
            throw new ApiException(ErrorType.LEAFLET_REGION_INVALID);
        }
    }

    private Set<String> findOpenRegionCodes(Set<String> regionCodes) {
        return regionRepository.findAllByCodeInAndOpenTrueAndActiveTrueAndDeletedAtIsNull(regionCodes).stream()
                .map(Region::getCode)
                .collect(Collectors.toCollection(HashSet::new));
    }

    private LeafletAttachment toAttachment(Leaflet leaflet, StoredImage image, int sortOrder) {
        return LeafletAttachment.builder()
                .leaflet(leaflet)
                .fileType(LeafletFileType.ORIGINAL)
                .fileName(image.originalFileName())
                .filePath(image.filePath())
                .fileExt("jpg")
                .mimeType("image/jpeg")
                .fileSize(image.fileSize())
                .width(image.width())
                .height(image.height())
                .sortOrder(sortOrder)
                .build();
    }
}
