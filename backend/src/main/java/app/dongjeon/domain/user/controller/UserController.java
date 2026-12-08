package app.dongjeon.domain.user.controller;

import app.dongjeon.common.provider.UserPrincipal;
import app.dongjeon.common.response.ApiResponse;
import app.dongjeon.domain.user.dto.UserMeResponse;
import app.dongjeon.domain.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Tag(name = "사용자")
public class UserController {

    private final UserService userService;

    // 소셜 로그인 직후 화면이 토큰만 가진 상태에서 이름과 역할을 받아 가기 위해 쓴다.
    @Operation(summary = "내 정보")
    @GetMapping("/me")
    public ApiResponse<UserMeResponse> me(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(userService.getMe(principal.userId()));
    }
}
