package app.dongjeon.domain.admin.entity;

import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

import static lombok.AccessLevel.PROTECTED;

// 관리자 처리 기록. 추가만 하고 수정·삭제하지 않는다.
@Entity
@Getter
@NoArgsConstructor(access = PROTECTED)
@EntityListeners(AuditingEntityListener.class)
@Table(name = "admin_audit_logs")
public class AdminAuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "admin_id", updatable = false)
    private Integer adminId;

    @Column(updatable = false)
    @Enumerated(EnumType.STRING)
    private AdminAction action;

    @Column(name = "target_type", updatable = false)
    @Enumerated(EnumType.STRING)
    private AdminTargetType targetType;

    @Column(name = "target_id", updatable = false)
    private Integer targetId;

    // JSON 문자열. 컬럼이 JSON 타입이라 유효한 JSON만 들어간다.
    @Column(name = "before_data", updatable = false)
    private String beforeData;

    @Column(name = "after_data", updatable = false)
    private String afterData;

    @Column(updatable = false)
    private String ip;

    @CreatedDate
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Builder
    public AdminAuditLog(Integer adminId, AdminAction action, AdminTargetType targetType, Integer targetId,
                         String beforeData, String afterData, String ip) {
        this.adminId = adminId;
        this.action = action;
        this.targetType = targetType;
        this.targetId = targetId;
        this.beforeData = beforeData;
        this.afterData = afterData;
        this.ip = ip;
    }
}
