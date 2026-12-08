package app.dongjeon.domain.terms.entity;

import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

import static lombok.AccessLevel.PROTECTED;

// 약관 버전. 내용이 바뀌면 수정하지 않고 새 버전 행을 추가한다.
@Entity
@Getter
@NoArgsConstructor(access = PROTECTED)
@EntityListeners(AuditingEntityListener.class)
@Table(name = "terms")
public class Terms {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column
    @Enumerated(EnumType.STRING)
    private TermsType type;

    @Column
    private String version;

    @Column
    private String title;

    // 약관 원문 주소
    @Column(name = "content_url")
    private String contentUrl;

    @Column(name = "is_required")
    private boolean required;

    @Column(name = "effective_at")
    private LocalDateTime effectiveAt;

    @CreatedDate
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Builder
    public Terms(TermsType type, String version, String title, String contentUrl, Boolean required,
                 LocalDateTime effectiveAt) {
        this.type = type;
        this.version = version;
        this.title = title;
        this.contentUrl = contentUrl;
        this.required = required == null || required;
        this.effectiveAt = effectiveAt;
    }
}
