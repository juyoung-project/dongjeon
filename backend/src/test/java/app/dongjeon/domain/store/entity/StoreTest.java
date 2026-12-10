package app.dongjeon.domain.store.entity;

import app.dongjeon.common.geo.Coordinate;
import app.dongjeon.common.geo.GeocodedAddress;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class StoreTest {

    @Test
    void newStore_active() {
        assertThat(Store.builder().name("봉명 헬스").build().getStatus()).isEqualTo(StoreStatus.ACTIVE);
    }

    @Test
    void update_changesInfoAndAddress() {
        Store store = Store.builder().name("봉명 헬스").businessNo("1234567890").ceoName("김사장")
                .roadAddress("대전 유성구 봉명로 1").latitude(new BigDecimal("1.1")).longitude(new BigDecimal("2.2")).build();

        store.update("새 헬스", "0421234567", "09:00~18:00", "34111", "대전 유성구 대학로 99", "봉명동 1", "2층",
                new GeocodedAddress(new Coordinate(new BigDecimal("36.35"), new BigDecimal("127.34")), "3020011100"));

        assertThat(store.getName()).isEqualTo("새 헬스");
        assertThat(store.getPhone()).isEqualTo("0421234567");
        assertThat(store.getBusinessHours()).isEqualTo("09:00~18:00");
        assertThat(store.getZipCode()).isEqualTo("34111");
        assertThat(store.getRoadAddress()).isEqualTo("대전 유성구 대학로 99");
        assertThat(store.getJibunAddress()).isEqualTo("봉명동 1");
        assertThat(store.getAddressDetail()).isEqualTo("2층");
        assertThat(store.getLatitude()).isEqualByComparingTo("36.35");
        assertThat(store.getLongitude()).isEqualByComparingTo("127.34");
        assertThat(store.getRegionCode()).isEqualTo("3020011100");
        assertThat(store.getBusinessNo()).isEqualTo("1234567890");
        assertThat(store.getCeoName()).isEqualTo("김사장");
    }

    @Test
    void update_nullLocation_keepsCoordinateAndRegion() {
        Store store = Store.builder().regionCode("3020011100").latitude(new BigDecimal("1.1")).longitude(new BigDecimal("2.2")).build();

        store.update("새 헬스", "0421234567", null, "34111", "대전 유성구 봉명로 1", null, null, null);

        assertThat(store.getLatitude()).isEqualByComparingTo("1.1");
        assertThat(store.getLongitude()).isEqualByComparingTo("2.2");
        assertThat(store.getRegionCode()).isEqualTo("3020011100");
    }
}
