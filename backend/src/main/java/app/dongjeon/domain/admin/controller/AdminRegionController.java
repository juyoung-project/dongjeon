package app.dongjeon.domain.admin.controller;

import app.dongjeon.common.response.ApiResponse;
import app.dongjeon.common.security.AdminOnly;
import app.dongjeon.domain.admin.dto.OpenRegionResponse;
import app.dongjeon.domain.admin.dto.RegionOpenChangeRequest;
import app.dongjeon.domain.admin.dto.RegionSearchItemResponse;
import app.dongjeon.domain.admin.service.AdminRegionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@AdminOnly
@RestController
@RequestMapping("/api/v1/admin/regions")
@RequiredArgsConstructor
@Tag(name = "관리자 지역 API", description = "오픈 동네를 열고 닫는다")
public class AdminRegionController {

    private final AdminRegionService adminRegionService;

    @Operation(summary = "오픈 동네 목록", description = "각 동의 게시 중 전단 수 포함")
    @GetMapping("/open")
    public ApiResponse<List<OpenRegionResponse>> getOpenRegionList() {
        return ApiResponse.success(adminRegionService.getOpenRegionList());
    }

    @Operation(summary = "동 찾기", description = "동 이름이나 시군구 이름. 공백 제거 후 1~20자, 최대 30개")
    @GetMapping
    public ApiResponse<List<RegionSearchItemResponse>> searchRegionList(@RequestParam(required = false) String keyword) {
        return ApiResponse.success(adminRegionService.searchRegionList(keyword));
    }

    @Operation(summary = "오픈 동네 열기·닫기")
    @PutMapping("/{code}/open")
    public ApiResponse<Void> changeRegionOpen(@PathVariable @Pattern(regexp = "\\d{10}") String code,
                                              @Valid @RequestBody RegionOpenChangeRequest request) {
        adminRegionService.changeRegionOpen(code, request.open());
        return ApiResponse.success(null);
    }
}
