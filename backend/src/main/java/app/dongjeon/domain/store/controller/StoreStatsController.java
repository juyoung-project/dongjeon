package app.dongjeon.domain.store.controller;

import app.dongjeon.common.provider.UserPrincipal;
import app.dongjeon.common.response.ApiResponse;
import app.dongjeon.common.security.MerchantOnly;
import app.dongjeon.domain.store.dto.WeeklyStatsResponse;
import app.dongjeon.domain.store.service.StoreStatsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/stores/{storeId}/stats")
@RequiredArgsConstructor
@Tag(name = "사장님 통계 API", description = "내 가게 전단 반응 통계")
public class StoreStatsController {

    private final StoreStatsService storeStatsService;

    @MerchantOnly
    @Operation(summary = "내 가게 주간 통계")
    @GetMapping("/weekly")
    public ApiResponse<WeeklyStatsResponse> getMyWeeklyStats(@AuthenticationPrincipal UserPrincipal principal,
                                                             @PathVariable Integer storeId) {
        return ApiResponse.success(storeStatsService.getMyWeeklyStats(principal.userId(), storeId));
    }
}
