package app.dongjeon.domain.admin.service;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import app.dongjeon.domain.admin.dto.IssueHandleRequest;
import app.dongjeon.domain.admin.dto.IssueQueueItemResponse;
import app.dongjeon.domain.admin.dto.IssueResponse;
import app.dongjeon.domain.admin.entity.AdminAction;
import app.dongjeon.domain.admin.entity.AdminTargetType;
import app.dongjeon.domain.leaflet.dto.LeafletImageResponse;
import app.dongjeon.domain.leaflet.entity.Leaflet;
import app.dongjeon.domain.leaflet.entity.LeafletIssue;
import app.dongjeon.domain.leaflet.entity.LeafletIssueStatus;
import app.dongjeon.domain.leaflet.entity.LeafletPhase;
import app.dongjeon.domain.leaflet.repository.LeafletAttachmentRepository;
import app.dongjeon.domain.leaflet.repository.LeafletIssueRepository;
import app.dongjeon.domain.leaflet.repository.LeafletRepository;
import app.dongjeon.domain.store.entity.Store;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminIssueService {

    private final LeafletIssueRepository issueRepository;
    private final LeafletRepository leafletRepository;
    private final LeafletAttachmentRepository attachmentRepository;
    private final AdminAuditLogWriter auditLogWriter;
    private final Clock clock;

    // 신고는 오래된 순으로 오므로 처음 만난 순서대로 묶으면 묶음도 가장 오래된 신고 순이 된다.
    @Transactional(readOnly = true)
    public List<IssueQueueItemResponse> getIssueQueue() {
        List<LeafletIssue> issues = issueRepository.findIssueQueue();
        if (issues.isEmpty()) {
            return List.of();
        }
        Map<Leaflet, List<LeafletIssue>> grouped = new LinkedHashMap<>();
        issues.forEach(issue -> grouped.computeIfAbsent(issue.getLeaflet(), k -> new ArrayList<>()).add(issue));
        List<Integer> leafletIds = grouped.keySet().stream().map(Leaflet::getId).toList();
        Map<Integer, List<String>> imageUrls = attachmentRepository
                .findAllByLeaflet_IdInAndDeletedAtIsNullOrderBySortOrderAsc(leafletIds).stream()
                .collect(Collectors.groupingBy(a -> a.getLeaflet().getId(),
                        Collectors.mapping(a -> LeafletImageResponse.urlOf(a.getFilePath()), Collectors.toList())));
        LocalDateTime now = LocalDateTime.now(clock);

        return grouped.entrySet().stream()
                .map(entry -> toQueueItem(entry.getKey(), entry.getValue(),
                        imageUrls.getOrDefault(entry.getKey().getId(), List.of()), now))
                .toList();
    }

    @Transactional
    public void hideReportedLeaflet(Integer adminId, Integer leafletId, IssueHandleRequest request, String ip) {
        LocalDateTime now = LocalDateTime.now(clock);
        Leaflet leaflet = lockLeaflet(leafletId);
        List<LeafletIssue> received = findReceived(leafletId);
        if (!isHideable(leaflet.getPhase(now))) {
            throw new ApiException(ErrorType.LEAFLET_ACTION_NOT_ALLOWED);
        }
        String before = leaflet.getStatus().name();
        String memo = memoOf(request);

        leaflet.hide(now);
        received.forEach(issue -> issue.handle(LeafletIssueStatus.HANDLED, adminId, now, memo));
        writeLog(adminId, AdminAction.LEAFLET_HIDE, leaflet, before, received, memo, ip);
    }

    @Transactional
    public void dismissIssues(Integer adminId, Integer leafletId, IssueHandleRequest request, String ip) {
        LocalDateTime now = LocalDateTime.now(clock);
        Leaflet leaflet = lockLeaflet(leafletId);
        List<LeafletIssue> received = findReceived(leafletId);
        String memo = memoOf(request);

        received.forEach(issue -> issue.handle(LeafletIssueStatus.DISMISSED, adminId, now, memo));
        writeLog(adminId, AdminAction.ISSUE_DISMISS, leaflet, leaflet.getStatus().name(), received, memo, ip);
    }

    // 사장님 쪽 잠금(findByIdAndStoreForUpdate)과 같은 전단 행을 먼저 잠근다. 신고를 그 뒤에 읽어야
    // 같은 묶음을 동시에 처리한 두 번째 관리자가 빈 목록을 보고 409 를 받는다.
    private Leaflet lockLeaflet(Integer leafletId) {
        return leafletRepository.findByIdForUpdate(leafletId)
                .orElseThrow(() -> new ApiException(ErrorType.LEAFLET_NOT_FOUND));
    }

    private List<LeafletIssue> findReceived(Integer leafletId) {
        List<LeafletIssue> received = issueRepository.findAllByLeaflet_IdAndStatus(leafletId, LeafletIssueStatus.RECEIVED);
        if (received.isEmpty()) {
            throw new ApiException(ErrorType.ISSUE_ALREADY_HANDLED);
        }
        return received;
    }

    private static boolean isHideable(LeafletPhase phase) {
        return phase == LeafletPhase.LIVE || phase == LeafletPhase.SCHEDULED;
    }

    private static String memoOf(IssueHandleRequest request) {
        return StringUtils.hasText(request.memo()) ? request.memo() : null;
    }

    private void writeLog(Integer adminId, AdminAction action, Leaflet leaflet, String beforeStatus,
                          List<LeafletIssue> issues, String memo, String ip) {
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("status", leaflet.getStatus().name());
        after.put("issueIds", issues.stream().map(LeafletIssue::getId).toList());
        after.put("memo", memo);
        auditLogWriter.writeLog(adminId, action, AdminTargetType.LEAFLET, leaflet.getId(),
                Map.of("status", beforeStatus), after, ip);
    }

    private IssueQueueItemResponse toQueueItem(Leaflet leaflet, List<LeafletIssue> issues, List<String> imageUrls,
                                               LocalDateTime now) {
        Store store = leaflet.getStore();
        LeafletPhase phase = leaflet.getPhase(now);
        return new IssueQueueItemResponse(leaflet.getId(), phase, leaflet.getCategory().getCode(), leaflet.getTitle(),
                leaflet.getSummary(), leaflet.getDescription(), leaflet.getLinkUrl(), leaflet.getStartAt(),
                leaflet.getEndAt(), imageUrls, store.getId(), store.getName(), store.getPhone(), store.getStatus(),
                issues.stream().map(IssueResponse::from).toList(), isHideable(phase));
    }
}
