package app.dongjeon.common.geo;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class GeoDistanceTest {

    @Test
    void meters_knownPoints() {
        double meters = GeoDistance.calculateMeters(36.3504, 127.3845, 36.3624, 127.3565);

        assertThat(meters).isCloseTo(2840.3, within(28.4));
    }

    @Test
    void meters_samePoint_zero() {
        assertThat(GeoDistance.calculateMeters(36.35, 127.38, 36.35, 127.38)).isZero();
    }
}
