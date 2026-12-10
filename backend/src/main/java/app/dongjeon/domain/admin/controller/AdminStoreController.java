package app.dongjeon.domain.admin.controller;

import app.dongjeon.common.provider.UserPrincipal;
import app.dongjeon.common.response.ApiResponse;
import app.dongjeon.common.response.PageResponse;
import app.dongjeon.common.security.AdminOnly;
import app.dongjeon.domain.admin.dto.AdminStoreDetailResponse;
import app.dongjeon.domain.admin.dto.AdminStoreSummaryResponse;
import app.dongjeon.domain.admin.dto.StoreSuspendRequest;
import app.dongjeon.domain.admin.service.AdminStoreService;
import app.dongjeon.domain.store.entity.StoreStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@AdminOnly
@RestController
@RequestMapping("/api/v1/admin/stores")
@RequiredArgsConstructor
@Tag(name = "관리자 업체 API", description = "업체 목록·상세·정지·해제")
public class AdminStoreController {

    private final AdminStoreService adminStoreService;

    @Operation(summary = "업체 목록 조회")
    @GetMapping
    public ApiResponse<PageResponse<AdminStoreSummaryResponse>> getStoreList(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) StoreStatus status,
            @RequestParam(defaultValue = "0") @Min(0) int page) {
        return ApiResponse.success(adminStoreService.getStoreList(keyword, status, page));
    }

    @Operation(summary = "업체 상세 조회")
    @GetMapping("/{storeId}")
    public ApiResponse<AdminStoreDetailResponse> getStore(@PathVariable Integer storeId) {
        return ApiResponse.success(adminStoreService.getStore(storeId));
    }

    @Operation(summary = "업체 정지")
    @PostMapping("/{storeId}/suspend")
    public ApiResponse<Void> suspendStore(@AuthenticationPrincipal UserPrincipal principal,
                                          @PathVariable Integer storeId,
                                          @Valid @RequestBody StoreSuspendRequest request,
                                          HttpServletRequest httpRequest) {
        adminStoreService.suspendStore(principal.userId(), storeId, request, httpRequest.getRemoteAddr());
        return ApiResponse.success(null);
    }

    @Operation(summary = "업체 정지 해제")
    @PostMapping("/{storeId}/resume")
    public ApiResponse<Void> resumeStore(@AuthenticationPrincipal UserPrincipal principal,
                                         @PathVariable Integer storeId,
                                         HttpServletRequest httpRequest) {
        adminStoreService.resumeStore(principal.userId(), storeId, httpRequest.getRemoteAddr());
        return ApiResponse.success(null);
    }
}
