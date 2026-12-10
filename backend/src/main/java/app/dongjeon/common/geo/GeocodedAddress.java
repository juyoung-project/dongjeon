package app.dongjeon.common.geo;

// regionCode 는 법정동코드(10자리)이며, 외부 응답에 없으면 null 이다.
public record GeocodedAddress(Coordinate coordinate, String regionCode) {
}
