package app.dongjeon.common.security;

import org.springframework.security.access.prepost.PreAuthorize;

import java.lang.annotation.*;

// MERCHANT(사장님), ADMIN 만 호출할 수 있다. 권한 기준은 docs/superpowers/specs/2026-12-02-project-scaffold-design.md
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@PreAuthorize("hasAnyRole('MERCHANT', 'ADMIN')")
public @interface MerchantOnly {
}
