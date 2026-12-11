package app.dongjeon.domain.admin.dto;

public record AdminCategoryResponse(Integer id, String code, String name, boolean active, int sortOrder,
                                    long liveLeafletCount) {
}
