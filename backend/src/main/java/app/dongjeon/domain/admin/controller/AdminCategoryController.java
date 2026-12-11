package app.dongjeon.domain.admin.controller;

import app.dongjeon.common.response.ApiResponse;
import app.dongjeon.common.security.AdminOnly;
import app.dongjeon.domain.admin.dto.AdminCategoryResponse;
import app.dongjeon.domain.admin.dto.CategoryActiveChangeRequest;
import app.dongjeon.domain.admin.dto.CategoryCreateRequest;
import app.dongjeon.domain.admin.dto.CategoryNameChangeRequest;
import app.dongjeon.domain.admin.dto.CategoryOrderChangeRequest;
import app.dongjeon.domain.admin.service.AdminCategoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@AdminOnly
@RestController
@RequestMapping("/api/v1/admin/categories")
@RequiredArgsConstructor
@Tag(name = "관리자 업종 API", description = "업종을 추가하고 이름·순서·숨김을 바꾼다")
public class AdminCategoryController {

    private final AdminCategoryService adminCategoryService;

    @Operation(summary = "업종 목록", description = "숨긴 업종 포함, 각 업종의 게시 중 전단 수")
    @GetMapping
    public ApiResponse<List<AdminCategoryResponse>> getCategoryList() {
        return ApiResponse.success(adminCategoryService.getCategoryList());
    }

    @Operation(summary = "업종 추가", description = "맨 뒤에 붙는다. 코드는 바꿀 수 없다")
    @PostMapping
    public ApiResponse<Void> createCategory(@Valid @RequestBody CategoryCreateRequest request) {
        adminCategoryService.createCategory(request);
        return ApiResponse.success(null);
    }

    @Operation(summary = "업종 순서 변경", description = "지우지 않은 업종 id 전체를 새 순서로")
    @PutMapping("/order")
    public ApiResponse<Void> changeCategoryOrder(@Valid @RequestBody CategoryOrderChangeRequest request) {
        adminCategoryService.changeCategoryOrder(request.ids());
        return ApiResponse.success(null);
    }

    @Operation(summary = "업종 이름 변경")
    @PutMapping("/{id}")
    public ApiResponse<Void> changeCategoryName(@PathVariable Integer id,
                                                @Valid @RequestBody CategoryNameChangeRequest request) {
        adminCategoryService.changeCategoryName(id, request.name());
        return ApiResponse.success(null);
    }

    @Operation(summary = "업종 숨기기·보이기", description = "숨긴 업종은 새 전단에서 고를 수 없다")
    @PutMapping("/{id}/active")
    public ApiResponse<Void> changeCategoryActive(@PathVariable Integer id,
                                                  @Valid @RequestBody CategoryActiveChangeRequest request) {
        adminCategoryService.changeCategoryActive(id, request.active());
        return ApiResponse.success(null);
    }
}
