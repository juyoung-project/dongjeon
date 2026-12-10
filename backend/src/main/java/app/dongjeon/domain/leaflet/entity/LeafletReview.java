package app.dongjeon.domain.leaflet.entity;

import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

import static lombok.AccessLevel.PROTECTED;

// 전단 심사 이력. 심사 요청 1건이 1행이다.
@Entity
@Getter
@NoArgsConstructor(access = PROTECTED)
@EntityListeners(AuditingEntityListener.class)
@Table(name = "leaflet_reviews")
public class LeafletReview {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "leaflet_id")
    private Leaflet leaflet;

    @Column
    @Enumerated(EnumType.STRING)
    private LeafletReviewStatus status;

    @Column(name = "reject_reason_code")
    @Enumerated(EnumType.STRING)
    private LeafletRejectReason rejectReasonCode;

    // 사장님에게 보내는 추가 설명
    @Column(name = "reject_memo")
    private String rejectMemo;

    // 심사를 요청한 사용자 id
    @Column(name = "requested_by", updatable = false)
    private Integer requestedBy;

    @CreatedDate
    @Column(name = "requested_at", updatable = false)
    private LocalDateTime requestedAt;

    // 처리한 관리자 id
    @Column(name = "reviewed_by")
    private Integer reviewedBy;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    @Builder
    public LeafletReview(Leaflet leaflet, Integer requestedBy) {
        this.leaflet = leaflet;
        this.requestedBy = requestedBy;
        this.status = LeafletReviewStatus.PENDING;
    }

    public void cancel() {
        this.status = LeafletReviewStatus.CANCELED;
    }

    public void approve(Integer adminId, LocalDateTime now) {
        this.status = LeafletReviewStatus.APPROVED;
        this.reviewedBy = adminId;
        this.reviewedAt = now;
    }

    public void reject(Integer adminId, LocalDateTime now, LeafletRejectReason reason, String memo) {
        this.status = LeafletReviewStatus.REJECTED;
        this.rejectReasonCode = reason;
        this.rejectMemo = memo;
        this.reviewedBy = adminId;
        this.reviewedAt = now;
    }
}
