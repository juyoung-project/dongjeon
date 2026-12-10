package app.dongjeon.common.geo;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.convert.ApplicationConversionService;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.ResponseCreator;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.Optional;

import static org.hamcrest.Matchers.startsWith;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class KakaoAddressGeocoderTest {

    private static final String BASE_URL = "https://kakao.test";
    private static final String ADDRESS = "대전 유성구 봉명로 1";
    private static final String API_KEY = "test-key";

    private MockRestServiceServer server;
    private KakaoAddressGeocoder geocoder;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        geocoder = new KakaoAddressGeocoder(builder, BASE_URL, API_KEY);
    }

    // 생성자가 둘이라 스프링이 어느 쪽으로 빈을 만들지 정하지 못하면 기동이 실패한다.
    @Test
    void springContext_createsBeanFromPropertyConstructor() {
        new ApplicationContextRunner()
                // 실제 기동처럼 "2s" 같은 값을 Duration 으로 바꾸는 변환기를 쓴다.
                .withInitializer(context -> context.getBeanFactory()
                        .setConversionService(ApplicationConversionService.getSharedInstance()))
                .withPropertyValues(
                        "kakao.local.base-url=" + BASE_URL,
                        "kakao.local.rest-api-key=" + API_KEY,
                        "kakao.local.connect-timeout=2s",
                        "kakao.local.read-timeout=3s")
                .withUserConfiguration(KakaoAddressGeocoder.class)
                .run(context -> assertThat(context).hasNotFailed().hasSingleBean(KakaoAddressGeocoder.class));
    }

    @Test
    void geocode_found_returnsLatLng() {
        respond(withSuccess("{\"documents\":[{\"x\":\"127.3500000\",\"y\":\"36.3500000\"}]}",
                MediaType.APPLICATION_JSON));

        Optional<GeocodedAddress> result = geocoder.geocode(ADDRESS);

        assertThat(result).contains(new GeocodedAddress(
                new Coordinate(new BigDecimal("36.3500000"), new BigDecimal("127.3500000")), null));
        server.verify();
    }

    @Test
    void geocode_readsBCode() {
        respond(withSuccess("{\"documents\":[{\"x\":\"127.3\",\"y\":\"36.3\",\"address\":{\"b_code\":\"3020011100\"}}]}",
                MediaType.APPLICATION_JSON));

        assertThat(geocoder.geocode(ADDRESS)).map(GeocodedAddress::regionCode).contains("3020011100");
    }

    @Test
    void geocode_noAddressObject_regionCodeNull() {
        respond(withSuccess("{\"documents\":[{\"x\":\"127.3\",\"y\":\"36.3\"}]}", MediaType.APPLICATION_JSON));

        Optional<GeocodedAddress> result = geocoder.geocode(ADDRESS);

        assertThat(result).isPresent();
        assertThat(result.get().coordinate().latitude()).isEqualByComparingTo("36.3");
        assertThat(result.get().regionCode()).isNull();
    }

    @Test
    void geocode_noDocuments_empty() {
        respond(withSuccess("{\"documents\":[]}", MediaType.APPLICATION_JSON));

        assertThat(geocoder.geocode(ADDRESS)).isEmpty();
    }

    @Test
    void geocode_unauthorized_unavailable() {
        respond(withStatus(HttpStatus.UNAUTHORIZED).contentType(MediaType.APPLICATION_JSON)
                .body("{\"errorType\":\"AccessDeniedError\"}"));

        assertThatThrownBy(() -> geocoder.geocode(ADDRESS))
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.getErrorType()).isEqualTo(ErrorType.GEOCODING_UNAVAILABLE);
                    assertThat(e.getMessage()).doesNotContain(API_KEY);
                });
    }

    @Test
    void geocode_quotaExceeded_unavailable() {
        respond(withStatus(HttpStatus.BAD_REQUEST).contentType(MediaType.APPLICATION_JSON)
                .body("{\"errorType\":\"-10\"}"));

        assertThatThrownBy(() -> geocoder.geocode(ADDRESS))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getErrorType()).isEqualTo(ErrorType.GEOCODING_UNAVAILABLE));
    }

    @Test
    void geocode_serverError_unavailable() {
        respond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        assertThatThrownBy(() -> geocoder.geocode(ADDRESS))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getErrorType()).isEqualTo(ErrorType.GEOCODING_UNAVAILABLE));
    }

    private void respond(ResponseCreator response) {
        server.expect(requestTo(startsWith(BASE_URL + "/v2/local/search/address.json")))
                .andExpect(method(HttpMethod.GET))
                .andExpect(request -> assertThat(request.getURI().getQuery()).isEqualTo("query=" + ADDRESS))
                .andExpect(header("Authorization", "KakaoAK " + API_KEY))
                .andRespond(response);
    }
}
