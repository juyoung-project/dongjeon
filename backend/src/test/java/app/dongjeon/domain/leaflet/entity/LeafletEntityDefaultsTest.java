package app.dongjeon.domain.leaflet.entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

// JPA 는 null 필드도 INSERT 에 넣어 DB 기본값이 적용되지 않으므로, 생성 시점에 DB 기본값과 같은 값을 채운다.
class LeafletEntityDefaultsTest {

    private final LocalDateTime now = LocalDateTime.of(2026, 12, 2, 9, 0);

    @Test
    void leaflet_defaults() {
        Leaflet leaflet = Leaflet.builder().title("PT 체험").summary("체험 무료")
                .startAt(now).endAt(now.plusDays(7)).build();

        assertThat(leaflet.getStatus()).isEqualTo(LeafletStatus.DRAFT);
        assertThat(leaflet.getRadiusM()).isEqualTo(2000);
        assertThat(leaflet.getViewCount()).isZero();
        assertThat(leaflet.getSaveCount()).isZero();
    }

    @Test
    void leaflet_givenRadiusKept() {
        Leaflet leaflet = Leaflet.builder().radiusM(500).build();

        assertThat(leaflet.getRadiusM()).isEqualTo(500);
    }

    @Test
    void attachment_sortOrderDefaultsToZero() {
        LeafletAttachment attachment = LeafletAttachment.builder().fileType(LeafletFileType.ORIGINAL).build();

        assertThat(attachment.getSortOrder()).isZero();
    }

    @Test
    void review_startsPending() {
        LeafletReview review = LeafletReview.builder().requestedBy(3).build();

        assertThat(review.getStatus()).isEqualTo(LeafletReviewStatus.PENDING);
        assertThat(review.getRequestedBy()).isEqualTo(3);
    }

    @Test
    void issue_startsReceived() {
        LeafletIssue issue = LeafletIssue.builder().reasonCode(LeafletIssueReason.CLOSED).build();

        assertThat(issue.getStatus()).isEqualTo(LeafletIssueStatus.RECEIVED);
    }
}
