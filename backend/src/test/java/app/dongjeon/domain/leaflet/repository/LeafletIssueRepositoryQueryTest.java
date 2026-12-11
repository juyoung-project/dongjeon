package app.dongjeon.domain.leaflet.repository;

import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.Query;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

// 쿼리 문자열의 의도를 DB 없이 애너테이션으로 확인한다.
class LeafletIssueRepositoryQueryTest {

    @Test
    void findIssueQueue_receivedOnly_excludesDeletedLeaflet_oldestFirst() {
        String jpql = Arrays.stream(LeafletIssueRepository.class.getMethods())
                .filter(m -> m.getName().equals("findIssueQueue")).findFirst().orElseThrow()
                .getAnnotation(Query.class).value();

        assertThat(jpql).contains("LeafletIssueStatus.RECEIVED")
                .contains("l.deletedAt is null")
                .contains("order by i.createdAt asc, i.id asc")
                // 정지된 가게의 신고도 목록에 남긴다.
                .doesNotContain("StoreStatus");
    }
}
