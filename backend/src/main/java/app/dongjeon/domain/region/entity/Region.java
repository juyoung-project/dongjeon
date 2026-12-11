package app.dongjeon.domain.region.entity;

import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

import static lombok.AccessLevel.PROTECTED;

// 법정동 읍면동. 행과 이름은 db/regions.sql 로만 넣고 고친다. 애플리케이션은 오픈 여부(is_open)만 바꾼다.
@Entity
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

    // 고를 수 있는 동(법정동으로 존재). 사용자 동네 선택·가게 추천에 쓴다.
    @Column(name = "is_active")
    private boolean active;

    // 오픈 동네. 사장님은 오픈 동네에만 전단을 걸 수 있다.
    @Column(name = "is_open")
    private boolean open;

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

    public void changeOpen(boolean open) {
        this.open = open;
    }
}
