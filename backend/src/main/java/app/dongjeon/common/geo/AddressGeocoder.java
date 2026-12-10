package app.dongjeon.common.geo;

import java.util.Optional;

public interface AddressGeocoder {

    // 주소의 위치를 찾지 못하면 빈 값을 돌려주고, 외부 서비스 호출이 실패하면 GEOCODING_UNAVAILABLE 예외를 던진다.
    Optional<GeocodedAddress> geocode(String address);
}
