package app.dongjeon.domain.user.repository;

import app.dongjeon.domain.user.entity.UserSocialInfo;
import app.dongjeon.domain.user.entity.SocialProvider;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserSocialInfoRepository extends JpaRepository<UserSocialInfo, Integer> {

    @EntityGraph(attributePaths = "user")
    Optional<UserSocialInfo> findByProviderAndProviderUserId(SocialProvider provider, String providerUserId);
}
