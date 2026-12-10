package app.dongjeon.domain.leaflet.repository;

import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.lang.reflect.Method;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

// 쿼리 문자열의 의도를 DB 없이 애너테이션으로 확인한다.
class LeafletRepositoryQueryTest {

    @Test
    void incrementViewCount_keepsUpdatedAt() {
        Method method = Arrays.stream(LeafletRepository.class.getMethods())
                .filter(m -> m.getName().equals("incrementViewCount")).findFirst().orElseThrow();

        // updated_at 은 ON UPDATE CURRENT_TIMESTAMP 라 조회 수 증가가 사장님 목록 정렬을 흔들지 않게 값을 유지한다.
        assertThat(method.getAnnotation(Query.class).value()).contains("l.updatedAt = l.updatedAt");
        assertThat(method.getAnnotation(Modifying.class)).isNotNull();
    }

    private Query queryOf(String methodName) {
        return Arrays.stream(LeafletRepository.class.getMethods())
                .filter(m -> m.getName().equals(methodName)).findFirst().orElseThrow().getAnnotation(Query.class);
    }

    @Test
    void incrementSaveCount_keepsUpdatedAt() {
        assertThat(queryOf("incrementSaveCount").value()).contains("l.updatedAt = l.updatedAt");
    }

    @Test
    void decrementSaveCount_neverBelowZero_andKeepsUpdatedAt() {
        String jpql = queryOf("decrementSaveCount").value();

        assertThat(jpql).contains("case when l.saveCount > 0").contains("l.updatedAt = l.updatedAt");
    }

    @Test
    void saveCountUpdates_doNotClearPersistenceContext() {
        // 같은 트랜잭션에서 이어지는 이벤트 기록이 분리된 엔티티를 만나지 않게 한다.
        for (String name : new String[]{"incrementSaveCount", "decrementSaveCount"}) {
            Modifying modifying = Arrays.stream(LeafletRepository.class.getMethods())
                    .filter(m -> m.getName().equals(name)).findFirst().orElseThrow().getAnnotation(Modifying.class);
            assertThat(modifying.clearAutomatically()).isFalse();
            assertThat(modifying.flushAutomatically()).isTrue();
        }
    }
}
