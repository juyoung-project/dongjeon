package app.dongjeon.domain.category.entity;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CategoryTest {

    @Test
    void newCategory_activeAndFirstInOrder() {
        Category category = Category.builder().code("fitness").name("운동").build();

        assertThat(category.isActive()).isTrue();
        assertThat(category.getSortOrder()).isZero();
    }
}
