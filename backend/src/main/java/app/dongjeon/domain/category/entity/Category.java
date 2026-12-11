package app.dongjeon.domain.category.entity;

import app.dongjeon.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import static lombok.AccessLevel.PROTECTED;

// 업종
@Entity
@Getter
@NoArgsConstructor(access = PROTECTED)
@Table(name = "categories")
public class Category extends BaseEntity {

    // 화면과 API 가 쓰는 고정 코드 (fitness, mart ...)
    @Column
    private String code;

    @Column
    private String name;

    @Column
    private String icon;

    @Column(name = "sort_order")
    private Integer sortOrder;

    @Column(name = "is_active")
    private boolean active;

    @Builder
    public Category(String code, String name, String icon, Integer sortOrder) {
        this.code = code;
        this.name = name;
        this.icon = icon;
        this.sortOrder = sortOrder != null ? sortOrder : 0;
        this.active = true;
    }

    // 코드는 화면 색과 필터 주소가 참조해 바꾸지 않는다.
    public void changeName(String name) {
        this.name = name;
    }

    public void changeActive(boolean active) {
        this.active = active;
    }

    public void changeSortOrder(int sortOrder) {
        this.sortOrder = sortOrder;
    }
}
