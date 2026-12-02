package app.dongjeon.auth.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

// 입력 길이는 users 컬럼 길이(email VARCHAR(50), name VARCHAR(10))를 넘지 않아야 한다.
class SignUpRequestTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void lengthsWithinColumns_valid() {
        String email = "a".repeat(44) + "@b.com";
        assertThat(validator.validate(new SignUpRequest(email, "pw123456", "가".repeat(10)))).isEmpty();
    }

    @Test
    void nameOverTen_invalid() {
        assertThat(validator.validate(new SignUpRequest("a@b.com", "pw123456", "가".repeat(11))))
                .extracting(v -> v.getPropertyPath().toString()).containsExactly("name");
    }

    @Test
    void emailOverFifty_invalid() {
        String email = "a".repeat(45) + "@b.com";
        assertThat(validator.validate(new SignUpRequest(email, "pw123456", "가")))
                .extracting(v -> v.getPropertyPath().toString()).containsExactly("email");
    }
}
