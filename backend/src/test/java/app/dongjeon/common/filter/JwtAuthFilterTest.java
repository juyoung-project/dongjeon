package app.dongjeon.common.filter;

import app.dongjeon.common.provider.JwtProvider;
import app.dongjeon.common.provider.UserPrincipal;
import app.dongjeon.domain.user.entity.User;
import app.dongjeon.domain.user.entity.UserRole;
import app.dongjeon.domain.user.entity.UserStatus;
import app.dongjeon.domain.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Base64;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtAuthFilterTest {

    // 테스트 전용 서명 키(실제 설정값과 무관)
    private static final String TEST_SECRET = Base64.getEncoder().encodeToString(new byte[32]);
    private static final Integer USER_ID = 2;

    @Mock
    private UserRepository userRepository;

    private JwtProvider jwtProvider;
    private JwtAuthFilter filter;
    private String token;

    @BeforeEach
    void setUp() {
        jwtProvider = new JwtProvider(TEST_SECRET, 60_000L);
        filter = new JwtAuthFilter(jwtProvider, userRepository);
        token = jwtProvider.generateToken(USER_ID);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void usesCurrentRoleFromDatabase() throws Exception {
        activeUser(UserRole.MERCHANT);

        filter.doFilter(request(), new MockHttpServletResponse(), new MockFilterChain());

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        assertThat(principal.userId()).isEqualTo(USER_ID);
        assertThat(principal.role()).isEqualTo(UserRole.MERCHANT);
        assertThat(authentication.getAuthorities()).extracting(GrantedAuthority::getAuthority).containsExactly("ROLE_MERCHANT");
    }

    // 토큰 발급 뒤 역할이 바뀌어도 다음 요청부터 새 역할이 적용된다.
    @Test
    void roleChangedAfterIssue_appliesNewRole() throws Exception {
        User user = activeUser(UserRole.USER);
        filter.doFilter(request(), new MockHttpServletResponse(), new MockFilterChain());
        SecurityContextHolder.clearContext();

        user.changeRole(UserRole.ADMIN);
        filter.doFilter(request(), new MockHttpServletResponse(), new MockFilterChain());

        UserPrincipal principal = (UserPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        assertThat(principal.role()).isEqualTo(UserRole.ADMIN);
    }

    @Test
    void suspendedUser_notAuthenticated() throws Exception {
        when(userRepository.findByIdAndStatus(USER_ID, UserStatus.ACTIVE)).thenReturn(Optional.empty());

        filter.doFilter(request(), new MockHttpServletResponse(), new MockFilterChain());

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void invalidToken_notAuthenticated() throws Exception {
        token = "abc";

        filter.doFilter(request(), new MockHttpServletResponse(), new MockFilterChain());

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verifyNoInteractions(userRepository);
    }

    @Test
    void halfExpiredToken_renewedInResponseHeader() throws Exception {
        activeUser(UserRole.USER);
        // 같은 키로 10초짜리 토큰을 만든다. 필터 설정(60초)의 절반보다 적게 남았으므로 연장 대상이다.
        token = new JwtProvider(TEST_SECRET, 10_000L).generateToken(USER_ID);
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request(), response, new MockFilterChain());

        String renewed = response.getHeader(JwtAuthFilter.RENEWED_TOKEN_HEADER);
        assertThat(renewed).isNotBlank();
        assertThat(jwtProvider.needsRenewal(jwtProvider.parseClaims(renewed))).isFalse();
    }

    @Test
    void freshToken_notRenewed() throws Exception {
        activeUser(UserRole.USER);
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request(), response, new MockFilterChain());

        assertThat(response.getHeader(JwtAuthFilter.RENEWED_TOKEN_HEADER)).isNull();
    }

    private User activeUser(UserRole role) {
        User user = User.builder().name("사용자").build();
        user.changeRole(role);
        when(userRepository.findByIdAndStatus(USER_ID, UserStatus.ACTIVE)).thenReturn(Optional.of(user));
        return user;
    }

    private MockHttpServletRequest request() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/users/me");
        request.addHeader("Authorization", "Bearer " + token);
        return request;
    }
}
