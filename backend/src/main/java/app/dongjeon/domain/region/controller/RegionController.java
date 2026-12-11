package app.dongjeon.domain.region.controller;

import app.dongjeon.common.response.ApiResponse;
import app.dongjeon.domain.region.dto.RegionResponse;
import app.dongjeon.domain.region.service.RegionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/regions")
@RequiredArgsConstructor
@Tag(name = "지역")
public class RegionController {

    private final RegionService regionService;

    // 로그인 전에도 동네를 고를 수 있어야 하므로 인증 없이 연다(SecurityConfig).
    @Operation(summary = "서비스 지역 읍면동 목록")
    @GetMapping
    public ApiResponse<List<RegionResponse>> getServiceRegions() {
        return ApiResponse.success(regionService.getServiceRegions());
    }

    // 사장님 노출 동네 고르기와 홈 빈 화면의 준비 중 표시에 쓴다.
    @Operation(summary = "오픈 동네 목록")
    @GetMapping("/open")
    public ApiResponse<List<RegionResponse>> getOpenRegionList() {
        return ApiResponse.success(regionService.getOpenRegionList());
    }
}
