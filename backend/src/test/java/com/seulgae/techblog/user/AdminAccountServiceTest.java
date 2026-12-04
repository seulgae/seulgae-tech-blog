package com.seulgae.techblog.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class AdminAccountServiceTest {

    private UserRepository repository;
    private BCryptPasswordEncoder encoder;
    private AdminAccountService service;

    @BeforeEach
    void setUp() {
        repository = Mockito.mock(UserRepository.class);
        encoder = new BCryptPasswordEncoder();
        service = new AdminAccountService(repository, encoder);
    }

    @Test
    void 없는_계정이면_BCrypt_관리자_계정을_만든다() {
        when(repository.findByUsername("seulgae")).thenReturn(Optional.empty());

        boolean created = service.createOrResetAdmin("seulgae", "correct-horse-battery");

        assertThat(created).isTrue();
        verify(repository).save(Mockito.argThat(user ->
                user.getUsername().equals("seulgae")
                        && user.getRole().equals("ADMIN")
                        && encoder.matches("correct-horse-battery", user.getPasswordHash())));
    }

    @Test
    void 있는_계정이면_비밀번호만_바꾸고_새_행을_만들지_않는다() {
        User existing = new User("seulgae", encoder.encode("old-password-123"), "ADMIN");
        when(repository.findByUsername("seulgae")).thenReturn(Optional.of(existing));

        boolean created = service.createOrResetAdmin("seulgae", "new-password-456");

        assertThat(created).isFalse();
        assertThat(encoder.matches("new-password-456", existing.getPasswordHash())).isTrue();
        verify(repository, never()).save(any());
    }

    @Test
    void 짧은_비밀번호와_잘못된_계정_이름은_거절한다() {
        assertThatThrownBy(() -> service.createOrResetAdmin("seulgae", "short"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.createOrResetAdmin("Seul Gae", "long-enough-password"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
