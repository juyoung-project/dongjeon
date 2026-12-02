package app.dongjeon.domain.user.entity;

import app.dongjeon.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import static lombok.AccessLevel.PROTECTED;

// 소셜 로그인 계정과 사용자의 연결. (provider, providerUserId) 하나는 사용자 한 명에게만 연결된다.
@Entity
@Getter
@NoArgsConstructor(access = PROTECTED)
@Table(name = "user_social_info")
public class UserSocialInfo extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @Column
    @Enumerated(EnumType.STRING)
    private SocialProvider provider;

    @Column(name = "provider_user_id")
    private String providerUserId;

    @Builder
    public UserSocialInfo(User user, SocialProvider provider, String providerUserId) {
        this.user = user;
        this.provider = provider;
        this.providerUserId = providerUserId;
    }
}
