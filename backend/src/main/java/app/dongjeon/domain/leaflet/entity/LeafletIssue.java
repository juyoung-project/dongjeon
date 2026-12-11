package app.dongjeon.domain.leaflet.entity;

import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

import static lombok.AccessLevel.PROTECTED;

// 잘못된 정보 알리기. 비로그인 사용자도 알릴 수 있어 user_id 는 FK 없이 id 만 둔다.
@Entity
@Getter
@NoArgsConstructor(access = PROTECTED)
@EntityListeners(AuditingEntityListener.class)
@Table(name = "leaflet_issues")
public class LeafletIssue {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "leaflet_id")
    private Leaflet leaflet;

    // 알린 사용자 id (로그인 시)
    @Column(name = "user_id")
    private Integer userId;

    // 익명 기기 ID (UUID)
    @Column(name = "device_id")
    private String deviceId;

    @Column(name = "reason_code")
    @Enumerated(EnumType.STRING)
    private LeafletIssueReason reasonCode;

    @Column
    private String detail;

    @Column
    @Enumerated(EnumType.STRING)
    private LeafletIssueStatus status;

    // 처리한 관리자 id
    @Column(name = "handled_by")
    private Integer handledBy;

    @Column(name = "handled_at")
    private LocalDateTime handledAt;

    @Column(name = "handle_memo")
    private String handleMemo;

    @CreatedDate
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Builder
    public LeafletIssue(Leaflet leaflet, Integer userId, String deviceId, LeafletIssueReason reasonCode, String detail) {
        this.leaflet = leaflet;
        this.userId = userId;
        this.deviceId = deviceId;
        this.reasonCode = reasonCode;
        this.detail = detail;
        this.status = LeafletIssueStatus.RECEIVED;
    }

    public void handle(LeafletIssueStatus status, Integer adminId, LocalDateTime now, String memo) {
        this.status = status;
        this.handledBy = adminId;
        this.handledAt = now;
        this.handleMemo = memo;
    }
}
