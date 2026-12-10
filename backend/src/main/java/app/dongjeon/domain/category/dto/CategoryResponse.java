package app.dongjeon.domain.category.dto;

import app.dongjeon.domain.category.entity.Category;

public record CategoryResponse(Integer id, String code, String name) {

    public static CategoryResponse from(Category category) {
        return new CategoryResponse(category.getId(), category.getCode(), category.getName());
    }
}
