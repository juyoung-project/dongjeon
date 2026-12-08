package app.dongjeon.common.config;

import app.dongjeon.common.provider.UserPrincipal;
import org.springframework.data.domain.AuditorAware;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;

// @CreatedBy, @LastModifiedBy 에 로그인 사용자 id 를 넣는다. 로그인 전 저장(소셜 가입 등)은 비워 둔다.
@Component
public class LoginUserAuditorAware implements AuditorAware<Integer> {

    @Override
    public Optional<Integer> getCurrentAuditor() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof UserPrincipal principal) {
            return Optional.of(principal.userId());
        }
        return Optional.empty();
    }
}
