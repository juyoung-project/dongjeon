package app.dongjeon.domain.leaflet.controller;

import app.dongjeon.common.provider.UserPrincipal;
import app.dongjeon.common.response.ApiResponse;
import app.dongjeon.domain.leaflet.dto.LeafletEventRequest;
import app.dongjeon.domain.leaflet.service.LeafletEventService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/leaflet-events")
@RequiredArgsConstructor
@Tag(name = "전단 조회 기록 API", description = "로그인 없이 보내는 조회·전화·길찾기·링크 이벤트 수집. 토큰이 있으면 사용자 id를 채운다.")
public class LeafletEventController {

    private final LeafletEventService leafletEventService;

    @Operation(summary = "전단 이벤트 기록")
    @PostMapping
    public ApiResponse<Void> recordLeafletEvent(@AuthenticationPrincipal UserPrincipal principal,
                                                @Valid @RequestBody LeafletEventRequest request) {
        leafletEventService.recordLeafletEvent(principal == null ? null : principal.userId(), request);
        return ApiResponse.success(null);
    }
}
