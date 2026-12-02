package app.dongjeon.common.filter;

import app.dongjeon.common.provider.JwtProvider;
import app.dongjeon.common.provider.UserPrincipal;
import app.dongjeon.domain.user.entity.UserStatus;
import app.dongjeon.domain.user.repository.UserRepository;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtProvider jwtProvider;
    private final UserRepository userRepository;

    // 쓰는 동안 로그인이 끊기지 않도록, 연장한 토큰을 이 응답 헤더로 내려준다. 화면은 받으면 저장된 토큰을 바꾼다.
    public static final String RENEWED_TOKEN_HEADER = "X-Renewed-Token";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {

        String header = request.getHeader("Authorization");

        if ( header != null && !header.isEmpty() ) {
            String token = header.replace("Bearer ", "");
            if (jwtProvider.validateToken(token) ) {

                Claims claims = jwtProvider.parseClaims(token);
                Integer userId = jwtProvider.getUserId(claims);

                // 토큰은 24시간 유효하므로 역할 변경·정지가 바로 반영되도록 요청마다 현재 사용자를 확인한다.
                // 활성 사용자가 아니면 인증하지 않아 401 이 된다.
                userRepository.findByIdAndStatus(userId, UserStatus.ACTIVE).ifPresent(user -> {
                    UserPrincipal principal = new UserPrincipal(userId, user.getRole());
                    SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                            principal, null, List.of(new SimpleGrantedAuthority(principal.authority()))));
                    if (jwtProvider.needsRenewal(claims)) {
                        response.setHeader(RENEWED_TOKEN_HEADER, jwtProvider.generateToken(userId));
                    }
                });
            }
        }

        filterChain.doFilter(request, response);

    }

}
