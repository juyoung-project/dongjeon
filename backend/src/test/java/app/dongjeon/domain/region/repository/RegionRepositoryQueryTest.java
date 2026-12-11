package app.dongjeon.domain.region.repository;

import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.Query;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

// JPA 테스트 환경이 없어 JPQL 은 앱 기동 때 검증된다. 여기서는 조건의 의도만 고정한다.
class RegionRepositoryQueryTest {

    @Test
    void searchSelectableRegions_onlySelectableByDongOrSigungu() {
        String jpql = Arrays.stream(RegionRepository.class.getMethods())
                .filter(m -> m.getName().equals("searchSelectableRegions")).findFirst().orElseThrow()
                .getAnnotation(Query.class).value();

        assertThat(jpql).contains("r.active = true").contains("r.deletedAt is null")
                .contains("r.dong like concat('%', :keyword, '%')")
                .contains("r.sigungu like concat('%', :keyword, '%')");
    }
}
