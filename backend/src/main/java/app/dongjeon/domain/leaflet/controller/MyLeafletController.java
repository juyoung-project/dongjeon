package app.dongjeon.domain.leaflet.controller;

import app.dongjeon.common.provider.UserPrincipal;
import app.dongjeon.common.response.ApiResponse;
import app.dongjeon.common.security.MerchantOnly;
import app.dongjeon.domain.leaflet.dto.LeafletCreateRequest;
import app.dongjeon.domain.leaflet.dto.LeafletExtendRequest;
import app.dongjeon.domain.leaflet.dto.LeafletUpdateRequest;
import app.dongjeon.domain.leaflet.dto.MyLeafletDetailResponse;
import app.dongjeon.domain.leaflet.dto.MyLeafletSummaryResponse;
import app.dongjeon.domain.leaflet.service.LeafletService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@MerchantOnly
@RestController
@RequestMapping("/api/v1/stores/{storeId}/leaflets")
@RequiredArgsConstructor
@Tag(name = "내 전단 API", description = "사장님 전단 등록·조회·수정·심사 요청·게시 관리")
public class MyLeafletController {

    private final LeafletService leafletService;

    @Operation(summary = "전단 등록(사진 포함)")
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<Integer> createLeaflet(@AuthenticationPrincipal UserPrincipal principal,
                                              @PathVariable Integer storeId,
                                              @Valid @RequestPart("data") LeafletCreateRequest request,
                                              @RequestPart(value = "images", required = false) List<MultipartFile> images) {
        return ApiResponse.success(leafletService.createLeaflet(principal.userId(), storeId, request, imagesOrEmpty(images)));
    }

    @Operation(summary = "내 전단 목록 조회")
    @GetMapping
    public ApiResponse<List<MyLeafletSummaryResponse>> getMyLeafletList(@AuthenticationPrincipal UserPrincipal principal,
                                                                        @PathVariable Integer storeId) {
        return ApiResponse.success(leafletService.getMyLeafletList(principal.userId(), storeId));
    }

    @Operation(summary = "내 전단 상세 조회")
    @GetMapping("/{leafletId}")
    public ApiResponse<MyLeafletDetailResponse> getMyLeaflet(@AuthenticationPrincipal UserPrincipal principal,
                                                             @PathVariable Integer storeId,
                                                             @PathVariable Integer leafletId) {
        return ApiResponse.success(leafletService.getMyLeaflet(principal.userId(), storeId, leafletId));
    }

    @Operation(summary = "전단 수정(사진 포함)")
    @PutMapping(value = "/{leafletId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<Void> updateLeaflet(@AuthenticationPrincipal UserPrincipal principal,
                                           @PathVariable Integer storeId,
                                           @PathVariable Integer leafletId,
                                           @Valid @RequestPart("data") LeafletUpdateRequest request,
                                           @RequestPart(value = "images", required = false) List<MultipartFile> images) {
        leafletService.updateLeaflet(principal.userId(), storeId, leafletId, request, imagesOrEmpty(images));
        return ApiResponse.success(null);
    }

    @Operation(summary = "심사 요청")
    @PostMapping("/{leafletId}/review-request")
    public ApiResponse<Void> requestReview(@AuthenticationPrincipal UserPrincipal principal,
                                           @PathVariable Integer storeId,
                                           @PathVariable Integer leafletId) {
        leafletService.requestReview(principal.userId(), storeId, leafletId);
        return ApiResponse.success(null);
    }

    @Operation(summary = "심사 요청 취소")
    @PostMapping("/{leafletId}/review-cancel")
    public ApiResponse<Void> cancelReview(@AuthenticationPrincipal UserPrincipal principal,
                                          @PathVariable Integer storeId,
                                          @PathVariable Integer leafletId) {
        leafletService.cancelReview(principal.userId(), storeId, leafletId);
        return ApiResponse.success(null);
    }

    @Operation(summary = "게시 기간 연장")
    @PostMapping("/{leafletId}/extend")
    public ApiResponse<Void> extendLeaflet(@AuthenticationPrincipal UserPrincipal principal,
                                           @PathVariable Integer storeId,
                                           @PathVariable Integer leafletId,
                                           @Valid @RequestBody LeafletExtendRequest request) {
        leafletService.extendLeaflet(principal.userId(), storeId, leafletId, request);
        return ApiResponse.success(null);
    }

    @Operation(summary = "전단 내리기")
    @PostMapping("/{leafletId}/hide")
    public ApiResponse<Void> hideLeaflet(@AuthenticationPrincipal UserPrincipal principal,
                                         @PathVariable Integer storeId,
                                          @PathVariable Integer leafletId) {
        leafletService.hideLeaflet(principal.userId(), storeId, leafletId);
        return ApiResponse.success(null);
    }

    @Operation(summary = "전단 다시 올리기(복사본 생성)")
    @PostMapping("/{leafletId}/repost")
    public ApiResponse<Integer> repostLeaflet(@AuthenticationPrincipal UserPrincipal principal,
                                              @PathVariable Integer storeId,
                                              @PathVariable Integer leafletId) {
        return ApiResponse.success(leafletService.repostLeaflet(principal.userId(), storeId, leafletId));
    }

    @Operation(summary = "전단 삭제")
    @DeleteMapping("/{leafletId}")
    public ApiResponse<Void> deleteLeaflet(@AuthenticationPrincipal UserPrincipal principal,
                                           @PathVariable Integer storeId,
                                           @PathVariable Integer leafletId) {
        leafletService.deleteLeaflet(principal.userId(), storeId, leafletId);
        return ApiResponse.success(null);
    }

    private List<MultipartFile> imagesOrEmpty(List<MultipartFile> images) {
        return images == null ? List.of() : images;
    }
}
