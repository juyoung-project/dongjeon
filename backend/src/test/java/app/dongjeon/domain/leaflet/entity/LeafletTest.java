package app.dongjeon.domain.leaflet.entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class LeafletTest {

    private final LocalDateTime startAt = LocalDateTime.of(2026, 12, 10, 0, 0, 0);
    private final LocalDateTime endAt = LocalDateTime.of(2026, 12, 16, 23, 59, 59);

    private Leaflet leaflet(LeafletStatus status) {
        Leaflet leaflet = Leaflet.builder().title("PT 체험").summary("체험 무료")
                .startAt(startAt).endAt(endAt).regionCodes(Set.of("3020011000")).build();
        leaflet.changeStatus(status);
        return leaflet;
    }

    @Test
    void getPhase_approvedBeforeStart_scheduled() {
        assertThat(leaflet(LeafletStatus.APPROVED).getPhase(startAt.minusSeconds(1)))
                .isEqualTo(LeafletPhase.SCHEDULED);
    }

    @Test
    void getPhase_approvedBetween_live() {
        assertThat(leaflet(LeafletStatus.APPROVED).getPhase(startAt.plusDays(1)))
                .isEqualTo(LeafletPhase.LIVE);
    }

    @Test
    void getPhase_approvedAfterEnd_expired() {
        assertThat(leaflet(LeafletStatus.APPROVED).getPhase(endAt.plusSeconds(1)))
                .isEqualTo(LeafletPhase.EXPIRED);
    }

    @Test
    void getPhase_draft_draft() {
        assertThat(leaflet(LeafletStatus.DRAFT).getPhase(startAt.plusDays(1))).isEqualTo(LeafletPhase.DRAFT);
    }

    @Test
    void getPhase_hidden_hidden() {
        assertThat(leaflet(LeafletStatus.HIDDEN).getPhase(endAt.plusDays(1))).isEqualTo(LeafletPhase.HIDDEN);
    }

    @Test
    void hide_setsHiddenAt() {
        Leaflet leaflet = leaflet(LeafletStatus.APPROVED);
        LocalDateTime now = startAt.plusDays(1);

        leaflet.hide(now);

        assertThat(leaflet.getStatus()).isEqualTo(LeafletStatus.HIDDEN);
        assertThat(leaflet.getHiddenAt()).isEqualTo(now);
    }
}
