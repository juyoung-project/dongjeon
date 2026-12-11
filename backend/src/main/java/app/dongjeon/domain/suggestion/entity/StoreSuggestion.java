package app.dongjeon.domain.suggestion.entity;

import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.Locale;

import static lombok.AccessLevel.PROTECTED;

// 이웃이 빈 동네에서 남긴 가게 추천. 비로그인도 남길 수 있어 user_id 는 FK 없이 id 만 둔다.
@Entity
@Getter
@NoArgsConstructor(access = PROTECTED)
@EntityListeners(AuditingEntityListener.class)
@Table(name = "store_suggestions")
public class StoreSuggestion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    // 추천한 동(법정동코드)
    @Column(name = "region_code")
    private String regionCode;

    @Column(name = "store_name")
    private String storeName;

    @Column
    private String memo;

    @Column(name = "user_id")
    private Integer userId;

    // 익명 기기 ID (UUID)
    @Column(name = "device_id")
    private String deviceId;

    @Column
    @Enumerated(EnumType.STRING)
    private StoreSuggestionStatus status;

    // 마지막으로 상태를 바꾼 관리자 id
    @Column(name = "handled_by")
    private Integer handledBy;

    @Column(name = "handled_at")
    private LocalDateTime handledAt;

    @CreatedDate
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Builder
    public StoreSuggestion(String regionCode, String storeName, String memo, Integer userId, String deviceId) {
        this.regionCode = regionCode;
        this.storeName = storeName;
        this.memo = memo;
        this.userId = userId;
        this.deviceId = deviceId;
        this.status = StoreSuggestionStatus.RECEIVED;
    }

    public void changeStatus(StoreSuggestionStatus status, Integer adminId, LocalDateTime now) {
        this.status = status;
        this.handledBy = adminId;
        this.handledAt = now;
    }

    // "둔산 마트"와 "둔산마트", "ABC"와 "abc"를 같은 가게로 묶는 비교용 값
    public static String normalizeName(String name) {
        return name.replaceAll("\\s+", "").toLowerCase(Locale.ROOT);
    }
}
