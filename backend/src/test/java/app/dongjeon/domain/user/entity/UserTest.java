package app.dongjeon.domain.user.entity;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class UserTest {

    @Test
    void newUser_defaultsToUserRoleAndActive() {
        User user = User.builder().email("a@example.com").password("encoded").name("가").build();

        assertThat(user.getRole()).isEqualTo(UserRole.USER);
        assertThat(user.getStatus()).isEqualTo(UserStatus.ACTIVE);
        assertThat(user.hasPassword()).isTrue();
    }

    @Test
    void socialUser_hasNoPassword() {
        assertThat(User.builder().name("가").password(null).build().hasPassword()).isFalse();
        assertThat(User.builder().name("가").password("").build().hasPassword()).isFalse();
    }

    @Test
    void changeRole() {
        User user = User.builder().name("가").build();

        user.changeRole(UserRole.MERCHANT);

        assertThat(user.getRole()).isEqualTo(UserRole.MERCHANT);
    }
}
