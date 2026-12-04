package com.seulgae.techblog.user;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 관리자 계정을 만들거나 비밀번호를 바꿉니다.
 * @author seulgae
 * @version 1.0, 관리자 계정 생성·비밀번호 재설정
 */
@Service
public class AdminAccountService {

    static final int MIN_PASSWORD_LENGTH = 12;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminAccountService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * 같은 이름의 계정이 있으면 비밀번호만 바꾸고, 없으면 관리자 계정을 만듭니다.
     * @param username 계정 이름
     * @param rawPassword 평문 비밀번호 (12자 이상)
     * @return 새로 만들었으면 true, 비밀번호만 바꿨으면 false
     */
    @Transactional
    public boolean createOrResetAdmin(String username, String rawPassword) {
        if (username == null || !username.matches("^[a-z0-9_]{3,50}$")) {
            throw new IllegalArgumentException("계정 이름은 영소문자·숫자·밑줄 3~50자여야 합니다.");
        }
        if (rawPassword == null || rawPassword.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("비밀번호는 " + MIN_PASSWORD_LENGTH + "자 이상이어야 합니다.");
        }
        String hash = passwordEncoder.encode(rawPassword);
        return userRepository.findByUsername(username)
                .map(user -> {
                    user.changePasswordHash(hash);
                    return false;
                })
                .orElseGet(() -> {
                    userRepository.save(new User(username, hash, "ADMIN"));
                    return true;
                });
    }
}
