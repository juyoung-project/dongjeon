package app.dongjeon.domain.region.entity;

import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

import java.time.LocalDateTime;

import static lombok.AccessLevel.PROTECTED;

// 법정동 읍면동. 행은 db/regions.sql 로만 넣고 고치므로 애플리케이션은 읽기만 한다.
@Entity
@Immutable
@Getter
@NoArgsConstructor(access = PROTECTED)
@Table(name = "regions")
public class Region {

    // 법정동코드 10자리
    @Id
    @Column
    private String code;

    @Column
    private String sido;

    // 세종특별자치시처럼 시군구가 없는 시도는 NULL
    @Column
    private String sigungu;

    @Column
    private String dong;

    // 서비스 지역 여부
    @Column(name = "is_active")
    private boolean active;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    @Builder
    public Region(String code, String sido, String sigungu, String dong) {
        this.code = code;
        this.sido = sido;
        this.sigungu = sigungu;
        this.dong = dong;
    }
}
