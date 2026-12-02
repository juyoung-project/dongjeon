package app.dongjeon.domain.user.repository;

import app.dongjeon.domain.user.entity.User;
import app.dongjeon.domain.user.entity.UserStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Integer> {
    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    Optional<User> findByIdAndStatus(Integer id, UserStatus status);
}
