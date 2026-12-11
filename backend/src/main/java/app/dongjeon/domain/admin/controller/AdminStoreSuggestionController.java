package app.dongjeon.domain.admin.controller;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import app.dongjeon.common.provider.UserPrincipal;
import app.dongjeon.common.response.ApiResponse;
import app.dongjeon.common.security.AdminOnly;
import app.dongjeon.domain.admin.dto.SuggestionRegionGroupResponse;
import app.dongjeon.domain.admin.dto.SuggestionStatusChangeRequest;
import app.dongjeon.domain.admin.service.AdminStoreSuggestionService;
import app.dongjeon.domain.suggestion.entity.StoreSuggestionStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@AdminOnly
@RestController
@RequestMapping("/api/v1/admin/store-suggestions")
@RequiredArgsConstructor
@Tag(name = "관리자 가게 추천 API", description = "이웃이 남긴 가게 추천을 동네·가게별로 보고 상태를 바꾼다")
public class AdminStoreSuggestionController {

    private static final String ALL = "ALL";

    private final AdminStoreSuggestionService adminStoreSuggestionService;

    @Operation(summary = "가게 추천 목록 조회", description = "status 는 RECEIVED(기본), CONTACTED, REGISTERED, DISMISSED, ALL")
    @GetMapping
    public ApiResponse<List<SuggestionRegionGroupResponse>> getStoreSuggestionList(
            @RequestParam(defaultValue = "RECEIVED") String status) {
        return ApiResponse.success(adminStoreSuggestionService.getStoreSuggestionList(parseStatus(status)));
    }

    @Operation(summary = "가게 추천 묶음 상태 변경")
    @PostMapping("/status")
    public ApiResponse<Void> changeStoreSuggestionStatus(@AuthenticationPrincipal UserPrincipal principal,
                                                         @Valid @RequestBody SuggestionStatusChangeRequest request) {
        adminStoreSuggestionService.changeStoreSuggestionStatus(principal.userId(), request);
        return ApiResponse.success(null);
    }

    private StoreSuggestionStatus parseStatus(String status) {
        if (ALL.equals(status)) {
            return null;
        }
        try {
            return StoreSuggestionStatus.valueOf(status);
        } catch (IllegalArgumentException e) {
            throw new ApiException(ErrorType.INVALID_REQUEST);
        }
    }
}
