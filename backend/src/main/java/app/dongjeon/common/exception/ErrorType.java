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
    IMAGE_INVALID(HttpStatus.BAD_REQUEST, "IM400", "JPG 또는 PNG 사진만 올릴 수 있습니다. (장당 10MB, 가로·세로 8000px 이하)"),
    LEAFLET_IMAGE_LIMIT_EXCEEDED(HttpStatus.BAD_REQUEST, "LI400", "사진은 5장까지 올릴 수 있습니다."),
    LEAFLET_IMAGE_REQUIRED(HttpStatus.BAD_REQUEST, "LIR400", "심사를 요청하려면 사진을 1장 이상 올려주세요."),
    LEAFLET_REGION_INVALID(HttpStatus.BAD_REQUEST, "LR400", "노출 동네는 서비스 지역에서 4곳까지 고를 수 있습니다."),
    LEAFLET_REGION_REQUIRED(HttpStatus.BAD_REQUEST, "LRR400", "심사를 요청하려면 노출 동네를 1곳 이상 골라주세요."),
    LEAFLET_PERIOD_INVALID(HttpStatus.BAD_REQUEST, "LP400", "시작일은 끝나는 날짜보다 늦을 수 없고, 기간은 90일까지입니다."),
    LEAFLET_PERIOD_EXPIRED(HttpStatus.BAD_REQUEST, "LPE400", "끝나는 날짜가 지났습니다. 날짜를 고쳐주세요."),
    LEAFLET_EXTEND_INVALID(HttpStatus.BAD_REQUEST, "LE400", "새 끝나는 날짜는 지금보다 늦고, 시작일부터 90일 이내여야 합니다."),
    CATEGORY_INVALID(HttpStatus.BAD_REQUEST, "C400", "선택할 수 없는 업종입니다."),
    LEAFLET_LOCATION_REQUIRED(HttpStatus.BAD_REQUEST, "LL400", "가까운순은 현재 위치가 필요합니다."),
    REJECT_MEMO_REQUIRED(HttpStatus.BAD_REQUEST, "RM400", "기타 사유는 내용을 적어주세요."),
    ISSUE_DETAIL_REQUIRED(HttpStatus.BAD_REQUEST, "ID400", "기타 사유는 내용을 적어주세요."),
    SUGGESTION_REGION_INVALID(HttpStatus.BAD_REQUEST, "SR400", "추천할 수 없는 동네입니다."),
    SUGGESTION_STORE_NAME_REQUIRED(HttpStatus.BAD_REQUEST, "SN400", "가게 이름을 입력해주세요."),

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
    REVIEW_NOT_FOUND(HttpStatus.NOT_FOUND, "RV404", "심사를 찾을 수 없습니다."),
    LEAFLET_NOT_FOUND(HttpStatus.NOT_FOUND, "L404", "전단을 찾을 수 없습니다."),
    REGION_NOT_FOUND(HttpStatus.NOT_FOUND, "RG404", "동네를 찾을 수 없습니다."),
    CATEGORY_NOT_FOUND(HttpStatus.NOT_FOUND, "C404", "업종을 찾을 수 없습니다."),

    // 409
    DATA_INTEGRITY_VIOLATION(HttpStatus.CONFLICT, "D409", "필드가 올바르지 않습니다."),
    EMAIL_DUPLICATION(HttpStatus.CONFLICT, "E409", "이미 존재하는 이메일입니다."),
    STORE_CONVERSION_NOT_ALLOWED(HttpStatus.CONFLICT, "SC409", "관리자 계정은 가게를 등록할 수 없습니다."),
    STORE_LIMIT_EXCEEDED(HttpStatus.CONFLICT, "SM409", "가게는 5개까지 등록할 수 있습니다."),
    BUSINESS_NO_DUPLICATION(HttpStatus.CONFLICT, "B409", "이미 등록된 사업자등록번호입니다."),
    LEAFLET_ACTION_NOT_ALLOWED(HttpStatus.CONFLICT, "L409", "지금 상태에서는 할 수 없는 작업입니다."),
    STORE_NOT_ACTIVE(HttpStatus.CONFLICT, "SA409", "이용이 정지된 가게입니다. 고객센터로 문의해주세요."),
    REVIEW_ALREADY_HANDLED(HttpStatus.CONFLICT, "RH409", "이미 처리된 심사입니다."),
    REVIEW_PERIOD_EXPIRED(HttpStatus.CONFLICT, "RPE409", "끝나는 날짜가 지난 전단은 승인할 수 없습니다. 반려해주세요."),
    STORE_STATUS_UNCHANGED(HttpStatus.CONFLICT, "SU409", "이미 그 상태인 가게입니다."),
    ISSUE_ALREADY_REPORTED(HttpStatus.CONFLICT, "IR409", "이미 알려주셨어요."),
    ISSUE_ALREADY_HANDLED(HttpStatus.CONFLICT, "IH409", "이미 처리된 신고입니다."),
    SUGGESTION_ALREADY_CHANGED(HttpStatus.CONFLICT, "SG409", "이미 상태가 바뀐 추천입니다."),
    CATEGORY_CODE_DUPLICATE(HttpStatus.CONFLICT, "CD409", "이미 있는 업종 코드입니다."),

    // 429
    SUGGESTION_DAILY_LIMIT(HttpStatus.TOO_MANY_REQUESTS, "SL429", "오늘은 더 추천할 수 없습니다. 내일 다시 시도해주세요."),

    // 500 ERROR
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "I500", "알 수 없는 오류가 발생하였습니다."),

    // 503 ERROR
    GEOCODING_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "G503", "주소 확인 서비스에 일시적인 문제가 있습니다. 잠시 후 다시 시도해주세요."),


    ;

    private final HttpStatus httpStatus;
    private final String code;
    private final String message;
}
