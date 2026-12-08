package app.dongjeon.common.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
@AllArgsConstructor
public enum ErrorType {

    // 400 ERROR
    VALIDATION_FAILED(HttpStatus.BAD_REQUEST,"V400", "필수값이 입력되지 않았습니다."),
    INVALID_REQUEST_BODY(HttpStatus.BAD_REQUEST, "J400", "요청형식이 올바르지 않습니다"),
    INVALID_REQUEST(HttpStatus.BAD_REQUEST, "I400", "요청이 올바르지 않습니다"),
    ADDRESS_NOT_FOUND(HttpStatus.BAD_REQUEST, "AD400", "주소의 위치를 찾을 수 없습니다. 주소를 다시 선택해주세요."),

    // 401 ERROR
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "U401", "인증이 필요합니다"),
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "A401", "이메일 또는 비밀번호가 일치하지 않습니다."),

    // 403 ERROR
    FORBIDDEN(HttpStatus.FORBIDDEN, "F403", "접근 권한이 없습니다."),
    USER_SUSPENDED(HttpStatus.FORBIDDEN, "US403", "이용이 정지된 계정입니다. 고객센터로 문의해주세요."),
    ACCOUNT_LOCKED(HttpStatus.FORBIDDEN, "AL403", "로그인에 여러 번 실패해 잠시 잠겼습니다. 잠시 후 다시 시도해주세요."),

    // 404 Not Found
    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, "R404", "요청한 리소스를 찾을 수 없습니다."),
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "U404", "사용자를 찾을 수 없습니다."),
    STORE_NOT_FOUND(HttpStatus.NOT_FOUND, "S404", "등록된 가게가 없습니다."),

    // 409
    DATA_INTEGRITY_VIOLATION(HttpStatus.CONFLICT, "D409", "필드가 올바르지 않습니다."),
    EMAIL_DUPLICATION(HttpStatus.CONFLICT, "E409", "이미 존재하는 이메일입니다."),
    STORE_CONVERSION_NOT_ALLOWED(HttpStatus.CONFLICT, "SC409", "일반 회원만 가게를 등록할 수 있습니다."),
    BUSINESS_NO_DUPLICATION(HttpStatus.CONFLICT, "B409", "이미 등록된 사업자등록번호입니다."),

    // 500 ERROR
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "I500", "알 수 없는 오류가 발생하였습니다."),

    // 503 ERROR
    GEOCODING_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "G503", "주소 확인 서비스에 일시적인 문제가 있습니다. 잠시 후 다시 시도해주세요."),


    ;

    private final HttpStatus httpStatus;
    private final String code;
    private final String message;
}
