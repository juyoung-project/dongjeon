package app.dongjeon.domain.admin.service;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import app.dongjeon.domain.admin.dto.IssueResponse;
import app.dongjeon.domain.admin.dto.ReviewQueueItemResponse;
import app.dongjeon.domain.admin.dto.ReviewRegionResponse;
import app.dongjeon.domain.admin.dto.ReviewRejectRequest;
import app.dongjeon.domain.admin.entity.AdminAction;
import app.dongjeon.domain.admin.entity.AdminTargetType;
import app.dongjeon.domain.leaflet.dto.LeafletImageResponse;
import app.dongjeon.domain.leaflet.entity.Leaflet;
import app.dongjeon.domain.leaflet.entity.LeafletAttachment;
import app.dongjeon.domain.leaflet.entity.LeafletIssueStatus;
import app.dongjeon.domain.leaflet.entity.LeafletRejectReason;
import app.dongjeon.domain.leaflet.entity.LeafletReview;
import app.dongjeon.domain.leaflet.entity.LeafletReviewStatus;
import app.dongjeon.domain.leaflet.entity.LeafletStatus;
import app.dongjeon.domain.leaflet.repository.LeafletAttachmentRepository;
import app.dongjeon.domain.leaflet.repository.LeafletIssueRepository;
import app.dongjeon.domain.leaflet.repository.LeafletRepository;
import app.dongjeon.domain.leaflet.repository.LeafletReviewRepository;
import app.dongjeon.domain.region.entity.Region;
import app.dongjeon.domain.region.repository.RegionRepository;
import app.dongjeon.domain.store.entity.Store;
import app.dongjeon.domain.store.entity.StoreStatus;
import app.dongjeon.domain.store.repository.StoreRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminReviewService {

    private final LeafletReviewRepository reviewRepository;
    private final LeafletRepository leafletRepository;
    private final LeafletAttachmentRepository attachmentRepository;
    private final RegionRepository regionRepository;
    private final StoreRepository storeRepository;
    private final LeafletIssueRepository issueRepository;
    private final AdminAuditLogWriter auditLogWriter;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<ReviewQueueItemResponse> getReviewQueue() {
        List<LeafletReview> reviews = reviewRepository.findReviewQueue();
        if (reviews.isEmpty()) {
            return List.of();
        }
        List<Integer> leafletIds = reviews.stream().map(r -> r.getLeaflet().getId()).toList();
        Set<Integer> storeIds = reviews.stream().map(r -> r.getLeaflet().getStore().getId()).collect(Collectors.toSet());
        Set<String> regionCodes = new HashSet<>();
        reviews.forEach(r -> regionCodes.addAll(r.getLeaflet().getRegionCodes()));

        Map<Integer, List<LeafletAttachment>> attachments = attachmentRepository
                .findAllByLeaflet_IdInAndDeletedAtIsNullOrderBySortOrderAsc(leafletIds).stream()
                .collect(Collectors.groupingBy(a -> a.getLeaflet().getId()));
        Map<String, Region> regions = regionRepository.findAllById(regionCodes).stream()
                .collect(Collectors.toMap(Region::getCode, Function.identity()));
        Set<Integer> storesWithApproved = leafletRepository.findStoreIdsWithApprovedLeaflet(storeIds);
        Map<Integer, List<IssueResponse>> issues = issueRepository
                .findAllByLeaflet_IdInAndStatusOrderByCreatedAtAscIdAsc(leafletIds, LeafletIssueStatus.RECEIVED).stream()
                .collect(Collectors.groupingBy(i -> i.getLeaflet().getId(),
                        Collectors.mapping(IssueResponse::from, Collectors.toList())));

        return reviews.stream()
                .map(review -> toQueueItem(review, attachments, regions, storesWithApproved,
                        issues.getOrDefault(review.getLeaflet().getId(), List.of())))
                .toList();
    }

    @Transactional
    public void approveReview(Integer adminId, Integer reviewId, String ip) {
        LocalDateTime now = LocalDateTime.now(clock);
        LeafletReview review = lockPendingReview(reviewId);
        Leaflet leaflet = review.getLeaflet();
        if (leaflet.getEndAt().isBefore(now)) {
            throw new ApiException(ErrorType.REVIEW_PERIOD_EXPIRED);
        }

        review.approve(adminId, now);
        leaflet.approve(now);

        Map<String, Object> after = new LinkedHashMap<>();
        after.put("status", LeafletStatus.APPROVED.name());
        after.put("reviewId", review.getId());
        auditLogWriter.writeLog(adminId, AdminAction.LEAFLET_APPROVE, AdminTargetType.LEAFLET, leaflet.getId(),
                Map.of("status", LeafletStatus.PENDING.name()), after, ip);
    }

    @Transactional
    public void rejectReview(Integer adminId, Integer reviewId, ReviewRejectRequest request, String ip) {
        LocalDateTime now = LocalDateTime.now(clock);
        String memo = StringUtils.hasText(request.memo()) ? request.memo() : null;
        LeafletReview review = lockPendingReview(reviewId);
        if (request.reason() == LeafletRejectReason.ETC && memo == null) {
            throw new ApiException(ErrorType.REJECT_MEMO_REQUIRED);
        }
        Leaflet leaflet = review.getLeaflet();

        review.reject(adminId, now, request.reason(), memo);
        leaflet.reject();

        Map<String, Object> after = new LinkedHashMap<>();
        after.put("status", LeafletStatus.REJECTED.name());
        after.put("reviewId", review.getId());
        after.put("reason", request.reason().name());
        after.put("memo", memo);
        auditLogWriter.writeLog(adminId, AdminAction.LEAFLET_REJECT, AdminTargetType.LEAFLET, leaflet.getId(),
                Map.of("status", LeafletStatus.PENDING.name()), after, ip);
    }

    // 잠금 순서는 전단 -> 심사 -> 가게. 일반 읽기는 REPEATABLE READ 에서 첫 읽기 시점의 스냅샷을 돌려주므로,
    // 상태 판단에 쓰는 세 행은 모두 잠금 읽기로 읽어 처리 시점의 최신 값을 보장한다(전단 id 조회만 일반 읽기).
    private LeafletReview lockPendingReview(Integer reviewId) {
        Integer leafletId = reviewRepository.findLeafletIdById(reviewId)
                .orElseThrow(() -> new ApiException(ErrorType.REVIEW_NOT_FOUND));
        Leaflet leaflet = leafletRepository.findByIdForUpdate(leafletId)
                .orElseThrow(() -> new ApiException(ErrorType.REVIEW_NOT_FOUND));
        LeafletReview review = reviewRepository.findByIdForUpdate(reviewId)
                .orElseThrow(() -> new ApiException(ErrorType.REVIEW_NOT_FOUND));
        if (review.getStatus() != LeafletReviewStatus.PENDING || leaflet.getStatus() != LeafletStatus.PENDING) {
            throw new ApiException(ErrorType.REVIEW_ALREADY_HANDLED);
        }
        Store store = storeRepository.findByIdForUpdate(leaflet.getStore().getId())
                .orElseThrow(() -> new ApiException(ErrorType.REVIEW_NOT_FOUND));
        if (store.getStatus() != StoreStatus.ACTIVE) {
            throw new ApiException(ErrorType.STORE_NOT_ACTIVE);
        }
        return review;
    }

    private ReviewQueueItemResponse toQueueItem(LeafletReview review, Map<Integer, List<LeafletAttachment>> attachments,
                                                Map<String, Region> regions, Set<Integer> storesWithApproved,
                                                List<IssueResponse> issues) {
        Leaflet leaflet = review.getLeaflet();
        Store store = leaflet.getStore();
        List<String> imageUrls = attachments.getOrDefault(leaflet.getId(), List.of()).stream()
                .map(a -> LeafletImageResponse.urlOf(a.getFilePath()))
                .toList();
        List<ReviewRegionResponse> regionResponses = leaflet.getRegionCodes().stream()
                .sorted(Comparator.naturalOrder())
                .map(regions::get)
                .filter(Objects::nonNull)
                .map(ReviewRegionResponse::from)
                .toList();
        String address = StringUtils.hasText(store.getAddressDetail())
                ? store.getRoadAddress() + " " + store.getAddressDetail()
                : store.getRoadAddress();
        return new ReviewQueueItemResponse(review.getId(), leaflet.getId(), review.getRequestedAt(),
                leaflet.getCategory().getCode(), leaflet.getTitle(), leaflet.getSummary(), leaflet.getDescription(),
                leaflet.getLinkUrl(), leaflet.getStartAt(), leaflet.getEndAt(), imageUrls, regionResponses,
                store.getId(), store.getName(), address, store.getPhone(),
                !storesWithApproved.contains(store.getId()), leaflet.getApprovedAt() != null, issues);
    }
}
