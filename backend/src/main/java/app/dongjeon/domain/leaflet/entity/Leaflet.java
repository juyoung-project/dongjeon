package app.dongjeon.domain.leaflet.entity;

import app.dongjeon.common.entity.BaseEntity;
import app.dongjeon.domain.category.entity.Category;
import app.dongjeon.domain.store.entity.Store;
import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.LastModifiedBy;

import java.time.LocalDateTime;

import static lombok.AccessLevel.PROTECTED;

// 전단. 예약/게시 중/마감은 저장하지 않고 status 와 start_at, end_at 으로 계산한다.
@Entity
@Getter
@NoArgsConstructor(access = PROTECTED)
@Table(name = "leaflets")
public class Leaflet extends BaseEntity {

    static final int DEFAULT_RADIUS_M = 2000;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "store_id")
    private Store store;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;

    @Column
    private String title;

    // 카드에 크게 보이는 한 줄 (체험 무료)
    @Column
    private String summary;

    @Column
    private String description;

    @Column(name = "link_url")
    private String linkUrl;

    @Column
    @Enumerated(EnumType.STRING)
    private LeafletStatus status;

    @Column(name = "start_at")
    private LocalDateTime startAt;

    @Column(name = "end_at")
    private LocalDateTime endAt;

    // 노출 반경(m)
    @Column(name = "radius_m")
    private Integer radiusM;

    // 화면 표시용 누적값. 원본 기록은 leaflet_events 에 있다.
    @Column(name = "view_count")
    private int viewCount;

    @Column(name = "save_count")
    private int saveCount;

    @Column(name = "approved_at")
    private LocalDateTime approvedAt;

    @Column(name = "hidden_at")
    private LocalDateTime hiddenAt;

    @CreatedBy
    @Column(name = "created_by", updatable = false)
    private Integer createdBy;

    @LastModifiedBy
    @Column(name = "updated_by")
    private Integer updatedBy;

    @Builder
    public Leaflet(Store store, Category category, String title, String summary, String description, String linkUrl,
                   LocalDateTime startAt, LocalDateTime endAt, Integer radiusM) {
        this.store = store;
        this.category = category;
        this.title = title;
        this.summary = summary;
        this.description = description;
        this.linkUrl = linkUrl;
        this.startAt = startAt;
        this.endAt = endAt;
        this.radiusM = radiusM != null ? radiusM : DEFAULT_RADIUS_M;
        this.status = LeafletStatus.DRAFT;
    }
}
