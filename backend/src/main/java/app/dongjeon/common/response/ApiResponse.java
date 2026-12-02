package app.dongjeon.common.response;


import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> {

    private final LocalDateTime timestamp;
    private final HttpStatus status;
    private final String code;
    private final String message;
    private final T data;

    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(LocalDateTime.now(), HttpStatus.OK, null,"SUCCESS", data);
    }

    public static <T> ApiResponse<T> success(HttpStatus status ,T data) {
        return new ApiResponse<>(LocalDateTime.now(), status, null, "SUCCESS", data);
    }

    public static ApiResponse<Void> error(HttpStatus status, String code, String message) {
        return new ApiResponse<>(LocalDateTime.now(), status, code, message, null);
    }



}