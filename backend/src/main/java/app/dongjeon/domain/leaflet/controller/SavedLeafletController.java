package app.dongjeon.domain.leaflet.controller;

import app.dongjeon.common.provider.UserPrincipal;
import app.dongjeon.common.response.ApiResponse;
import app.dongjeon.domain.leaflet.dto.SavedLeafletResponse;
import app.dongjeon.domain.leaflet.service.LeafletSaveService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/users/me/saved-leaflets")
@RequiredArgsConstructor
@Tag(name = "저장한 전단 API", description = "로그인한 사용자가 저장한 전단 목록")
public class SavedLeafletController {

    private final LeafletSaveService leafletSaveService;

    @Operation(summary = "저장한 전단 목록 조회", description = "최근 저장순. 게시 중이 아닌 전단은 visible=false 로 내려준다.")
    @GetMapping
    public ApiResponse<List<SavedLeafletResponse>> getSavedLeafletList(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(leafletSaveService.getSavedLeafletList(principal.userId()));
    }
}
