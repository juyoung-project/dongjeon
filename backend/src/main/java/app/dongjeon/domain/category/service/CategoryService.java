package app.dongjeon.domain.category.service;

import app.dongjeon.domain.category.dto.CategoryResponse;
import app.dongjeon.domain.category.repository.CategoryRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@AllArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;

    @Transactional(readOnly = true)
    public List<CategoryResponse> getCategoryList() {
        return categoryRepository.findAllByActiveTrueAndDeletedAtIsNullOrderBySortOrderAsc()
                .stream()
                .map(CategoryResponse::from)
                .toList();
    }
}
