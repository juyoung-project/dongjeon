package app.dongjeon.domain.store.repository;

import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.Query;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

// 쿼리 문자열의 의도를 DB 없이 애너테이션으로 확인한다.
class StoreRepositoryQueryTest {

    @Test
    void findOwnedByIdForUpdate_checksOwnerAndExcludesDeleted() {
        String jpql = Arrays.stream(StoreRepository.class.getMethods())
                .filter(m -> m.getName().equals("findOwnedByIdForUpdate")).findFirst().orElseThrow()
                .getAnnotation(Query.class).value();

        assertThat(jpql).contains("s.id = :id").contains("s.user.id = :userId").contains("s.deletedAt is null");
    }
}
