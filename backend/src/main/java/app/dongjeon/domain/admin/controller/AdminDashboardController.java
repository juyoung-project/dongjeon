package app.dongjeon.domain.admin.controller;

import app.dongjeon.common.response.ApiResponse;
import app.dongjeon.common.security.AdminOnly;
import app.dongjeon.domain.admin.dto.AdminDashboardResponse;
import app.dongjeon.domain.admin.service.AdminDashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@AdminOnly
@RestController
@RequestMapping("/api/v1/admin/dashboard")
@RequiredArgsConstructor
@Tag(name = "관리자 대시보드 API", description = "처리할 일과 최근 지표")
public class AdminDashboardController {

    private final AdminDashboardService adminDashboardService;

    @Operation(summary = "대시보드", description = "이벤트·새 가게는 최근 7일, 심사 지표는 최근 30일")
    @GetMapping
    public ApiResponse<AdminDashboardResponse> getDashboard() {
        return ApiResponse.success(adminDashboardService.getDashboard());
    }
}
