package app.dongjeon.domain.admin.controller;

import app.dongjeon.common.provider.UserPrincipal;
import app.dongjeon.common.response.ApiResponse;
import app.dongjeon.common.security.AdminOnly;
import app.dongjeon.domain.admin.dto.IssueHandleRequest;
import app.dongjeon.domain.admin.dto.IssueQueueItemResponse;
import app.dongjeon.domain.admin.service.AdminIssueService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@AdminOnly
@RestController
@RequestMapping("/api/v1/admin/issues")
@RequiredArgsConstructor
@Tag(name = "관리자 신고 API", description = "받은 신고를 전단 단위로 보고 내리거나 문제없음으로 닫는다")
public class AdminIssueController {

    private final AdminIssueService adminIssueService;

    @Operation(summary = "신고 목록 조회")
    @GetMapping
    public ApiResponse<List<IssueQueueItemResponse>> getIssueQueue() {
        return ApiResponse.success(adminIssueService.getIssueQueue());
    }

    @Operation(summary = "신고된 전단 내리기")
    @PostMapping("/leaflets/{leafletId}/hide")
    public ApiResponse<Void> hideReportedLeaflet(@AuthenticationPrincipal UserPrincipal principal,
                                                 @PathVariable Integer leafletId,
                                                 @Valid @RequestBody IssueHandleRequest request,
                                                 HttpServletRequest httpRequest) {
        adminIssueService.hideReportedLeaflet(principal.userId(), leafletId, request, httpRequest.getRemoteAddr());
        return ApiResponse.success(null);
    }

    @Operation(summary = "신고 문제없음 처리")
    @PostMapping("/leaflets/{leafletId}/dismiss")
    public ApiResponse<Void> dismissIssues(@AuthenticationPrincipal UserPrincipal principal,
                                           @PathVariable Integer leafletId,
                                           @Valid @RequestBody IssueHandleRequest request,
                                           HttpServletRequest httpRequest) {
        adminIssueService.dismissIssues(principal.userId(), leafletId, request, httpRequest.getRemoteAddr());
        return ApiResponse.success(null);
    }
}
