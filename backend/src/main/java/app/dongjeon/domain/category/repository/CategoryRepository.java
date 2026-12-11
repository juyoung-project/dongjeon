package app.dongjeon.domain.category.repository;

import app.dongjeon.domain.category.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Integer> {

    List<Category> findAllByActiveTrueAndDeletedAtIsNullOrderBySortOrderAsc();

    Optional<Category> findByIdAndActiveTrueAndDeletedAtIsNull(Integer id);

    Optional<Category> findByIdAndDeletedAtIsNull(Integer id);

    List<Category> findAllByDeletedAtIsNullOrderBySortOrderAscIdAsc();

    // uq_categories_code 는 지운 업종도 포함한다.
    boolean existsByCode(String code);
}
