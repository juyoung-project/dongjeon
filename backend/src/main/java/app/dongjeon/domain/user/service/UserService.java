package app.dongjeon.domain.user.service;

import app.dongjeon.common.exception.ApiException;
import app.dongjeon.common.exception.ErrorType;
import app.dongjeon.common.util.AuthContext;
import app.dongjeon.domain.user.dto.UserCreateRequest;
import app.dongjeon.domain.user.dto.UserMeResponse;
import app.dongjeon.domain.user.entity.User;
import app.dongjeon.domain.user.repository.UserRepository;
import lombok.AllArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@AllArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public User create(UserCreateRequest userCreateRequest) {

        User user = User.builder()
                .name(userCreateRequest.name())
                .email(userCreateRequest.email())
                .password(passwordEncoder.encode(userCreateRequest.password()))
                .build();

        return userRepository.save(user);
    }

    @Transactional
    public boolean existsByEmail(String email) {
        return userRepository.existsByEmail(email);
    }

    @Transactional(readOnly = true)
    public User findByEmail(String email) {
        return userRepository.findByEmail(email).orElseThrow(()->new ApiException(ErrorType.INVALID_CREDENTIALS));
    }

    @Transactional(readOnly = true)
    public UserMeResponse getMe() {
        return UserMeResponse.from(findById(AuthContext.getUserId()));
    }

    @Transactional(readOnly = true)
    public User findById(Integer id) {
        return userRepository.findById(id).orElseThrow(()->new ApiException(ErrorType.USER_NOT_FOUND));
    }
}
