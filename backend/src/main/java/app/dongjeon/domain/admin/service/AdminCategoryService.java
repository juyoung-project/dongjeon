package app.dongjeon.domain.admin.service;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import app.dongjeon.domain.admin.dto.AdminCategoryResponse;
import app.dongjeon.domain.admin.dto.CategoryCreateRequest;
import app.dongjeon.domain.category.entity.Category;
import app.dongjeon.domain.category.repository.CategoryRepository;
import app.dongjeon.domain.leaflet.repository.CategoryLeafletCount;
import app.dongjeon.domain.leaflet.repository.LeafletRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

// 업종 목록 관리. 지우지 않고 숨긴다. 숨긴 업종의 기존 전단은 그대로 보인다.
@Service
@RequiredArgsConstructor
public class AdminCategoryService {

    private final CategoryRepository categoryRepository;
    private final LeafletRepository leafletRepository;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<AdminCategoryResponse> getCategoryList() {
        Map<Integer, Long> counts = leafletRepository.countVisibleByCategory(LocalDateTime.now(clock)).stream()
                .collect(Collectors.toMap(CategoryLeafletCount::categoryId, CategoryLeafletCount::count));
        return categoryRepository.findAllByDeletedAtIsNullOrderBySortOrderAscIdAsc().stream()
                .map(c -> new AdminCategoryResponse(c.getId(), c.getCode(), c.getName(), c.isActive(),
                        c.getSortOrder(), counts.getOrDefault(c.getId(), 0L)))
                .toList();
    }

    @Transactional
    public void createCategory(CategoryCreateRequest request) {
        String name = normalizeName(request.name());
        if (categoryRepository.existsByCode(request.code())) {
            throw new ApiException(ErrorType.CATEGORY_CODE_DUPLICATE);
        }
        int lastOrder = categoryRepository.findAllByDeletedAtIsNullOrderBySortOrderAscIdAsc().stream()
                .mapToInt(Category::getSortOrder).max().orElse(0);
        categoryRepository.save(Category.builder().code(request.code()).name(name).sortOrder(lastOrder + 1).build());
    }

    @Transactional
    public void changeCategoryName(Integer id, String name) {
        findCategory(id).changeName(normalizeName(name));
    }

    @Transactional
    public void changeCategoryActive(Integer id, boolean active) {
        findCategory(id).changeActive(active);
    }

    // 두 관리자가 동시에 순서를 바꾸면 나중 요청이 남는다. 화면 순서일 뿐이라 잠그지 않는다.
    @Transactional
    public void changeCategoryOrder(List<Integer> ids) {
        List<Category> categories = categoryRepository.findAllByDeletedAtIsNullOrderBySortOrderAscIdAsc();
        Set<Integer> requested = new HashSet<>(ids);
        Map<Integer, Category> byId = categories.stream()
                .collect(Collectors.toMap(Category::getId, Function.identity()));
        if (requested.size() != ids.size() || !requested.equals(byId.keySet())) {
            throw new ApiException(ErrorType.INVALID_REQUEST);
        }
        for (int i = 0; i < ids.size(); i++) {
            byId.get(ids.get(i)).changeSortOrder(i + 1);
        }
    }

    private Category findCategory(Integer id) {
        return categoryRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ApiException(ErrorType.CATEGORY_NOT_FOUND));
    }

    private static String normalizeName(String name) {
        String stripped = name == null ? "" : name.strip();
        if (stripped.isEmpty()) {
            throw new ApiException(ErrorType.INVALID_REQUEST);
        }
        return stripped;
    }
}
