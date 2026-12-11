package app.dongjeon.domain.suggestion.controller;

import app.dongjeon.common.provider.UserPrincipal;
import app.dongjeon.common.response.ApiResponse;
import app.dongjeon.domain.suggestion.dto.StoreSuggestionCreateRequest;
import app.dongjeon.domain.suggestion.service.StoreSuggestionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/store-suggestions")
@RequiredArgsConstructor
@Tag(name = "가게 추천 API", description = "전단이 없는 동네에서 이웃이 가게를 추천한다")
public class StoreSuggestionController {

    private final StoreSuggestionService storeSuggestionService;

    @Operation(summary = "가게 추천", description = "로그인 없이 남길 수 있다. 같은 기기는 하루 5건까지.")
    @PostMapping
    public ApiResponse<Void> createStoreSuggestion(@AuthenticationPrincipal UserPrincipal principal,
                                                   @RequestHeader("X-Device-Id") String deviceId,
                                                   @Valid @RequestBody StoreSuggestionCreateRequest request) {
        storeSuggestionService.createStoreSuggestion(principal == null ? null : principal.userId(), deviceId, request);
        return ApiResponse.success(null);
    }
}
