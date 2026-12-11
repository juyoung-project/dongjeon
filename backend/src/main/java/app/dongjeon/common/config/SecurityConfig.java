package app.dongjeon.common.config;

import app.dongjeon.auth.oauth2.OAuth2LoginFailureHandler;
import app.dongjeon.auth.oauth2.OAuth2LoginSuccessHandler;
import app.dongjeon.common.exception.ErrorType;
import app.dongjeon.common.filter.JwtAuthFilter;
import app.dongjeon.common.response.ApiResponse;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;
    private final ObjectMapper objectMapper;
    private final OAuth2LoginSuccessHandler oAuth2LoginSuccessHandler;
    private final OAuth2LoginFailureHandler oAuth2LoginFailureHandler;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth ->
                        auth
                                .requestMatchers("/api/v1/auth/**").permitAll()
                                .requestMatchers(HttpMethod.GET, "/api/v1/regions", "/api/v1/regions/open").permitAll()
                                .requestMatchers(HttpMethod.GET, "/api/v1/categories").permitAll()
                                // 게시 중인 전단 목록·상세와 조회 기록은 로그인 없이 쓴다. 토큰이 있으면 JwtAuthFilter 가 사용자를 채운다.
                                .requestMatchers(HttpMethod.GET, "/api/v1/leaflets", "/api/v1/leaflets/*", "/api/v1/leaflets/*/ended").permitAll()
                                .requestMatchers(HttpMethod.POST, "/api/v1/leaflet-events").permitAll()
                                .requestMatchers(HttpMethod.POST, "/api/v1/leaflets/*/issues").permitAll()
                                .requestMatchers(HttpMethod.POST, "/api/v1/store-suggestions").permitAll()
                                // 전단 사진은 로그인 없이 볼 수 있다.
                                .requestMatchers(HttpMethod.GET, "/files/**").permitAll()
                                // 소셜 로그인 시작(/oauth2/authorization/{id})과 제공자 콜백(/login/oauth2/code/{id})
                                .requestMatchers("/oauth2/**", "/login/oauth2/**").permitAll()
                                .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**", "/v3/api-docs").permitAll()
                                .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
                                .anyRequest().authenticated()

                )
                // 카카오 인증 요청(state)은 기본 구현대로 HTTP 세션에 잠깐 둔다. API 인증은 JWT 로 무상태다.
                .oauth2Login(o -> o
                        .successHandler(oAuth2LoginSuccessHandler)
                        .failureHandler(oAuth2LoginFailureHandler))
                // 인증이 없는 API 요청은 카카오 로그인 화면으로 보내지 않고 401 JSON 으로 답한다.
                .exceptionHandling(
                    e-> e
                            .authenticationEntryPoint((request, response, authException) -> writeError(response, ErrorType.UNAUTHORIZED))
                            .accessDeniedHandler((request, response, accessDeniedException) -> writeError(response, ErrorType.FORBIDDEN))

                )
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
        .build();
    }

    // JwtAuthFilter 는 보안 필터 체인 안에서만 돌게 한다. @Component 필터는 서블릿 필터로도 자동 등록되는데,
    // 체인 밖에서 먼저 돌면 체인의 SecurityContextHolderFilter 가 그 인증을 덮어써 401 이 된다.
    @Bean
    public FilterRegistrationBean<JwtAuthFilter> jwtAuthFilterRegistration(JwtAuthFilter filter) {
        FilterRegistrationBean<JwtAuthFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    // 오류 발생시 공통응답 조립
    private void writeError(HttpServletResponse response, ErrorType errorType) throws IOException {
        response.setStatus(errorType.getHttpStatus().value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(objectMapper.writeValueAsString(
                ApiResponse.error(errorType.getHttpStatus(), errorType.getCode(), errorType.getMessage())));
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

}
