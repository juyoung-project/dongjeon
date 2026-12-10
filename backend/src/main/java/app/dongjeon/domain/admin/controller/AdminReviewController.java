package app.dongjeon.domain.admin.controller;

import app.dongjeon.common.provider.UserPrincipal;
import app.dongjeon.common.response.ApiResponse;
import app.dongjeon.common.security.AdminOnly;
import app.dongjeon.domain.admin.dto.ReviewQueueItemResponse;
import app.dongjeon.domain.admin.dto.ReviewRejectRequest;
import app.dongjeon.domain.admin.service.AdminReviewService;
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
@RequestMapping("/api/v1/admin/reviews")
@RequiredArgsConstructor
@Tag(name = "관리자 심사 API", description = "전단 심사 대기 목록·승인·반려")
public class AdminReviewController {

    private final AdminReviewService adminReviewService;

    @Operation(summary = "심사 대기 목록 조회")
    @GetMapping
    public ApiResponse<List<ReviewQueueItemResponse>> getReviewQueue() {
        return ApiResponse.success(adminReviewService.getReviewQueue());
    }

    @Operation(summary = "전단 승인")
    @PostMapping("/{reviewId}/approve")
    public ApiResponse<Void> approveReview(@AuthenticationPrincipal UserPrincipal principal,
                                           @PathVariable Integer reviewId,
                                           HttpServletRequest httpRequest) {
        adminReviewService.approveReview(principal.userId(), reviewId, httpRequest.getRemoteAddr());
        return ApiResponse.success(null);
    }

    @Operation(summary = "전단 반려")
    @PostMapping("/{reviewId}/reject")
    public ApiResponse<Void> rejectReview(@AuthenticationPrincipal UserPrincipal principal,
                                          @PathVariable Integer reviewId,
                                          @Valid @RequestBody ReviewRejectRequest request,
                                          HttpServletRequest httpRequest) {
        adminReviewService.rejectReview(principal.userId(), reviewId, request, httpRequest.getRemoteAddr());
        return ApiResponse.success(null);
    }
}
