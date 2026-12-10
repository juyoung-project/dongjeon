package app.dongjeon.common.exception;

import app.dongjeon.common.response.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.util.Map;
import java.util.Optional;

@Slf4j
@RestControllerAdvice
public class GlobalException {

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiResponse<Void>> handleApiException(ApiException e) {
        log.warn("ApiException: [{}] {}", e.getErrorType().getCode(), e.getMessage());
        HttpStatus status = e.getErrorType().getHttpStatus();
        return ResponseEntity
                .status(status)
                .body(ApiResponse.error(status,e.getErrorType().getCode(), e.getMessage()));
    }

    // @PreAuthorize 등 메서드 권한 검사 거절
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> handleAccessDenied(AccessDeniedException e) {
        ErrorType errorType = ErrorType.FORBIDDEN;
        return ResponseEntity
                .status(errorType.getHttpStatus())
                .body(ApiResponse.error(errorType.getHttpStatus(), errorType.getCode(), errorType.getMessage()));
    }

    // valid 어노테이션 확인
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidation(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .orElse(ErrorType.VALIDATION_FAILED.getMessage());

        return ResponseEntity
                .badRequest()
                .body(ApiResponse.error(ErrorType.VALIDATION_FAILED.getHttpStatus(), ErrorType.VALIDATION_FAILED.getCode(), message));

    }

    // JSON 파싱 오류
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> handleInvalidRequestBody(HttpMessageNotReadableException e) {
        log.warn("JSON 파싱 오류: {}", e.getMessage());
        ErrorType errorType = ErrorType.INVALID_REQUEST_BODY;
        return ResponseEntity
                .badRequest()
                .body(ApiResponse.error(errorType.getHttpStatus(), errorType.getCode(), errorType.getMessage()));
    }

    // 업로드 크기 제한(multipart 설정) 초과
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiResponse<Void>> handleMaxUploadSize(MaxUploadSizeExceededException e) {
        log.warn("Upload size exceeded: {}", e.getMessage());
        ErrorType errorType = ErrorType.IMAGE_INVALID;
        return ResponseEntity
                .badRequest()
                .body(ApiResponse.error(errorType.getHttpStatus(), errorType.getCode(), errorType.getMessage()));
    }

    // 사용자가 입력을 고치면 해결되는 중복은 이유를 알려주는 409 로 바꾼다. 나머지는 서버 결함으로 보고 500 으로 답한다.
    // 제약 이름은 schema.sql 의 UNIQUE KEY 이름과 같아야 한다.
    static final Map<String, String> DUPLICATE_MESSAGES = Map.of(
            "uq_users_email", "이미 가입된 이메일입니다.",
            "uq_user_social_info_provider", "이미 연결된 소셜 계정입니다.",
            "uq_stores_business_no", "이미 등록된 사업자등록번호입니다."
    );

    // DB 제약조건 위반
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleDataIntegrity(DataIntegrityViolationException e) {
        String detail = String.valueOf(e.getMostSpecificCause().getMessage());
        Optional<String> duplicateMessage = DUPLICATE_MESSAGES.entrySet().stream()
                .filter(entry -> detail.contains(entry.getKey()))
                .map(Map.Entry::getValue)
                .findFirst();
        ErrorType errorType = ErrorType.DATA_INTEGRITY_VIOLATION;
        if (duplicateMessage.isPresent()) {
            log.warn("Duplicate value rejected: {}", detail);
            return ResponseEntity
                    .status(HttpStatus.CONFLICT)
                    .body(ApiResponse.error(errorType.getHttpStatus(), errorType.getCode(), duplicateMessage.get()));
        }

        log.error("DB 제약조건 위반", e);
        return ResponseEntity
                .internalServerError()
                .body(ApiResponse.error(errorType.getHttpStatus(), errorType.getCode(), errorType.getMessage()));
    }


    // 요청한 쪽의 실수(없는 주소, 맞지 않는 메서드·형식, 숫자 자리에 문자 등)는 그 상태 코드로 답한다.
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleException(Exception e) {
        HttpStatus clientStatus = e instanceof TypeMismatchException ? HttpStatus.BAD_REQUEST
                : e instanceof ErrorResponse errorResponse && errorResponse.getStatusCode().is4xxClientError()
                ? HttpStatus.valueOf(errorResponse.getStatusCode().value())
                : null;
        if (clientStatus != null) {
            log.warn("Client error {}: {}", clientStatus.value(), e.getMessage());
            ErrorType errorType = clientStatus == HttpStatus.NOT_FOUND ? ErrorType.RESOURCE_NOT_FOUND : ErrorType.INVALID_REQUEST;
            return ResponseEntity.status(clientStatus)
                    .body(ApiResponse.error(clientStatus, errorType.getCode(), errorType.getMessage()));
        }
        log.error("Unhandled exception", e);
        ErrorType errorType = ErrorType.INTERNAL_SERVER_ERROR;
        return ResponseEntity
                .internalServerError()
                .body(ApiResponse.error(errorType.getHttpStatus(), errorType.getCode(), errorType.getMessage()));
    }

}
