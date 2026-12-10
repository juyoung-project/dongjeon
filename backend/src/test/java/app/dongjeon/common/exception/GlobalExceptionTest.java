package app.dongjeon.common.exception;

import app.dongjeon.common.response.ApiResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import java.sql.SQLIntegrityConstraintViolationException;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionTest {

    private final GlobalException globalException = new GlobalException();

    @Test
    void knownDuplicate_conflictWithReason() {
        DataIntegrityViolationException e = new DataIntegrityViolationException("could not execute statement",
                new SQLIntegrityConstraintViolationException("Duplicate entry 'a@b.c' for key 'users.uq_users_email'"));

        ResponseEntity<ApiResponse<Void>> response = globalException.handleDataIntegrity(e);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().getMessage()).isEqualTo("이미 가입된 이메일입니다.");
    }

    @Test
    void socialLinkDuplicate_conflictWithReason() {
        DataIntegrityViolationException e = new DataIntegrityViolationException("could not execute statement",
                new SQLIntegrityConstraintViolationException("Duplicate entry 'KAKAO-1' for key 'user_social_info.uq_user_social_info_provider'"));

        ResponseEntity<ApiResponse<Void>> response = globalException.handleDataIntegrity(e);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().getMessage()).isEqualTo("이미 연결된 소셜 계정입니다.");
    }

    @Test
    void businessNoDuplicate_conflictWithReason() {
        DataIntegrityViolationException e = new DataIntegrityViolationException("could not execute statement",
                new SQLIntegrityConstraintViolationException("Duplicate entry '1234567890' for key 'stores.uq_stores_business_no'"));

        ResponseEntity<ApiResponse<Void>> response = globalException.handleDataIntegrity(e);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().getMessage()).isEqualTo("이미 등록된 사업자등록번호입니다.");
    }

    @Test
    void unknownViolation_serverError() {
        DataIntegrityViolationException e = new DataIntegrityViolationException("could not execute statement",
                new SQLIntegrityConstraintViolationException("Duplicate entry '1' for key 'others.uk_unknown'"));

        ResponseEntity<ApiResponse<Void>> response = globalException.handleDataIntegrity(e);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    }

    // 잘못된 주소·형식처럼 요청한 쪽의 실수는 4xx 로 답한다.
    @Test
    void pathTypeMismatch_badRequest() {
        ResponseEntity<ApiResponse<Void>> response = globalException.handleException(
                new TypeMismatchException("abc", Long.class));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void springClientErrors_keepTheirStatus() {
        ResponseEntity<ApiResponse<Void>> wrongMethod = globalException.handleException(
                new HttpRequestMethodNotSupportedException("DELETE"));
        ResponseEntity<ApiResponse<Void>> missingPart = globalException.handleException(
                new MissingServletRequestPartException("dto"));

        assertThat(wrongMethod.getStatusCode()).isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);
        assertThat(missingPart.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void unexpectedException_serverError() {
        ResponseEntity<ApiResponse<Void>> response = globalException.handleException(new IllegalStateException("boom"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @Test
    void maxUploadSizeExceeded_returnsImageInvalid() {
        ResponseEntity<ApiResponse<Void>> response =
                globalException.handleMaxUploadSize(new MaxUploadSizeExceededException(10L * 1024 * 1024));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().getCode()).isEqualTo("IM400");
    }

}
