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
import java.util.HashSet;
import java.util.Set;

import static lombok.AccessLevel.PROTECTED;

// 전단. 예약/게시 중/마감은 저장하지 않고 status 와 start_at, end_at 으로 계산한다.
@Entity
@Getter
@NoArgsConstructor(access = PROTECTED)
@Table(name = "leaflets")
public class Leaflet extends BaseEntity {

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

    // 노출 동네(법정동코드)
    @ElementCollection
    @CollectionTable(name = "leaflet_regions", joinColumns = @JoinColumn(name = "leaflet_id"))
    @Column(name = "region_code")
    private Set<String> regionCodes = new HashSet<>();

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
                   LocalDateTime startAt, LocalDateTime endAt, Set<String> regionCodes) {
        this.store = store;
        this.category = category;
        this.title = title;
        this.summary = summary;
        this.description = description;
        this.linkUrl = linkUrl;
        this.startAt = startAt;
        this.endAt = endAt;
        if (regionCodes != null) {
            this.regionCodes = new HashSet<>(regionCodes);
        }
        this.status = LeafletStatus.DRAFT;
    }

    public LeafletPhase getPhase(LocalDateTime now) {
        if (status != LeafletStatus.APPROVED) {
            return LeafletPhase.valueOf(status.name());
        }
        if (now.isBefore(startAt)) {
            return LeafletPhase.SCHEDULED;
        }
        if (now.isAfter(endAt)) {
            return LeafletPhase.EXPIRED;
        }
        return LeafletPhase.LIVE;
    }

    public void updateContent(Category category, String title, String summary, String description, String linkUrl,
                              LocalDateTime startAt, LocalDateTime endAt, Set<String> regionCodes) {
        this.category = category;
        this.title = title;
        this.summary = summary;
        this.description = description;
        this.linkUrl = linkUrl;
        this.startAt = startAt;
        this.endAt = endAt;
        this.regionCodes.clear();
        this.regionCodes.addAll(regionCodes);
    }

    public void changeStatus(LeafletStatus status) {
        this.status = status;
    }

    public void extendEndAt(LocalDateTime endAt) {
        this.endAt = endAt;
    }

    // approvedAt 은 최초 승인 시각이라 다시 심사로 승인돼도 덮어쓰지 않는다.
    public void approve(LocalDateTime now) {
        this.status = LeafletStatus.APPROVED;
        if (this.approvedAt == null) {
            this.approvedAt = now;
        }
    }

    public void reject() {
        this.status = LeafletStatus.REJECTED;
    }

    public void hide(LocalDateTime now) {
        this.status = LeafletStatus.HIDDEN;
        this.hiddenAt = now;
    }
}
