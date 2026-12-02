package app.dongjeon.auth.controller;

import app.dongjeon.auth.dto.SignInRequest;
import app.dongjeon.auth.dto.SignInResponse;
import app.dongjeon.auth.dto.SignUpRequest;
import app.dongjeon.auth.service.AuthService;
import app.dongjeon.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@Tag(name = "로그인 및 회원가입")
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "회원가입")
    @PostMapping("/sign-up")
    public ApiResponse<Void> signUp(@Valid @RequestBody SignUpRequest request) {
        authService.signUp(request);
        return ApiResponse.success(null);
    }

    @Operation(summary = "로그인")
    @PostMapping("/sign-in")
    public ApiResponse<SignInResponse> signIn(@Valid @RequestBody SignInRequest request) {
        return ApiResponse.success(authService.signIn(request));
    }

}
