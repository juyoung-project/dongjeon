package app.dongjeon.domain.leaflet.controller;

import app.dongjeon.common.provider.UserPrincipal;
import app.dongjeon.common.response.ApiResponse;
import app.dongjeon.domain.leaflet.dto.EndedLeafletResponse;
import app.dongjeon.domain.leaflet.dto.LeafletCardResponse;
import app.dongjeon.domain.leaflet.dto.LeafletDetailResponse;
import app.dongjeon.domain.leaflet.dto.LeafletIssueCreateRequest;
import app.dongjeon.domain.leaflet.dto.LeafletSort;
import app.dongjeon.domain.leaflet.service.LeafletIssueService;
import app.dongjeon.domain.leaflet.service.LeafletSaveService;
import app.dongjeon.domain.leaflet.service.PublicLeafletService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/leaflets")
@RequiredArgsConstructor
@Tag(name = "전단 API", description = "로그인 없이 보는 게시 중 전단 목록·상세. 토큰이 있으면 저장 여부를 채운다.")
public class LeafletController {

    private final PublicLeafletService publicLeafletService;
    private final LeafletSaveService leafletSaveService;
    private final LeafletIssueService leafletIssueService;

    @Operation(summary = "게시 중 전단 목록 조회")
    @GetMapping
    public ApiResponse<List<LeafletCardResponse>> getLeafletList(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam @Pattern(regexp = "\\d{10}") String regionCode,
            @RequestParam(required = false) String categoryCode,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "DUE") LeafletSort sort,
            @RequestParam(required = false) Double lat,
            @RequestParam(required = false) Double lng) {
        return ApiResponse.success(publicLeafletService.getLeafletList(
                userIdOf(principal), regionCode, categoryCode, keyword, sort, lat, lng));
    }

    @Operation(summary = "마감 전단 안내", description = "기간이 끝난 승인 전단의 가게 이름, 가게 동, 같은 가게의 게시 중 전단. 그 밖은 404")
    @GetMapping("/{leafletId}/ended")
    public ApiResponse<EndedLeafletResponse> getEndedLeaflet(@PathVariable Integer leafletId) {
        return ApiResponse.success(publicLeafletService.getEndedLeaflet(leafletId));
    }

    @Operation(summary = "게시 중 전단 상세 조회")
    @GetMapping("/{leafletId}")
    public ApiResponse<LeafletDetailResponse> getLeaflet(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Integer leafletId,
            @RequestParam(required = false) Double lat,
            @RequestParam(required = false) Double lng) {
        return ApiResponse.success(publicLeafletService.getLeaflet(userIdOf(principal), leafletId, lat, lng));
    }

    @Operation(summary = "전단 저장", description = "로그인 필요. 이미 저장했으면 아무것도 하지 않는다.")
    @PutMapping("/{leafletId}/save")
    public ApiResponse<Void> saveLeaflet(@AuthenticationPrincipal UserPrincipal principal,
                                         @PathVariable Integer leafletId,
                                         @RequestHeader("X-Device-Id") String deviceId) {
        leafletSaveService.saveLeaflet(principal.userId(), leafletId, deviceId);
        return ApiResponse.success(null);
    }

    @Operation(summary = "전단 저장 취소", description = "로그인 필요. 마감된 전단도 취소할 수 있다.")
    @DeleteMapping("/{leafletId}/save")
    public ApiResponse<Void> unsaveLeaflet(@AuthenticationPrincipal UserPrincipal principal,
                                           @PathVariable Integer leafletId,
                                           @RequestHeader("X-Device-Id") String deviceId) {
        leafletSaveService.unsaveLeaflet(principal.userId(), leafletId, deviceId);
        return ApiResponse.success(null);
    }

    @Operation(summary = "잘못된 정보 알리기", description = "로그인 없이 알릴 수 있다. 같은 기기는 한 전단에 한 번만 알린다.")
    @PostMapping("/{leafletId}/issues")
    public ApiResponse<Void> createIssue(@AuthenticationPrincipal UserPrincipal principal,
                                         @PathVariable Integer leafletId,
                                         @RequestHeader("X-Device-Id") String deviceId,
                                         @Valid @RequestBody LeafletIssueCreateRequest request) {
        leafletIssueService.createIssue(userIdOf(principal), leafletId, deviceId, request);
        return ApiResponse.success(null);
    }

    private Integer userIdOf(UserPrincipal principal) {
        return principal == null ? null : principal.userId();
    }
}
