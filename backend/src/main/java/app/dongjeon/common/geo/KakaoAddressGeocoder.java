package app.dongjeon.common.geo;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Optional;

@Slf4j
@Component
public class KakaoAddressGeocoder implements AddressGeocoder {

    private final RestClient restClient;

    // RestClient.Builder 자동 구성 모듈이 의존성에 없어 빈을 주입받지 않고 직접 만든다.
    // 생성자가 둘이므로 스프링이 쓸 생성자를 지정한다(다른 하나는 테스트용).
    @Autowired
    public KakaoAddressGeocoder(
            @Value("${kakao.local.base-url}") String baseUrl,
            @Value("${kakao.local.rest-api-key}") String restApiKey,
            @Value("${kakao.local.connect-timeout}") Duration connectTimeout,
            @Value("${kakao.local.read-timeout}") Duration readTimeout) {
        this(RestClient.builder().requestFactory(requestFactory(connectTimeout, readTimeout)), baseUrl, restApiKey);
    }

    KakaoAddressGeocoder(RestClient.Builder builder, String baseUrl, String restApiKey) {
        this.restClient = builder
                .baseUrl(baseUrl)
                .defaultHeader("Authorization", "KakaoAK " + restApiKey)
                .build();
    }

    private static SimpleClientHttpRequestFactory requestFactory(Duration connectTimeout, Duration readTimeout) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectTimeout);
        factory.setReadTimeout(readTimeout);
        return factory;
    }

    @Override
    public Optional<GeocodedAddress> geocode(String address) {
        AddressSearchResponse response;
        try {
            response = restClient.get()
                    .uri(uri -> uri.path("/v2/local/search/address.json").queryParam("query", "{address}").build(address))
                    .retrieve()
                    .body(AddressSearchResponse.class);
        } catch (RestClientException e) {
            log.warn("Kakao geocoding failed: {}", e.getMessage());
            throw new ApiException(ErrorType.GEOCODING_UNAVAILABLE);
        }
        if (response == null || response.documents() == null || response.documents().isEmpty()) {
            return Optional.empty();
        }
        Document first = response.documents().get(0);
        Coordinate coordinate = new Coordinate(new BigDecimal(first.y()), new BigDecimal(first.x()));
        String regionCode = first.address() == null ? null : first.address().bCode();
        return Optional.of(new GeocodedAddress(coordinate, regionCode));
    }

    private record AddressSearchResponse(List<Document> documents) {
    }

    // x 가 경도, y 가 위도다.
    // address 는 문서에 null 가능 여부가 명시되지 않아 없을 수 있다고 본다.
    private record Document(String x, String y, Address address) {
    }

    private record Address(@JsonProperty("b_code") String bCode) {
    }
}
