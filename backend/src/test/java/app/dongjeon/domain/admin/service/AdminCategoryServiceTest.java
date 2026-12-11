package app.dongjeon.domain.admin.service;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import app.dongjeon.domain.admin.dto.AdminCategoryResponse;
import app.dongjeon.domain.admin.dto.CategoryCreateRequest;
import app.dongjeon.domain.category.entity.Category;
import app.dongjeon.domain.category.repository.CategoryRepository;
import app.dongjeon.domain.leaflet.repository.CategoryLeafletCount;
import app.dongjeon.domain.leaflet.repository.LeafletRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminCategoryServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 11, 15, 0);

    private CategoryRepository categoryRepository;
    private LeafletRepository leafletRepository;
    private AdminCategoryService service;

    @BeforeEach
    void setUp() {
        categoryRepository = mock(CategoryRepository.class);
        leafletRepository = mock(LeafletRepository.class);
        Clock clock = Clock.fixed(NOW.atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        service = new AdminCategoryService(categoryRepository, leafletRepository, clock);
    }

    private Category category(int id, String code, int sortOrder) {
        Category category = Category.builder().code(code).name(code + "이름").sortOrder(sortOrder).build();
        ReflectionTestUtils.setField(category, "id", id);
        return category;
    }

    private void stubAll(Category... categories) {
        when(categoryRepository.findAllByDeletedAtIsNullOrderBySortOrderAscIdAsc()).thenReturn(List.of(categories));
    }

    @Test
    void getCategoryList_includesHiddenWithLiveCounts() {
        Category hidden = category(2, "beauty", 2);
        hidden.changeActive(false);
        stubAll(category(1, "mart", 1), hidden);
        when(leafletRepository.countVisibleByCategory(NOW)).thenReturn(List.of(new CategoryLeafletCount(1, 4L)));

        List<AdminCategoryResponse> result = service.getCategoryList();

        assertThat(result).extracting(AdminCategoryResponse::code).containsExactly("mart", "beauty");
        assertThat(result).extracting(AdminCategoryResponse::active).containsExactly(true, false);
        assertThat(result).extracting(AdminCategoryResponse::liveLeafletCount).containsExactly(4L, 0L);
    }

    @Test
    void createCategory_appendsAtEnd() {
        stubAll(category(1, "mart", 1), category(2, "beauty", 5));
        when(categoryRepository.existsByCode("cafe")).thenReturn(false);

        service.createCategory(new CategoryCreateRequest("cafe", " 카페 "));

        ArgumentCaptor<Category> captor = ArgumentCaptor.forClass(Category.class);
        verify(categoryRepository).save(captor.capture());
        assertThat(captor.getValue().getCode()).isEqualTo("cafe");
        assertThat(captor.getValue().getName()).isEqualTo("카페");
        assertThat(captor.getValue().getSortOrder()).isEqualTo(6);
        assertThat(captor.getValue().isActive()).isTrue();
    }

    @Test
    void createCategory_firstCategory_sortOrderOne() {
        stubAll();

        service.createCategory(new CategoryCreateRequest("cafe", "카페"));

        ArgumentCaptor<Category> captor = ArgumentCaptor.forClass(Category.class);
        verify(categoryRepository).save(captor.capture());
        assertThat(captor.getValue().getSortOrder()).isEqualTo(1);
    }

    @Test
    void createCategory_duplicateCode_conflict() {
        when(categoryRepository.existsByCode("mart")).thenReturn(true);

        assertThatThrownBy(() -> service.createCategory(new CategoryCreateRequest("mart", "마트")))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.CATEGORY_CODE_DUPLICATE);
        verify(categoryRepository, never()).save(any());
    }

    @Test
    void createCategory_blankName_badRequest() {
        assertThatThrownBy(() -> service.createCategory(new CategoryCreateRequest("cafe", "  ")))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.INVALID_REQUEST);
        verify(categoryRepository, never()).save(any());
    }

    @Test
    void changeCategoryName_trims() {
        Category mart = category(1, "mart", 1);
        when(categoryRepository.findByIdAndDeletedAtIsNull(1)).thenReturn(Optional.of(mart));

        service.changeCategoryName(1, " 동네 마트 ");

        assertThat(mart.getName()).isEqualTo("동네 마트");
    }

    @Test
    void changeCategoryActive_hidesAndShows() {
        Category mart = category(1, "mart", 1);
        when(categoryRepository.findByIdAndDeletedAtIsNull(1)).thenReturn(Optional.of(mart));

        service.changeCategoryActive(1, false);
        assertThat(mart.isActive()).isFalse();
        service.changeCategoryActive(1, true);
        assertThat(mart.isActive()).isTrue();
    }

    @Test
    void changeCategory_missing_notFound() {
        when(categoryRepository.findByIdAndDeletedAtIsNull(9)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.changeCategoryActive(9, false))
                .isInstanceOf(ApiException.class)
                .extracting("errorType").isEqualTo(ErrorType.CATEGORY_NOT_FOUND);
    }

    @Test
    void changeCategoryOrder_reorders() {
        Category a = category(1, "mart", 1);
        Category b = category(2, "beauty", 2);
        Category c = category(3, "cafe", 3);
        stubAll(a, b, c);

        service.changeCategoryOrder(List.of(3, 1, 2));

        assertThat(List.of(c.getSortOrder(), a.getSortOrder(), b.getSortOrder())).containsExactly(1, 2, 3);
    }

    @Test
    void changeCategoryOrder_mismatchedIds_badRequest() {
        stubAll(category(1, "mart", 1), category(2, "beauty", 2));

        for (List<Integer> ids : List.of(List.of(1), List.of(1, 2, 3), List.of(1, 1), List.of(1, 3))) {
            assertThatThrownBy(() -> service.changeCategoryOrder(ids))
                    .isInstanceOf(ApiException.class)
                    .extracting("errorType").isEqualTo(ErrorType.INVALID_REQUEST);
        }
    }
}
