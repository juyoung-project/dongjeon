package app.dongjeon.domain.category.controller;

import app.dongjeon.common.response.ApiResponse;
import app.dongjeon.domain.category.dto.CategoryResponse;
import app.dongjeon.domain.category.service.CategoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/categories")
@RequiredArgsConstructor
@Tag(name = "업종")
public class CategoryController {

    private final CategoryService categoryService;

    // 로그인 전에도 업종별로 둘러볼 수 있어야 하므로 인증 없이 연다(SecurityConfig).
    @Operation(summary = "사용 중인 업종 목록")
    @GetMapping
    public ApiResponse<List<CategoryResponse>> getCategoryList() {
        return ApiResponse.success(categoryService.getCategoryList());
    }
}
