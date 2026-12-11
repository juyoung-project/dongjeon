package app.dongjeon.domain.store.controller;

import app.dongjeon.common.provider.UserPrincipal;
import app.dongjeon.common.response.ApiResponse;
import app.dongjeon.common.security.MerchantOnly;
import app.dongjeon.domain.store.dto.StoreCreateRequest;
import app.dongjeon.domain.store.dto.StoreResponse;
import app.dongjeon.domain.store.dto.StoreSummaryResponse;
import app.dongjeon.domain.store.dto.StoreUpdateRequest;
import app.dongjeon.domain.store.service.StoreService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/stores")
@RequiredArgsConstructor
@Tag(name = "사업장 정보 API", description = "가게 등록·조회·수정")
public class StoreController {

    private final StoreService storeService;

    @Operation(summary = "가게 등록. 첫 가게면 사장님으로 전환")
    @PostMapping
    public ApiResponse<Integer> createStore(@AuthenticationPrincipal UserPrincipal principal,
                                         @Valid @RequestBody StoreCreateRequest request) {
        return ApiResponse.success(storeService.createStore(principal.userId(), request));
    }

    @MerchantOnly
    @Operation(summary = "내 가게 목록")
    @GetMapping
    public ApiResponse<List<StoreSummaryResponse>> getMyStoreList(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(storeService.getMyStoreList(principal.userId()));
    }

    @MerchantOnly
    @Operation(summary = "내 가게 조회")
    @GetMapping("/{storeId}")
    public ApiResponse<StoreResponse> getMyStore(@AuthenticationPrincipal UserPrincipal principal,
                                                 @PathVariable Integer storeId) {
        return ApiResponse.success(storeService.getMyStore(principal.userId(), storeId));
    }

    @MerchantOnly
    @Operation(summary = "내 가게 수정")
    @PatchMapping("/{storeId}")
    public ApiResponse<Void> updateMyStore(@AuthenticationPrincipal UserPrincipal principal,
                                        @PathVariable Integer storeId,
                                        @Valid @RequestBody StoreUpdateRequest request) {
        storeService.updateMyStore(principal.userId(), storeId, request);
        return ApiResponse.success(null);
    }

}
